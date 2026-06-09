package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_prizes")
data class GamePrize(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val name: String,
  val amountCoins: Int,
  val isCustom: Boolean = false
)

@Entity(tableName = "game_sessions")
data class GameSession(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val timestamp: Long,
  val calledNumbersCsv: String,
  val mainWinnerPrizeName: String,
  val potCoinsClaimed: Int,
  val winnerName: String = "Host"
)

@Entity(tableName = "active_game_state")
data class ActiveGameState(
  @PrimaryKey val id: Int = 1,
  val gameInProgress: Boolean,
  val calledNumbersCsv: String,
  val currentNumber: Int?,
  val potCoins: Int,
  val lastUpdated: Long = System.currentTimeMillis()
)
