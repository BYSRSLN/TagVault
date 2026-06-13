package com.tagvault.data.dao

import androidx.room.*
import com.tagvault.data.entity.ActressEntity
import com.tagvault.data.entity.ActressTagCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface ActressDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(actress: ActressEntity): Long

    @Update
    suspend fun update(actress: ActressEntity)

    @Delete
    suspend fun delete(actress: ActressEntity)

    @Query("SELECT * FROM actresses ORDER BY createdAt DESC")
    fun getAllActresses(): Flow<List<ActressEntity>>

    @Query("SELECT * FROM actresses WHERE profileId = :profileId ORDER BY lastHitAt DESC, createdAt DESC")
    fun getActressesByProfile(profileId: Long): Flow<List<ActressEntity>>

    @Query("SELECT * FROM actresses WHERE id = :id")
    suspend fun getById(id: Long): ActressEntity?

    @Query("SELECT * FROM actresses WHERE name = :name AND profileId = :profileId LIMIT 1")
    suspend fun getByNameAndProfile(name: String, profileId: Long): ActressEntity?

    @Query("SELECT * FROM actresses WHERE name LIKE '%' || :query || '%'")
    fun searchByName(query: String): Flow<List<ActressEntity>>

    @Transaction
    @Query("SELECT * FROM actresses ORDER BY lastHitAt DESC, createdAt DESC")
    fun getAllActressesWithTags(): Flow<List<ActressWithTags>>

    @Transaction
    @Query("SELECT * FROM actresses WHERE profileId = :profileId ORDER BY lastHitAt DESC, createdAt DESC")
    fun getAllActressesWithTagsByProfile(profileId: Long): Flow<List<ActressWithTags>>

    @Transaction
    @Query("SELECT * FROM actresses WHERE id = :id")
    suspend fun getActressWithTags(id: Long): ActressWithTags?

    @Transaction
    @Query("""
        SELECT a.* FROM actresses a
        INNER JOIN actress_tag_cross_ref ref ON a.id = ref.actressId
        WHERE ref.tagId = :tagId
        ORDER BY a.lastHitAt DESC, a.createdAt DESC
    """)
    fun getActressesByTagId(tagId: Long): Flow<List<ActressEntity>>

    @Transaction
    @Query("""
        SELECT a.* FROM actresses a
        INNER JOIN actress_tag_cross_ref ref ON a.id = ref.actressId
        WHERE ref.tagId IN (:tagIds)
        GROUP BY a.id
        HAVING COUNT(DISTINCT ref.tagId) = :tagCount
        ORDER BY a.lastHitAt DESC, a.createdAt DESC
    """)
    fun getActressesByMultipleTagIdsAnd(tagIds: List<Long>, tagCount: Int): Flow<List<ActressEntity>>

    @Transaction
    @Query("""
        SELECT DISTINCT a.* FROM actresses a
        INNER JOIN actress_tag_cross_ref ref ON a.id = ref.actressId
        WHERE ref.tagId IN (:tagIds)
        ORDER BY a.lastHitAt DESC, a.createdAt DESC
    """)
    fun getActressesByMultipleTagIdsOr(tagIds: List<Long>): Flow<List<ActressEntity>>

    @Query("UPDATE actresses SET note = :note WHERE id = :actressId")
    suspend fun updateNote(actressId: Long, note: String)

    @Query("UPDATE actresses SET rating = :rating WHERE id = :actressId")
    suspend fun updateRating(actressId: Long, rating: Int)

    @Query("UPDATE actresses SET hitCount = hitCount + 1, lastHitAt = :now WHERE id = :actressId")
    suspend fun incrementHitCount(actressId: Long, now: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun linkTag(crossRef: ActressTagCrossRef)

    @Delete
    suspend fun unlinkTag(crossRef: ActressTagCrossRef)

    @Query("SELECT * FROM actresses WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Long>): List<ActressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(actresses: List<ActressEntity>)

    @Query("UPDATE actresses SET photoPath = :path WHERE id = :actressId")
    suspend fun updatePhotoPath(actressId: Long, path: String)

    @Query("UPDATE actresses SET duelWins = duelWins + 1 WHERE id = :actressId")
    suspend fun incrementDuelWins(actressId: Long)

    @Query("SELECT * FROM actresses ORDER BY duelWins DESC LIMIT 20")
    fun getDuelRanking(): Flow<List<ActressEntity>>
}
