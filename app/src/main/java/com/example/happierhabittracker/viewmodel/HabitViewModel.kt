package com.example.happierhabittracker.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.happierhabittracker.data.model.CompletionHistory
import com.example.happierhabittracker.data.model.Habit
import com.example.happierhabittracker.data.repository.HabitRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

class HabitViewModel(private val repository: HabitRepository) : ViewModel() {

    val allHabits: LiveData<List<Habit>> = repository.allHabits
    val habitCount: LiveData<Int> = repository.habitCount

    fun getHabitById(id: Int): LiveData<Habit?> = repository.getHabitById(id)

    fun getHabitsByCategory(category: String): LiveData<List<Habit>> = repository.getHabitsByCategory(category)

    fun insert(habit: Habit) = viewModelScope.launch {
        repository.insert(habit)
    }

    fun update(habit: Habit) = viewModelScope.launch {
        repository.update(habit)
    }

    fun delete(habit: Habit) = viewModelScope.launch {
        repository.delete(habit)
    }

    fun softDelete(habitId: Int) = viewModelScope.launch {
        repository.softDelete(habitId)
    }

    fun markAsCompleted(habit: Habit) = viewModelScope.launch {
        val updatedHabit = habit.copy(
            completedDays = habit.completedDays + 1,
            currentStreak = habit.currentStreak + 1,
            longestStreak = maxOf(habit.longestStreak, habit.currentStreak + 1),
            lastCompletedDate = System.currentTimeMillis()
        )
        repository.update(updatedHabit)
    }

    fun restartHabit(habit: Habit) = viewModelScope.launch {
        val updatedHabit = habit.copy(
            completedDays = 0,
            lastCompletedDate = System.currentTimeMillis()
        )
        repository.update(updatedHabit)
    }

    // ----------------------------
    // Completion history helpers
    // ----------------------------

    fun addCompletionForDate(habitId: Int, dateMidnight: Long) = viewModelScope.launch {
        repository.addCompletionForDate(habitId, dateMidnight)
    }

    fun removeCompletionForDate(habitId: Int, dateMidnight: Long) = viewModelScope.launch {
        repository.removeCompletionForDate(habitId, dateMidnight)
    }

    /**
     * Synchronous helper (suspend) to get completions for a week.
     * Call from a coroutine (e.g., lifecycleScope.launch { ... }).
     */
    suspend fun getCompletionsForWeekSync(habitId: Int, start: Long, end: Long): List<CompletionHistory> = withContext(Dispatchers.IO) {
        repository.getCompletionsForHabitBetween(habitId, start, end)
    }

    suspend fun isCompletedOnDate(habitId: Int, dateMidnight: Long): Boolean = withContext(Dispatchers.IO) {
        repository.isCompletedOnDate(habitId, dateMidnight)
    }
}