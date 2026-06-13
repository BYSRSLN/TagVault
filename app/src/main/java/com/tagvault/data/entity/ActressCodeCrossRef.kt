package com.tagvault.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "actress_code_cross_ref",
    primaryKeys = ["actressId", "codeId"],
    foreignKeys = [
        ForeignKey(
            entity = ActressEntity::class,
            parentColumns = ["id"],
            childColumns = ["actressId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CodeEntity::class,
            parentColumns = ["id"],
            childColumns = ["codeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("actressId"),
        Index("codeId")
    ]
)
data class ActressCodeCrossRef(
    val actressId: Long,
    val codeId: Long
)
