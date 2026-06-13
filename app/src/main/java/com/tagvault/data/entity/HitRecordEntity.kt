package com.tagvault.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "hit_records")
data class HitRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val actressId: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val dateKey: String = ""
)
