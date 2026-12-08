package com.equipo.ecoquiz.features.profile

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_history")
data class GameHistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val accountId: String,
    val userName: String,
    val score: Int,
    val correctCount: Int,
    val totalQuestions: Int,
    val maxStreak: Int,
    val category: String?,
    val isEndless: Boolean = false,
    val playedAt: Long = System.currentTimeMillis()
)
