package com.tagvault.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "codes")
data class CodeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val code: String,
    val title: String = "",
    val coverPath: String = "",
    val releaseDate: String = "",
    val hitCount: Int = 0,
    val lastHitAt: Long = 0
)
