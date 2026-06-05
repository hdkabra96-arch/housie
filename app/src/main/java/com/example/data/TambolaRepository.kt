package com.example.data

import kotlinx.coroutines.flow.Flow

class TambolaRepository(private val dao: TambolaDao) {

  val allPrizes: Flow<List<GamePrize>> = dao.getAllPrizes()
  val allSessions: Flow<List<GameSession>> = dao.getAllSessions()

  suspend fun insertPrize(prize: GamePrize) {
    dao.insertPrize(prize)
  }

  suspend fun deletePrize(prize: GamePrize) {
    dao.deletePrize(prize)
  }

  suspend fun deletePrizeById(prizeId: Int) {
    dao.deletePrizeById(prizeId)
  }

  suspend fun insertSession(session: GameSession) {
    dao.insertSession(session)
  }

  suspend fun clearAllSessions() {
    dao.clearAllSessions()
  }

  // Active Game State operations
  suspend fun getActiveGameState(): ActiveGameState? {
    return dao.getActiveGameState()
  }

  suspend fun saveActiveGameState(state: ActiveGameState) {
    dao.saveActiveGameState(state)
  }

  suspend fun deleteActiveGameState() {
    dao.deleteActiveGameState()
  }
}
