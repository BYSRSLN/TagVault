package com.tagvault.data.dao

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import com.tagvault.data.entity.ActressCodeCrossRef
import com.tagvault.data.entity.ActressEntity
import com.tagvault.data.entity.CodeEntity

data class CodeWithActresses(
    @Embedded val code: CodeEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            ActressCodeCrossRef::class,
            parentColumn = "codeId",
            entityColumn = "actressId"
        )
    )
    val actresses: List<ActressEntity>
)

data class ActressWithCodes(
    @Embedded val actress: ActressEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            ActressCodeCrossRef::class,
            parentColumn = "actressId",
            entityColumn = "codeId"
        )
    )
    val codes: List<CodeEntity>
)
