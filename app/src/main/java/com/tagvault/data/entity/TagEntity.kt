package com.tagvault.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val hitCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
