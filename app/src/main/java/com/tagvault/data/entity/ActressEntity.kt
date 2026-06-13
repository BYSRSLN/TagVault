package com.tagvault.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "actresses")
data class ActressEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val hitCount: Int = 0,
    val profileId: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val lastHitAt: Long = 0,
    val rating: Int = 0,
    val note: String = "",
    val photoPath: String = "",
    val duelWins: Int = 0
)
