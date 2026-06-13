package com.tagvault.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * 基于 gfriends Filetree.json 的女优推荐引擎。
 *
 * 算法：
 * - 热度 = ln(1 + 出现目录数) × 顶级工作室加成
 * - 新人 = 在 gfriends 中但不在本地数据库中的女优
 * - 趋势 = 对比两次索引快照，目录数增长的女优
 *
 * 完全离线可用（使用缓存索引），联网时自动更新。
 */
object ActressIndex {

    private const val INDEX_CACHE_FILE = "actress_index_cache.json"
    private const val PREFS_NAME = "tagvault_index"
    private const val KEY_LAST_UPDATE = "index_last_update"

    // 顶级工作室目录（出现在这些目录中的女优获得额外热度加成）
    private val TOP_STUDIOS = setOf(
        "7-S1", "7-Moodyz", "8-Ideapocket", "8-Cmore", "9-Eightman",
        "z-DMM(骑)", "z-DMM(步)"
    )

    data class ActressInfo(
        val name: String,               // 展示名（Filetree 中的 key）
        val directories: List<String>,  // 出现的目录列表
        val photoCount: Int,            // 照片总数
        val popularityScore: Float,     // 热度评分 0-100
        val isInTopStudio: Boolean      // 是否在顶级工作室目录中
    )

    data class IndexSnapshot(
        val actresses: Map<String, ActressInfo>,
        val timestamp: Long,
        val totalActresses: Int
    )

    @Volatile
    private var currentSnapshot: IndexSnapshot? = null

    /**
     * 从 gfriends Filetree 构建或更新索引。
     * 如果本地有缓存且未过期（24h），直接返回缓存。
     */
    suspend fun getOrBuildIndex(context: Context, forceRefresh: Boolean = false): IndexSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastUpdate = prefs.getLong(KEY_LAST_UPDATE, 0)
        val cacheFile = File(context.filesDir, INDEX_CACHE_FILE)

        // 读缓存
        if (!forceRefresh && cacheFile.exists()) {
            val age = System.currentTimeMillis() - lastUpdate
            if (age < 24 * 60 * 60 * 1000L && currentSnapshot == null) {
                try {
                    currentSnapshot = parseCachedIndex(cacheFile.readText())
                } catch (_: Exception) { /* 缓存损坏，重新构建 */ }
            }
        }

        if (currentSnapshot != null && !forceRefresh) return currentSnapshot!!

        // 下载 Filetree 并构建索引
        return buildIndexFromNetwork(context, cacheFile, prefs)
    }

    private suspend fun buildIndexFromNetwork(
        context: Context, cacheFile: File, prefs: android.content.SharedPreferences
    ): IndexSnapshot = withContext(Dispatchers.IO) {
        val jsonStr = downloadFiletree() ?: run {
            // 网络不可用，尝试返回缓存
            if (cacheFile.exists()) {
                try { return@withContext parseCachedIndex(cacheFile.readText()) }
                catch (_: Exception) { }
            }
            return@withContext IndexSnapshot(emptyMap(), 0, 0)
        }

        val root = JSONObject(jsonStr)
        val content = root.getJSONObject("Content")
        val actressMap = mutableMapOf<String, MutableList<String>>()

        // 统计每个女优出现在哪些目录中
        for (dir in content.keys()) {
            val dirObj = content.getJSONObject(dir)
            for (key in dirObj.keys()) {
                if (!key.lowercase().endsWith(".jpg")) continue
                // 提取女优名（去掉 .jpg 和 AI-Fix- 前缀）
                val name = key.removeSuffix(".jpg").removePrefix("AI-Fix-")
                actressMap.getOrPut(name) { mutableListOf() }.add(dir)
            }
        }

        // 计算热度评分
        val actressInfos = actressMap.map { (name, dirs) ->
            val dirCount = dirs.size
            val uniqueDirs = dirs.distinct()
            val topStudioCount = uniqueDirs.count { it in TOP_STUDIOS }
            val photoCount = dirs.size

            // 热度 = 目录多样性的对数 × 权重 + 顶级工作室加成
            val diversityScore = kotlin.math.ln(1.0 + uniqueDirs.size) / kotlin.math.ln(2.0) // log2
            val studioBonus = topStudioCount * 1.5
            val photoBonus = (photoCount - uniqueDirs.size) * 0.1
            val rawScore = (diversityScore + studioBonus + photoBonus).toFloat()
            // 归一化到 0-100
            val normalizedScore = (rawScore / 10f * 100f).coerceIn(0f, 100f)

            name to ActressInfo(
                name = name,
                directories = uniqueDirs,
                photoCount = photoCount,
                popularityScore = normalizedScore,
                isInTopStudio = topStudioCount > 0
            )
        }.toMap()

        val snapshot = IndexSnapshot(
            actresses = actressInfos,
            timestamp = System.currentTimeMillis(),
            totalActresses = actressInfos.size
        )

        // 缓存
        currentSnapshot = snapshot
        try {
            cacheFile.writeText(serializeIndex(snapshot))
            prefs.edit().putLong(KEY_LAST_UPDATE, System.currentTimeMillis()).apply()
        } catch (_: Exception) { }

        snapshot
    }

    /**
     * 获取热门推荐（热度 Top N）
     */
    fun getPopular(snapshot: IndexSnapshot, limit: Int = 20): List<ActressInfo> {
        return snapshot.actresses.values
            .filter { it.popularityScore > 0 }
            .sortedByDescending { it.popularityScore }
            .take(limit)
    }

    /**
     * 发现新人（在 gfriends 中但不在本地已知名字列表中）
     */
    fun getDiscoveries(
        snapshot: IndexSnapshot,
        knownNames: Set<String>,
        limit: Int = 20
    ): List<ActressInfo> {
        return snapshot.actresses.values
            .filter { it.name !in knownNames }
            .sortedByDescending { it.popularityScore }
            .take(limit)
    }

    /**
     * 趋势女优（对比两次快照，目录数增长最多）
     */
    fun getTrending(
        current: IndexSnapshot,
        previous: IndexSnapshot,
        limit: Int = 10
    ): List<Pair<ActressInfo, Int>> {
        return current.actresses.mapNotNull { (name, info) ->
            val prev = previous.actresses[name]
            if (prev != null && info.directories.size > prev.directories.size) {
                info to (info.directories.size - prev.directories.size)
            } else if (prev == null) {
                // 新出现的
                info to info.directories.size
            } else null
        }.sortedByDescending { it.second }.take(limit)
    }

    /**
     * 按名字搜索（支持模糊匹配）
     */
    fun search(snapshot: IndexSnapshot, query: String, limit: Int = 30): List<ActressInfo> {
        if (query.isBlank()) return emptyList()
        return snapshot.actresses.values
            .filter { it.name.contains(query, ignoreCase = true) }
            .sortedByDescending { it.popularityScore }
            .take(limit)
    }

    // ========== 内部工具 ==========

    private suspend fun downloadFiletree(): String? = withContext(Dispatchers.IO) {
        val urls = listOf(
            "https://cdn.jsdelivr.net/gh/xinxin8816/gfriends@master/Filetree.json",
            "https://fastly.jsdelivr.net/gh/xinxin8816/gfriends@master/Filetree.json"
        )
        for (url in urls) {
            try {
                val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 15_000; conn.readTimeout = 15_000
                conn.instanceFollowRedirects = true
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 TagVault/1.0")
                if (conn.responseCode == 200) {
                    val text = conn.inputStream.bufferedReader().use { it.readText() }
                    conn.disconnect()
                    return@withContext text
                }
                conn.disconnect()
            } catch (_: Exception) { continue }
        }
        null
    }

    private fun serializeIndex(snapshot: IndexSnapshot): String {
        val json = JSONObject()
        json.put("timestamp", snapshot.timestamp)
        json.put("totalActresses", snapshot.totalActresses)
        val arr = org.json.JSONArray()
        for ((name, info) in snapshot.actresses) {
            val obj = JSONObject()
            obj.put("name", info.name)
            obj.put("dirs", org.json.JSONArray(info.directories))
            obj.put("photoCount", info.photoCount)
            obj.put("popularityScore", info.popularityScore.toDouble())
            obj.put("isInTopStudio", info.isInTopStudio)
            arr.put(obj)
        }
        json.put("actresses", arr)
        return json.toString()
    }

    private fun parseCachedIndex(jsonStr: String): IndexSnapshot {
        val json = JSONObject(jsonStr)
        val timestamp = json.getLong("timestamp")
        val total = json.getInt("totalActresses")
        val arr = json.getJSONArray("actresses")
        val map = mutableMapOf<String, ActressInfo>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val name = obj.getString("name")
            val dirs = mutableListOf<String>()
            val dirsArr = obj.getJSONArray("dirs")
            for (j in 0 until dirsArr.length()) dirs.add(dirsArr.getString(j))
            map[name] = ActressInfo(
                name = name,
                directories = dirs,
                photoCount = obj.getInt("photoCount"),
                popularityScore = obj.getDouble("popularityScore").toFloat(),
                isInTopStudio = obj.optBoolean("isInTopStudio", false)
            )
        }
        return IndexSnapshot(map, timestamp, total)
    }
}
