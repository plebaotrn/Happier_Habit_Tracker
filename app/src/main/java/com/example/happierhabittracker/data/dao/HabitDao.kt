package com.example.happierhabittracker.data.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.happierhabittracker.data.model.Habit

/**
 * DAO (Data Access Object) for Habit entity
 * Demonstrates full CRUD operations for COS30017
 */
@Dao
interface HabitDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(habit: Habit): Long

    @Query("SELECT * FROM habits WHERE isActive = 1 ORDER BY createdDate DESC")
    fun getAllHabits(): LiveData<List<Habit>>

    @Query("SELECT * FROM habits WHERE id = :habitId")
    fun getHabitById(habitId: Int): LiveData<Habit?>

    @Query("SELECT * FROM habits WHERE category = :category AND isActive = 1")
    fun getHabitsByCategory(category: String): LiveData<List<Habit>>

    @Query("SELECT COUNT(*) FROM habits WHERE isActive = 1")
    fun getHabitCount(): LiveData<Int>

    @Update
    suspend fun update(habit: Habit)

    @Delete
    suspend fun delete(habit: Habit)

    @Query("UPDATE habits SET isActive = 0 WHERE id = :habitId")
    suspend fun softDelete(habitId: Int)

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()

    @Query("SELECT * FROM habits WHERE isActive = 1 ORDER BY createdDate DESC")
    suspend fun getAllHabitsSync(): List<Habit>
}