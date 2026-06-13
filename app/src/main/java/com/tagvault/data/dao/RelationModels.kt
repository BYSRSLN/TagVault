package com.tagvault.data.dao

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import com.tagvault.data.entity.ActressEntity
import com.tagvault.data.entity.ActressTagCrossRef
import com.tagvault.data.entity.TagEntity

data class ActressWithTags(
    @Embedded val actress: ActressEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            ActressTagCrossRef::class,
            parentColumn = "actressId",
            entityColumn = "tagId"
        )
    )
    val tags: List<TagEntity>
)

data class TagWithActresses(
    @Embedded val tag: TagEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            ActressTagCrossRef::class,
            parentColumn = "tagId",
            entityColumn = "actressId"
        )
    )
    val actresses: List<ActressEntity>
)
