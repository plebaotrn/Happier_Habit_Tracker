package com.example.happierhabittracker.ui.home.tabs

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.happierhabittracker.R
import com.example.happierhabittracker.data.model.Habit
import com.example.happierhabittracker.databinding.ItemWeeklyHabitBinding
import java.util.*

/**
 * Adapter for Weekly tab - Shows habits with 7-day circle indicators
 * UPDATED: Combined style with habit card design
 * Student: plebaotrn
 * Date: 2025-11-23
 */
class WeeklyHabitAdapter(
    private val onToggleDay: (habitId: Int, dateMidnight: Long, currentlyCompleted: Boolean) -> Unit,
    private val onItemClick: (Habit) -> Unit
) : ListAdapter<Habit, WeeklyHabitAdapter.WeeklyViewHolder>(HabitDiffCallback()) {

    // Map of habitId -> set of completionDate (midnight millis)
    private val completionsMap = mutableMapOf<Int, Set<Long>>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WeeklyViewHolder {
        val binding = ItemWeeklyHabitBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return WeeklyViewHolder(binding)
    }

    override fun onBindViewHolder(holder: WeeklyViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    /**
     * Update completion dates for a specific habit
     */
    fun setCompletionsForHabit(habitId: Int, dates: Set<Long>) {
        completionsMap[habitId] = dates
        // Refresh only items containing this habitId
        val index = currentList.indexOfFirst { it.id == habitId }
        if (index >= 0) notifyItemChanged(index)
    }

    inner class WeeklyViewHolder(
        private val binding: ItemWeeklyHabitBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(habit: Habit) {
            binding.apply {
                // Set habit card background color
                cardWeeklyHabit.setCardBackgroundColor(habit.color)

                // Header info
                textHabitIcon.text = habit.icon
                textHabitName.text = habit.name
                textCategory.text = habit.category
                textStreak.text = "${habit.currentStreak} day streak"
                textHabitDescription.text = habit.description
                textTargetDays.text = "Target: ${habit.targetDays}/7 days"

                // Compute the 7 dates for the current week (Sunday..Saturday)
                val weekDates = computeCurrentWeekMidnights()
                val completedSet = completionsMap[habit.id] ?: emptySet()

                // Render 7 circles (use views from binding)
                val circleViews = listOf(
                    binding.circleSun, binding.circleMon, binding.circleTue,
                    binding.circleWed, binding.circleThu, binding.circleFri, binding.circleSat
                )

                // Check if target is reached
                val completedThisWeek = completedSet.size

                for (i in weekDates.indices) {
                    val dateMillis = weekDates[i]
                    val circle = circleViews[i]
                    val isDone = completedSet.contains(dateMillis)

                    if (isDone) {
                        circle.setBackgroundResource(R.drawable.circle_day_filled)
                        circle.setTextColor(ContextCompat.getColor(binding.root.context, android.R.color.white))
                    } else {
                        circle.setBackgroundResource(R.drawable.circle_day_empty)
                        circle.setTextColor(ContextCompat.getColor(binding.root.context, R.color.white))
                    }

                    circle.setOnClickListener {
                        onToggleDay(habit.id, dateMillis, isDone)
                    }
                }

                // Weekly progress visualization
                val progressPercentage = minOf((completedThisWeek * 100) / habit.targetDays.coerceAtLeast(1), 100)
                progressBarWeekly.progress = progressPercentage
                textWeeklyProgress.text = "$completedThisWeek/${habit.targetDays}"

                // Set progress indicator color - white on colored background
                progressBarWeekly.setIndicatorColor(
                    ContextCompat.getColor(binding.root.context, android.R.color.white)
                )

                // Set track color with transparency
                progressBarWeekly.trackColor = ContextCompat.getColor(binding.root.context, android.R.color.white) and 0x4DFFFFFF.toInt()

                // Visual feedback when target is reached
                val targetReached = completedThisWeek >= habit.targetDays
                if (targetReached) {
                    // Add visual indicator that target is complete
                    textWeeklyProgress.text = "✓ $completedThisWeek/${habit.targetDays} Complete!"
                    cardWeeklyHabit.elevation = 8f
                } else {
                    cardWeeklyHabit.elevation = 4f
                }

                // Card click listener for navigation to detail
                cardWeeklyHabit.setOnClickListener {
                    onItemClick(habit)
                }
            }
        }

        /**
         * Compute Sunday..Saturday midnights for current week
         */
        private fun computeCurrentWeekMidnights(): List<Long> {
            val cal = Calendar.getInstance()
            // Set to current date's midnight
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)

            // Move to Sunday
            val dow = Calendar.SUNDAY
            while (cal.get(Calendar.DAY_OF_WEEK) != dow) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }

            val week = mutableListOf<Long>()
            for (i in 0..6) {
                week.add(cal.timeInMillis)
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return week
        }
    }

    private class HabitDiffCallback : DiffUtil.ItemCallback<Habit>() {
        override fun areItemsTheSame(oldItem: Habit, newItem: Habit) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Habit, newItem: Habit) = oldItem == newItem
    }
}