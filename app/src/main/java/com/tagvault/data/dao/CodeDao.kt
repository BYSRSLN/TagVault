package com.tagvault.data.dao

import androidx.room.*
import com.tagvault.data.entity.ActressCodeCrossRef
import com.tagvault.data.entity.CodeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CodeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(code: CodeEntity): Long

    @Update
    suspend fun update(code: CodeEntity)

    @Delete
    suspend fun delete(code: CodeEntity)

    @Query("SELECT * FROM codes ORDER BY code ASC")
    fun getAllCodes(): Flow<List<CodeEntity>>

    @Query("SELECT * FROM codes WHERE id = :id")
    suspend fun getById(id: Long): CodeEntity?

    @Query("SELECT * FROM codes WHERE code = :code LIMIT 1")
    suspend fun getByCode(code: String): CodeEntity?

    @Query("SELECT * FROM codes WHERE code LIKE '%' || :query || '%' OR title LIKE '%' || :query || '%' ORDER BY code ASC")
    fun search(query: String): Flow<List<CodeEntity>>

    @Transaction
    @Query("SELECT * FROM codes ORDER BY code ASC")
    fun getAllCodesWithActresses(): Flow<List<CodeWithActresses>>

    @Transaction
    @Query("SELECT * FROM codes WHERE id = :id")
    suspend fun getCodeWithActresses(id: Long): CodeWithActresses?

    @Transaction
    @Query("""
        SELECT c.* FROM codes c
        INNER JOIN actress_code_cross_ref ref ON c.id = ref.codeId
        WHERE ref.actressId = :actressId
        ORDER BY c.code ASC
    """)
    fun getCodesByActressId(actressId: Long): Flow<List<CodeEntity>>

    @Query("UPDATE codes SET hitCount = hitCount + 1, lastHitAt = :now WHERE id = :codeId")
    suspend fun incrementHitCount(codeId: Long, now: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun linkActress(crossRef: ActressCodeCrossRef)

    @Delete
    suspend fun unlinkActress(crossRef: ActressCodeCrossRef)

    @Query("SELECT * FROM codes WHERE hitCount = 0 ORDER BY code ASC")
    suspend fun getUnhitCodes(): List<CodeEntity>

    @Query("SELECT * FROM codes ORDER BY lastHitAt ASC LIMIT 1")
    suspend fun getOldestHitCode(): CodeEntity?

    @Query("SELECT COUNT(*) FROM codes")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(codes: List<CodeEntity>)

    @Query("SELECT actressId FROM actress_code_cross_ref WHERE codeId = :codeId")
    suspend fun getActressIdsByCodeId(codeId: Long): List<Long>

    @Query("SELECT COUNT(*) FROM actress_code_cross_ref WHERE actressId = :actressId")
    suspend fun getCodeCountByActressId(actressId: Long): Int
}
