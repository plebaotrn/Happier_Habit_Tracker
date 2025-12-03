package com.example.happierhabittracker.data.repository

import androidx.lifecycle.LiveData
import com.example.happierhabittracker.data.dao.CompletionHistoryDao
import com.example.happierhabittracker.data.dao.HabitDao
import com.example.happierhabittracker.data.model.CompletionHistory
import com.example.happierhabittracker.data.model.Habit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.max

/**
 * Repository class for Habit data
 * COS30017 - MVVM Architecture pattern
 *
 * Extended to manage per-day completion history (CompletionHistory).
 */
class HabitRepository(
    private val habitDao: HabitDao,
    private val completionHistoryDao: CompletionHistoryDao
) {

    val allHabits: LiveData<List<Habit>> = habitDao.getAllHabits()
    val habitCount: LiveData<Int> = habitDao.getHabitCount()

    fun getHabitById(id: Int): LiveData<Habit?> = habitDao.getHabitById(id)

    fun getHabitsByCategory(category: String): LiveData<List<Habit>> = habitDao.getHabitsByCategory(category)

    suspend fun insert(habit: Habit): Long = withContext(Dispatchers.IO) {
        habitDao.insert(habit)
    }

    suspend fun update(habit: Habit) = withContext(Dispatchers.IO) {
        habitDao.update(habit)
    }

    suspend fun delete(habit: Habit) = withContext(Dispatchers.IO) {
        habitDao.delete(habit)
    }

    suspend fun softDelete(habitId: Int) = withContext(Dispatchers.IO) {
        habitDao.softDelete(habitId)
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        habitDao.deleteAllHabits()
    }

    // ----------------------------
    // CompletionHistory operations
    // ----------------------------

    /**
     * Add a completion record for a habit on the specified date (dateMidnight must be normalized to midnight).
     *
     * This method:
     * - inserts a CompletionHistory row if none exists for (habitId, dateMidnight)
     * - increments Habit.completedDays and updates lastCompletedDate/currentStreak/longestStreak when applicable
     *
     * NOTE: For simplicity this function increments currentStreak when the completion is for today.
     * For robust historic toggles / accurate streak recomputation you should re-calculate streaks from history.
     */
    suspend fun addCompletionForDate(habitId: Int, dateMidnight: Long) = withContext(Dispatchers.IO) {
        // avoid duplicate
        val existing = completionHistoryDao.findByHabitAndDate(habitId, dateMidnight)
        if (existing != null) return@withContext

        // insert completion history
        completionHistoryDao.insert(CompletionHistory(habitId = habitId, completionDate = dateMidnight))

        // Update habit counters (use synchronous DAO helper to fetch current data)
        val habits = habitDao.getAllHabitsSync()
        val habit = habits.firstOrNull { it.id == habitId } ?: return@withContext

        val newCompletedDays = habit.completedDays + 1

        // If the completion is for today -> update lastCompletedDate and increment streak
        val todayMidnight = normalizeMillisToMidnight(System.currentTimeMillis())
        val isToday = dateMidnight == todayMidnight

        val newCurrentStreak = if (isToday) habit.currentStreak + 1 else habit.currentStreak
        val newLongestStreak = max(habit.longestStreak, newCurrentStreak)

        val updatedHabit = habit.copy(
            completedDays = newCompletedDays,
            currentStreak = newCurrentStreak,
            longestStreak = newLongestStreak,
            lastCompletedDate = if (isToday) System.currentTimeMillis() else habit.lastCompletedDate
        )

        habitDao.update(updatedHabit)
    }

    /**
     * Remove completion for a habit on a specific date (dateMidnight normalized to midnight).
     *
     * This method deletes the CompletionHistory row(s) and decrements completedDays (not below 0).
     * If removing today's completion this also clears lastCompletedDate (simple approach).
     * For accurate streak recalculation after historical deletes, recompute streaks from history.
     */
    suspend fun removeCompletionForDate(habitId: Int, dateMidnight: Long) = withContext(Dispatchers.IO) {
        completionHistoryDao.deleteByHabitAndDate(habitId, dateMidnight)

        // Update habit counters
        val habits = habitDao.getAllHabitsSync()
        val habit = habits.firstOrNull { it.id == habitId } ?: return@withContext

        val newCompletedDays = (habit.completedDays - 1).coerceAtLeast(0)

        val todayMidnight = normalizeMillisToMidnight(System.currentTimeMillis())
        val isToday = dateMidnight == todayMidnight

        val newCurrentStreak = if (isToday) 0 else habit.currentStreak // conservative approach
        val newLastCompleted = if (isToday) null else habit.lastCompletedDate

        // Note: recomputing streaks accurately is left as future work
        val updatedHabit = habit.copy(
            completedDays = newCompletedDays,
            currentStreak = newCurrentStreak,
            lastCompletedDate = newLastCompleted
        )

        habitDao.update(updatedHabit)
    }

    /**
     * Return completion history rows for a habit between start and end (inclusive).
     */
    suspend fun getCompletionsForHabitBetween(habitId: Int, start: Long, end: Long): List<CompletionHistory> = withContext(Dispatchers.IO) {
        completionHistoryDao.getCompletionsForHabitBetween(habitId, start, end)
    }

    /**
     * Check whether a completion exists for habitId on the specified date (normalized to midnight).
     */
    suspend fun isCompletedOnDate(habitId: Int, dateMidnight: Long): Boolean = withContext(Dispatchers.IO) {
        completionHistoryDao.findByHabitAndDate(habitId, dateMidnight) != null
    }

    /**
     * Helper: normalize given millis to midnight in device timezone.
     */
    fun normalizeMillisToMidnight(timeMillis: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = timeMillis }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}