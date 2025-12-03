package com.example.happierhabittracker.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.example.happierhabittracker.data.model.CompletionHistory

@Dao
interface CompletionHistoryDao {

    @Insert
    suspend fun insert(completion: CompletionHistory): Long

    @Delete
    suspend fun delete(completion: CompletionHistory)

    @Query("DELETE FROM completion_history WHERE habitId = :habitId AND completionDate = :date")
    suspend fun deleteByHabitAndDate(habitId: Int, date: Long)

    @Query("SELECT * FROM completion_history WHERE habitId = :habitId AND completionDate BETWEEN :start AND :end")
    suspend fun getCompletionsForHabitBetween(habitId: Int, start: Long, end: Long): List<CompletionHistory>

    @Query("SELECT * FROM completion_history WHERE habitId = :habitId AND completionDate = :date LIMIT 1")
    suspend fun findByHabitAndDate(habitId: Int, date: Long): CompletionHistory?
}

