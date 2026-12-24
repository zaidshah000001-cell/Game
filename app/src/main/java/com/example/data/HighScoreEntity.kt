package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "high_scores")
data class HighScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val playerName: String,
    val score: Int,
    val stageReached: Int,
    val maxCombo: Int,
    val bossesDefeated: Int,
    val timestamp: Long = System.currentTimeMillis()
)
