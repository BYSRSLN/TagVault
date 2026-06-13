package com.tagvault.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "actress_tag_cross_ref",
    primaryKeys = ["actressId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = ActressEntity::class,
            parentColumns = ["id"],
            childColumns = ["actressId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("actressId"),
        Index("tagId")
    ]
)
data class ActressTagCrossRef(
    val actressId: Long,
    val tagId: Long
)
