package com.equipo.ecoquiz.features.game

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "questions")
data class Question(
    @PrimaryKey val id: String,
    val text: String,
    val options: List<String>,
    val correctIndex: Int,
    val category: String = DEFAULT_CATEGORY,
    val explanation: String = ""
) {
    companion object {
        const val DEFAULT_CATEGORY = "reciclaje"
    }
}
