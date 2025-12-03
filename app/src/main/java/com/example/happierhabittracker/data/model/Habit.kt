package com.example.happierhabittracker.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Calendar
import java.util.Date

/**
 * Entity class representing a Habit in the Room database
 * COS30017 - Mobile Application Development
 * Student: plebaotrn
 */
@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val name: String,
    val description: String,
    val category: String, // ex: "Health", "Productivity", "Mindfulness"
    val icon: String, // emoji or icon identifier
    val color: Int, // color resource for the habit card
    val targetDays: Int, // how many days per week
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val completedDays: Int = 0,
    val createdDate: Long = System.currentTimeMillis(),
    val lastCompletedDate: Long? = null,
    val isActive: Boolean = true
) {
    /**
     * Return true if habit is completed today (based on lastCompletedDate)
     */
    fun isCompleted(): Boolean {
        lastCompletedDate?.let { last ->
            val today = Calendar.getInstance()
            val lastCal = Calendar.getInstance().apply { time = Date(last) }
            return today.get(Calendar.YEAR) == lastCal.get(Calendar.YEAR)
                    && today.get(Calendar.DAY_OF_YEAR) == lastCal.get(Calendar.DAY_OF_YEAR)
        }
        return false
    }

    /**
     * Simple completion rate calculation: completedDays vs (targetDays * number of weeks)
     * For UI usage we provide a simple heuristic: completedDays divided by targetDays*4 (approx 4 weeks)
     * You may improve to use real date ranges / history when CompletionHistory is added.
     */
    fun getCompletionRate(): Float {
        if (targetDays <= 0) return 0f
        // Simple heuristic: assume 4-week window
        val expected = (targetDays * 4).coerceAtLeast(1)
        return (completedDays.toFloat() / expected.toFloat()) * 100f
    }
}