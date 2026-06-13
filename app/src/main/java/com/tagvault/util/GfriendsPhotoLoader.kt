package com.tagvault.util

import android.content.Context
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * 女优真人照片加载器（优化版）。
 *
 * 性能改进：
 * 1. 启动时预加载 Filetree 索引（只下载一次 4.6MB JSON）
 * 2. 构建快速查找表：CN名 → (目录, 文件名)
 * 3. 照片下载使用 Coil 缓存，不重复下载
 * 4. 全内存索引，毫秒级查找
 */
object GfriendsPhotoLoader {

    // CDN 镜像
    private val CDN_BASE = "https://cdn.jsdelivr.net/gh/xinxin8816/gfriends@master/Content"
    private val CDN_FASTLY = "https://fastly.jsdelivr.net/gh/xinxin8816/gfriends@master/Content"
    private val FILETREE_URL = "https://cdn.jsdelivr.net/gh/xinxin8816/gfriends@master/Filetree.json"
    private val FILETREE_URL_FASTLY = "https://fastly.jsdelivr.net/gh/xinxin8816/gfriends@master/Filetree.json"

    // 优先搜索的目录（CDN 不屏蔽）
    private val PRIORITY_DIRS = listOf("z-Derekhsu", "y-Minnano", "z-ラグジュTV", "y-AVDC")

    // CN→JP 名字映射
    private val CN_TO_JP: Map<String, String> = mapOf(
        "三上悠亚" to "三上悠亜","桃乃木香奈" to "桃乃木かな",
        "明里䌷" to "明里つむぎ","天使萌" to "天使もえ",
        "山手梨爱" to "山手梨愛","小宵虎南" to "小宵こなん",
        "枫可怜" to "楓カレン","七泽美亚" to "七沢みあ",
        "宫下玲奈" to "宮下玲奈","筱田优" to "篠田ゆう",
        "沙月惠奈" to "沙月恵奈","青空光" to "青空ひかり",
        "八挂海" to "八掛うみ","鹫尾芽衣" to "鷲尾めい",
        "凪沙优" to "凪沙ゆう","凉森玲梦" to "涼森れむ",
        "永野一夏" to "永野いち夏","白桃花" to "白桃はな",
        "水川堇" to "水川スミレ","白川柚子" to "白川ゆず",
        "柏木小夏" to "柏木こなつ","椎名空" to "椎名そら",
        "结城莉乃" to "結城りの","藤田梢" to "藤田こずえ",
        "宫岛芽衣" to "宮島めい","蓝芽美月" to "藍芽みずき",
        "羽咲美晴" to "羽咲みはる","东条夏" to "東條なつ",
        "黑川堇" to "黒川すみれ","日向真凛" to "ひなたまりん",
        "波多野结衣" to "波多野結衣","园田美樱" to "園田みおん",
        "楪可怜" to "楪カレン","恋渕桃菜" to "恋渕ももな",
        "真白爱梨" to "真白愛梨","佐仓绊" to "佐倉絆",
        "松野兰" to "松野蘭","夏希栗" to "夏希まろん",
        "小泉日向" to "小泉ひなた",
    )

    /** 快速查找条目 */
    data class PhotoEntry(val dir: String, val filename: String)

    /** 预加载的索引：CN名 → PhotoEntry */
    @Volatile
    private var photoIndex: Map<String, PhotoEntry>? = null

    @Volatile
    private var isIndexLoaded = false
    private val indexLoadLock = Any()

    /**
     * 预加载索引（建议在 Application.onCreate() 中调用）。
     * 下载 Filetree.json 并构建快速查找表。
     * 已加载则跳过。
     */
    suspend fun preloadIndex(context: Context) {
        if (isIndexLoaded) return
        val cacheFile = File(context.filesDir, "photo_index_cache.json")
        synchronized(indexLoadLock) {
            if (isIndexLoaded) return
            // 尝试从本地缓存加载
            if (cacheFile.exists() && cacheFile.length() > 0) {
                try {
                    photoIndex = parseIndexCache(cacheFile.readText())
                    isIndexLoaded = true
                    return
                } catch (_: Exception) { /* 缓存损坏，重新下载 */ }
            }
        }
        // 下载并构建
        withContext(Dispatchers.IO) {
            try {
                val jsonStr = downloadFiletree()
                if (jsonStr != null) {
                    val index = buildIndex(jsonStr)
                    synchronized(indexLoadLock) {
                        photoIndex = index
                        isIndexLoaded = true
                        // 缓存到本地
                        try { cacheFile.writeText(serializeIndex(index)) } catch (_: Exception) {}
                    }
                }
            } catch (_: Exception) {
                // 失败时尝试缓存
                synchronized(indexLoadLock) {
                    if (!isIndexLoaded) {
                        val cacheFile = File(context.filesDir, "photo_index_cache.json")
                        try {
                            if (cacheFile.exists()) {
                                photoIndex = parseIndexCache(cacheFile.readText())
                                isIndexLoaded = true
                            }
                        } catch (_: Exception) {}
                    }
                }
            }
        }
    }

    /** 获取女优头像的本地文件路径。先查缓存，再从 CDN 下载。 */
    suspend fun getPhoto(cnName: String, cacheDir: File): String {
        val safeName = cnName.replace(Regex("[/\\\\?%*:|\"<>]"), "_")
        val cached = File(cacheDir, "$safeName.jpg")
        if (cached.exists() && cached.length() > 0) return cached.absolutePath

        // 快速索引查找
        val entry = lookupPhoto(cnName)
        if (entry != null) {
            // 尝试多个 CDN
            for (base in listOf(CDN_BASE, CDN_FASTLY)) {
                val url = "$base/${entry.dir}/" + urlEncode(entry.filename)
                if (download(url, cached)) return cached.absolutePath
            }
        }

        return ""
    }

    /** 快速查找女优照片位置（毫秒级） */
    fun lookupPhoto(cnName: String): PhotoEntry? {
        val index = photoIndex ?: return null
        // 直接查找
        index[cnName]?.let { return it }
        // CN→JP 映射查找
        val jpName = CN_TO_JP[cnName]
        if (jpName != null) {
            index[jpName]?.let { return it }
        }
        // 模糊查找
        return index.entries.firstOrNull { (key, _) ->
            key.contains(cnName) || cnName.contains(key)
        }?.value
    }

    fun isKnown(name: String): Boolean = lookupPhoto(name) != null

    fun isReady(): Boolean = isIndexLoaded

    // ========== 内部实现 ==========

    private suspend fun downloadFiletree(): String? = withContext(Dispatchers.IO) {
        for (url in listOf(FILETREE_URL, FILETREE_URL_FASTLY)) {
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 20_000; conn.readTimeout = 20_000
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

    /** 从 Filetree JSON 构建精简索引：{女优名 → (最佳目录, 文件名)} */
    private fun buildIndex(jsonStr: String): Map<String, PhotoEntry> {
        val root = JSONObject(jsonStr)
        val content = root.getJSONObject("Content")
        val index = mutableMapOf<String, PhotoEntry>()

        for (dir in content.keys()) {
            val dirObj = content.getJSONObject(dir)
            for (key in dirObj.keys()) {
                if (!key.lowercase().endsWith(".jpg")) continue
                val value = dirObj.getString(key)
                val actualName = value.substringBefore("?")
                val actressName = key.removeSuffix(".jpg").removePrefix("AI-Fix-")

                // 只保留优先级最高的目录（PRIORITY_DIRS 优先）
                val existing = index[actressName]
                val newPriority = if (dir in PRIORITY_DIRS) 0 else 1
                val oldPriority = if (existing != null && existing.dir in PRIORITY_DIRS) 0 else 1

                if (existing == null || newPriority < oldPriority) {
                    // 优先非 AI-Fix 版本
                    val isAiFix = actualName.startsWith("AI-Fix-")
                    val existingIsAiFix = existing?.filename?.startsWith("AI-Fix-") ?: true
                    if (existing == null || (!isAiFix && existingIsAiFix) || newPriority < oldPriority) {
                        index[actressName] = PhotoEntry(dir, actualName)
                    }
                }
            }
        }

        return index
    }

    private fun serializeIndex(index: Map<String, PhotoEntry>): String {
        val json = JSONObject()
        for ((name, entry) in index) {
            val obj = JSONObject()
            obj.put("d", entry.dir)
            obj.put("f", entry.filename)
            json.put(name, obj)
        }
        return json.toString()
    }

    private fun parseIndexCache(jsonStr: String): Map<String, PhotoEntry> {
        val json = JSONObject(jsonStr)
        val map = mutableMapOf<String, PhotoEntry>()
        for (key in json.keys()) {
            val obj = json.getJSONObject(key)
            map[key] = PhotoEntry(obj.getString("d"), obj.getString("f"))
        }
        return map
    }

    private suspend fun download(urlStr: String, dest: File): Boolean = withContext(Dispatchers.IO) {
        try {
            val conn = URL(urlStr).openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000; conn.readTimeout = 15_000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 TagVault/1.0")
            if (conn.responseCode != 200) { conn.disconnect(); return@withContext false }
            conn.inputStream.use { input -> dest.outputStream().use { output -> input.copyTo(output) } }
            dest.length() > 0
        } catch (e: Exception) { false }
    }

    private fun urlEncode(s: String): String {
        return try { URLEncoder.encode(s, "UTF-8").replace("+", "%20") } catch (_: Exception) { s }
    }
}
