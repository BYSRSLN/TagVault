package com.tagvault.data.dao

import androidx.room.*
import com.tagvault.data.entity.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tag: TagEntity): Long

    @Update
    suspend fun update(tag: TagEntity)

    @Delete
    suspend fun delete(tag: TagEntity)

    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun getById(id: Long): TagEntity?

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): TagEntity?

    @Query("SELECT * FROM tags WHERE name LIKE '%' || :query || '%'")
    fun searchByName(query: String): Flow<List<TagEntity>>

    @Transaction
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTagsWithActresses(): Flow<List<TagWithActresses>>

    @Query("SELECT * FROM tags WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Long>): List<TagEntity>

    @Query("UPDATE tags SET hitCount = hitCount + 1 WHERE id = :tagId")
    suspend fun incrementHitCount(tagId: Long)
}
