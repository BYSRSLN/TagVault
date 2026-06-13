package com.tagvault.data.dao

import androidx.room.*
import com.tagvault.data.entity.AchievementEntity
import com.tagvault.data.entity.HitRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AchievementDao {

    @Query("SELECT * FROM achievements")
    fun getAll(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements WHERE `key` = :key LIMIT 1")
    suspend fun getByKey(key: String): AchievementEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(achievement: AchievementEntity)

    @Insert
    suspend fun insertHitRecord(record: HitRecordEntity)

    @Query("SELECT * FROM hit_records ORDER BY timestamp DESC")
    fun getAllHitRecords(): Flow<List<HitRecordEntity>>

    @Query("SELECT dateKey, COUNT(*) as cnt FROM hit_records GROUP BY dateKey ORDER BY dateKey DESC LIMIT 7")
    fun hitCountsByDay(): Flow<List<DayHitCount>>

    @Query("SELECT COUNT(*) FROM hit_records WHERE dateKey = :dateKey")
    suspend fun hitCountForDay(dateKey: String): Int

    @Query("SELECT COUNT(DISTINCT dateKey) FROM hit_records")
    suspend fun distinctDayCount(): Int

    @Query("SELECT COUNT(DISTINCT dateKey) FROM hit_records WHERE actressId = :actressId")
    suspend fun distinctDayCountForActress(actressId: Long): Int
}

data class DayHitCount(
    val dateKey: String,
    val cnt: Int
)
