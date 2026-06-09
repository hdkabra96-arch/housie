package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [GamePrize::class, GameSession::class, ActiveGameState::class], version = 3, exportSchema = false)
abstract class TambolaDatabase : RoomDatabase() {

  abstract fun tambolaDao(): TambolaDao

  companion object {
    @Volatile
    private var INSTANCE: TambolaDatabase? = null

    fun getDatabase(context: Context, scope: CoroutineScope): TambolaDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          TambolaDatabase::class.java,
          "tambola_party_database"
        )
        .fallbackToDestructiveMigration()
        .addCallback(DatabaseCallback(scope))
        .build()
        INSTANCE = instance
        instance
      }
    }
  }

  private class DatabaseCallback(
    private val scope: CoroutineScope
  ) : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
      super.onCreate(db)
      INSTANCE?.let { database ->
        scope.launch(Dispatchers.IO) {
          prepopulateDatabase(database.tambolaDao())
        }
      }
    }

    private suspend fun prepopulateDatabase(dao: TambolaDao) {
      // Seed initial game prizes matching screenshots exactly
      dao.insertPrize(GamePrize(name = "Early Five", amountCoins = 50, isCustom = false))
      dao.insertPrize(GamePrize(name = "Top Line", amountCoins = 100, isCustom = false))
      dao.insertPrize(GamePrize(name = "Full House", amountCoins = 500, isCustom = false))
      dao.insertPrize(GamePrize(name = "Middle Line", amountCoins = 80, isCustom = false))
      dao.insertPrize(GamePrize(name = "Four Corners", amountCoins = 60, isCustom = false))
      dao.insertPrize(GamePrize(name = "Bottom Line", amountCoins = 80, isCustom = false))

      // Seed a couple of historical sessions to make the UI look polished right from the start!
      dao.insertSession(
        GameSession(
          timestamp = System.currentTimeMillis() - 86400000, // 1 day ago
          calledNumbersCsv = "7,21,12,45,18,52,60,89",
          mainWinnerPrizeName = "Top Line",
          potCoinsClaimed = 250,
          winnerName = "Rahul Kabra"
        )
      )
      dao.insertSession(
        GameSession(
          timestamp = System.currentTimeMillis() - 172800000, // 2 days ago
          calledNumbersCsv = "11,15,22,23,56,67,73,81",
          mainWinnerPrizeName = "Early Five",
          potCoinsClaimed = 150,
          winnerName = "Priya Sharma"
        )
      )
    }
  }
}
