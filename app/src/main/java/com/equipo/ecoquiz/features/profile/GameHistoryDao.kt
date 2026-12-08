package com.equipo.ecoquiz.features.profile

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: GameHistoryEntry)

    @Query("SELECT * FROM game_history WHERE accountId = :accountId ORDER BY playedAt DESC")
    suspend fun getAllByAccount(accountId: String): List<GameHistoryEntry>

    @Query("SELECT * FROM game_history WHERE accountId = :accountId ORDER BY playedAt DESC")
    fun observeByAccount(accountId: String): Flow<List<GameHistoryEntry>>
}
