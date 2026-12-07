package com.equipo.ecoquiz.features.game

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions")
    suspend fun getAll(): List<Question>

    @Query("SELECT * FROM questions WHERE category = :category")
    suspend fun getByCategory(category: String): List<Question>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAll(questions: List<Question>)
}
