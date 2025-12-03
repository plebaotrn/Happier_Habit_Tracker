package com.example.happierhabittracker.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.happierhabittracker.data.dao.CompletionHistoryDao
import com.example.happierhabittracker.data.dao.HabitDao
import com.example.happierhabittracker.data.model.CompletionHistory
import com.example.happierhabittracker.data.model.Habit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Room database for Habit tracker.
 *
 * NOTE: We added CompletionHistory as a new entity. Database version bumped to 2.
 * During development we use fallbackToDestructiveMigration for simplicity — replace with proper migrations before release.
 */
@Database(entities = [Habit::class, CompletionHistory::class], version = 2, exportSchema = false)
abstract class HabitDatabase : RoomDatabase() {

    abstract fun habitDao(): HabitDao
    abstract fun completionHistoryDao(): CompletionHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: HabitDatabase? = null

        fun getDatabase(context: Context): HabitDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HabitDatabase::class.java,
                    "habit_database"
                )
                    // For development only. Add migrations for production.
                    .fallbackToDestructiveMigration()
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    populateDatabase(database.habitDao())
                }
            }
        }

        suspend fun populateDatabase(habitDao: HabitDao) {
            // If you want to pre-populate sample habits, you can keep/adjust this code.
            // For safety this example does not insert CompletionHistory rows here.
            val sampleHabits = listOf(
                Habit(
                    name = "Morning Meditation",
                    description = "10 minutes of mindful meditation to start the day",
                    category = "Mindfulness",
                    icon = "\uD83E\uDDD8",
                    color = 0xFF4CAF50.toInt(),
                    targetDays = 7,
                    currentStreak = 3,
                    longestStreak = 5,
                    completedDays = 12
                ),
                Habit(
                    name = "Drink Water",
                    description = "Drink 8 glasses of water throughout the day",
                    category = "Health",
                    icon = "\uD83D\uDCA7",
                    color = 0xFF2196F3.toInt(),
                    targetDays = 7,
                    currentStreak = 2,
                    longestStreak = 4,
                    completedDays = 20
                )
            )

            sampleHabits.forEach { habit ->
                habitDao.insert(habit)
            }
        }
    }
}