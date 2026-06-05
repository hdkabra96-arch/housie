package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TambolaDao {

  // Game Prizes Queries
  @Query("SELECT * FROM game_prizes ORDER BY isCustom ASC, id ASC")
  fun getAllPrizes(): Flow<List<GamePrize>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPrize(prize: GamePrize)

  @Delete
  suspend fun deletePrize(prize: GamePrize)

  @Query("DELETE FROM game_prizes WHERE id = :prizeId")
  suspend fun deletePrizeById(prizeId: Int)

  // Game Sessions Queries
  @Query("SELECT * FROM game_sessions ORDER BY timestamp DESC")
  fun getAllSessions(): Flow<List<GameSession>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSession(session: GameSession)

  @Query("DELETE FROM game_sessions")
  suspend fun clearAllSessions()

  // Active Game State Queries
  @Query("SELECT * FROM active_game_state WHERE id = 1")
  suspend fun getActiveGameState(): ActiveGameState?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun saveActiveGameState(state: ActiveGameState)

  @Query("DELETE FROM active_game_state WHERE id = 1")
  suspend fun deleteActiveGameState()
}
