package com.tagvault.data.repository

import com.tagvault.data.dao.AchievementDao
import com.tagvault.data.dao.ActressDao
import com.tagvault.data.dao.ActressWithTags
import com.tagvault.data.dao.CodeDao
import com.tagvault.data.dao.CodeWithActresses
import com.tagvault.data.dao.ProfileDao
import com.tagvault.data.dao.TagDao
import com.tagvault.data.dao.TagWithActresses
import com.tagvault.data.entity.AchievementEntity
import com.tagvault.data.entity.ActressCodeCrossRef
import com.tagvault.data.entity.ActressEntity
import com.tagvault.data.entity.ActressTagCrossRef
import com.tagvault.data.entity.CodeEntity
import com.tagvault.data.entity.HitRecordEntity
import com.tagvault.data.entity.ProfileEntity
import com.tagvault.data.entity.TagEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.*

class ActressRepository(
    private val actressDao: ActressDao,
    private val tagDao: TagDao,
    private val codeDao: CodeDao,
    private val profileDao: ProfileDao,
    private val achievementDao: AchievementDao
) {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    // ========== Profile ==========
    val allProfiles: Flow<List<ProfileEntity>> = profileDao.getAllProfiles()
    val activeProfileId: Flow<Long> = profileDao.getActiveProfile().map { it?.id ?: 0L }

    suspend fun initializeProfiles() = profileDao.initializeDefault()
    suspend fun switchProfile(profileId: Long) { profileDao.setActiveProfile(profileId) }
    suspend fun createProfile(name: String): Long = profileDao.insert(ProfileEntity(name = name, isActive = false))
    suspend fun deleteProfile(profile: ProfileEntity) {
        val actresses = actressDao.getActressesByProfile(profile.id).first()
        actresses.forEach { actressDao.delete(it) }
        profileDao.delete(profile)
    }
    suspend fun renameProfile(profileId: Long, newName: String) {
        val profile = profileDao.getById(profileId) ?: return
        profileDao.update(profile.copy(name = newName))
    }

    // ========== Actress CRUD ==========
    val allActresses: Flow<List<ActressEntity>> = activeProfileId.flatMapLatest { actressDao.getActressesByProfile(it) }
    val allActressesWithTags: Flow<List<ActressWithTags>> = activeProfileId.flatMapLatest { actressDao.getAllActressesWithTagsByProfile(it) }

    suspend fun addActress(name: String): Long {
        val profileId = activeProfileId.first()
        // 去重：检查当前 profile 下是否已存在同名女优
        val existing = actressDao.getByNameAndProfile(name.trim(), profileId)
        if (existing != null) return existing.id
        return actressDao.insert(ActressEntity(name = name.trim(), profileId = profileId))
    }

    suspend fun addActressesBatch(names: List<String>): Int {
        val profileId = activeProfileId.first()
        val entities = names.map { ActressEntity(name = it.trim(), profileId = profileId) }
        actressDao.insertAll(entities)
        return entities.size
    }

    suspend fun updateActress(actress: ActressEntity) = actressDao.update(actress)
    suspend fun deleteActress(actress: ActressEntity) = actressDao.delete(actress)
    suspend fun updateActressNote(actressId: Long, note: String) = actressDao.updateNote(actressId, note)
    suspend fun updateActressRating(actressId: Long, rating: Int) = actressDao.updateRating(actressId, rating)
    suspend fun updateActressPhotoPath(actressId: Long, path: String) = actressDao.updatePhotoPath(actressId, path)
    suspend fun incrementDuelWins(actressId: Long) = actressDao.incrementDuelWins(actressId)
    fun getDuelRanking() = actressDao.getDuelRanking()
    suspend fun getActressById(id: Long) = actressDao.getById(id)
    suspend fun getActressWithTags(id: Long) = actressDao.getActressWithTags(id)
    suspend fun getActressesByIds(ids: List<Long>) = actressDao.getByIds(ids)
    fun searchActress(query: String) = actressDao.searchByName(query)

    // ========== Tag CRUD ==========
    val allTags: Flow<List<TagEntity>> = tagDao.getAllTags()
    val allTagsWithActresses: Flow<List<TagWithActresses>> = tagDao.getAllTagsWithActresses()

    suspend fun addTag(name: String): Long {
        val existing = tagDao.getByName(name)
        return if (existing != null) existing.id else tagDao.insert(TagEntity(name = name))
    }

    suspend fun updateTag(tag: TagEntity) = tagDao.update(tag)
    suspend fun deleteTag(tag: TagEntity) = tagDao.delete(tag)
    suspend fun getTagById(id: Long) = tagDao.getById(id)
    suspend fun getTagsByIds(ids: List<Long>) = tagDao.getByIds(ids)
    fun searchTag(query: String) = tagDao.searchByName(query)

    // ========== Link operations ==========
    suspend fun linkTag(actressId: Long, tagId: Long) = actressDao.linkTag(ActressTagCrossRef(actressId, tagId))
    suspend fun unlinkTag(actressId: Long, tagId: Long) = actressDao.unlinkTag(ActressTagCrossRef(actressId, tagId))

    fun getActressesByTagId(tagId: Long) = actressDao.getActressesByTagId(tagId)
    fun getActressesByMultipleTags(tagIds: List<Long>, useAnd: Boolean) =
        if (useAnd) actressDao.getActressesByMultipleTagIdsAnd(tagIds, tagIds.size)
        else actressDao.getActressesByMultipleTagIdsOr(tagIds)

    suspend fun hitActress(actressId: Long) {
        val now = System.currentTimeMillis()
        actressDao.incrementHitCount(actressId, now)
        val awt = actressDao.getActressWithTags(actressId) ?: return
        awt.tags.forEach { tag -> tagDao.incrementHitCount(tag.id) }
        val today = dateFormat.format(Date())
        achievementDao.insertHitRecord(HitRecordEntity(actressId = actressId, dateKey = today))
    }

    // ========== Achievements ==========
    val allAchievements: Flow<List<AchievementEntity>> = achievementDao.getAll()

    suspend fun checkAndUnlockAchievements(): List<String> {
        val newlyUnlocked = mutableListOf<String>()
        val actresses = allActresses.first()
        val tags = allTags.first()
        val totalHits = actresses.sumOf { it.hitCount }
        val today = dateFormat.format(Date())
        val todayHits = achievementDao.hitCountForDay(today)
        val distinctDays = achievementDao.distinctDayCount()
        val hitTags = tags.count { it.hitCount > 0 }

        suspend fun unlock(key: String) {
            if (achievementDao.getByKey(key) == null) {
                achievementDao.insert(AchievementEntity(key = key))
                newlyUnlocked.add(key)
            }
        }

        if (actresses.isNotEmpty()) unlock("first_actress")
        if (actresses.size >= 10) unlock("ten_actresses")
        if (totalHits >= 1) unlock("first_hit")
        if (todayHits >= 5) unlock("five_hits_today")
        if (totalHits >= 50) unlock("fifty_hits_total")
        if (totalHits >= 100) unlock("hundred_hits")
        if (actresses.any { it.hitCount >= 10 }) unlock("ten_on_one")
        if (hitTags >= 10) unlock("ten_tags")
        if (tags.isNotEmpty() && tags.all { it.hitCount > 0 }) unlock("all_tags")
        if (distinctDays >= 7) unlock("seven_days")

        return newlyUnlocked
    }

    fun hitCountsByDay() = achievementDao.hitCountsByDay()

    // ========== Code CRUD ==========
    val allCodes: Flow<List<CodeEntity>> = codeDao.getAllCodes()
    val allCodesWithActresses: Flow<List<CodeWithActresses>> = codeDao.getAllCodesWithActresses()

    suspend fun addCode(code: String, title: String = ""): Long {
        val existing = codeDao.getByCode(code)
        return if (existing != null) existing.id else codeDao.insert(CodeEntity(code = code, title = title))
    }

    suspend fun addCodeFull(code: String, title: String = "", actressIds: List<Long> = emptyList()): Long {
        val codeId = addCode(code, title)
        actressIds.forEach { codeDao.linkActress(ActressCodeCrossRef(it, codeId)) }
        return codeId
    }

    suspend fun updateCode(code: CodeEntity) = codeDao.update(code)
    suspend fun deleteCode(code: CodeEntity) = codeDao.delete(code)
    suspend fun getCodeById(id: Long) = codeDao.getById(id)
    suspend fun getCodeByCode(code: String) = codeDao.getByCode(code)
    fun searchCode(query: String) = codeDao.search(query)
    suspend fun getCodeWithActresses(id: Long) = codeDao.getCodeWithActresses(id)

    fun getCodesByActressId(actressId: Long) = codeDao.getCodesByActressId(actressId)

    suspend fun linkCodeToActress(actressId: Long, codeId: Long) = codeDao.linkActress(ActressCodeCrossRef(actressId, codeId))
    suspend fun unlinkCodeFromActress(actressId: Long, codeId: Long) = codeDao.unlinkActress(ActressCodeCrossRef(actressId, codeId))

    suspend fun hitCode(codeId: Long) {
        val now = System.currentTimeMillis()
        codeDao.incrementHitCount(codeId, now)
        val linkedActressIds = codeDao.getActressIdsByCodeId(codeId)
        linkedActressIds.forEach { actressId ->
            actressDao.incrementHitCount(actressId, now)
        }
        val cwa = codeDao.getCodeWithActresses(codeId)
        cwa?.actresses?.forEach { actress ->
            val actressWithTags = actressDao.getActressWithTags(actress.id)
            actressWithTags?.tags?.forEach { tag ->
                tagDao.incrementHitCount(tag.id)
            }
        }
    }

    suspend fun getCodeCountByActressId(actressId: Long): Int = codeDao.getCodeCountByActressId(actressId)

    suspend fun recommendCode(): CodeEntity? {
        val unhit = codeDao.getUnhitCodes()
        if (unhit.isNotEmpty()) return unhit.random()
        return codeDao.getOldestHitCode()
    }

    suspend fun countCodes(): Int = codeDao.count()
    suspend fun insertAllCodes(codes: List<CodeEntity>) = codeDao.insertAll(codes)

    // ========== 导入导出 ==========

    suspend fun exportToJson(): String {
        val awtList = allActressesWithTags.first()
        val tags = allTags.first()
        val codes = allCodes.first()

        val sb = StringBuilder()
        sb.appendLine("=== TagVault Backup ===")
        sb.appendLine("@tags")
        tags.forEach { sb.appendLine("${it.name}|${it.hitCount}") }
        sb.appendLine("@codes")
        codes.forEach { sb.appendLine("${it.code}|${it.title}|${it.hitCount}") }
        sb.appendLine("@actresses")
        awtList.forEach { awt ->
            val tagNames = awt.tags.joinToString(",") { it.name }
            sb.appendLine("${awt.actress.name}|${awt.actress.rating}|${awt.actress.hitCount}|${awt.actress.duelWins}|${awt.actress.note.replace("|", "/")}|$tagNames")
        }
        return sb.toString()
    }

    suspend fun importFromJson(data: String): String {
        val lines = data.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.firstOrNull()?.startsWith("=== TagVault Backup ===") != true) return "无效的序列码"

        var section = ""
        val tagMap = mutableMapOf<String, Long>()
        val codeSet = mutableSetOf<String>()
        var imported = 0

        for (line in lines.drop(1)) {
            when {
                line == "@tags" -> section = "tags"
                line == "@codes" -> section = "codes"
                line == "@actresses" -> section = "actresses"
                section == "tags" -> {
                    val parts = line.split("|")
                    if (parts.size >= 1) tagMap[parts[0]] = addTag(parts[0])
                }
                section == "codes" -> {
                    val parts = line.split("|")
                    if (parts.size >= 1 && parts[0] !in codeSet) {
                        addCode(parts[0], parts.getOrElse(1) { "" })
                        codeSet.add(parts[0])
                    }
                }
                section == "actresses" -> {
                    val parts = line.split("|")
                    if (parts.size >= 1) {
                        val aid = addActress(parts[0])
                        if (parts.size >= 2 && parts[1].toIntOrNull() != null) updateActressRating(aid, parts[1].toInt())
                        val tagNames = if (parts.size >= 6) parts[5].split(",") else emptyList()
                        tagNames.forEach { tn -> tagMap[tn.trim()]?.let { linkTag(aid, it) } }
                        imported++
                    }
                }
            }
        }
        return "成功导入 $imported 位女优，${tagMap.size} 个标签"
    }
}
