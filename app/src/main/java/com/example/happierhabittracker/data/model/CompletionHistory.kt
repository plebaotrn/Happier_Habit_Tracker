package com.example.happierhabittracker.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * CompletionHistory entity - Tracks daily habit completions
 * COS30017 - Mobile Application Development
 * Student: plebaotrn
 * Date: 2025-11-22
 */
@Entity(
    tableName = "completion_history",
    foreignKeys = [
        ForeignKey(
            entity = Habit::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["habitId", "completionDate"], unique = true)]
)
data class CompletionHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val habitId: Int,
    val completionDate: Long // Normalized to midnight
)