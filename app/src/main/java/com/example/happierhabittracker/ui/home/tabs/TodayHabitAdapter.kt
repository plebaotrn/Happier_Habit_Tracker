package com.example.happierhabittracker.ui.home.tabs

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.happierhabittracker.data.model.Habit
import com.example.happierhabittracker.databinding.ItemTodayHabitBinding

/**
 * Adapter for Today tab - Simple habit list with mark complete button
 * UPDATED: Added onItemClick for navigation to detail
 */
class TodayHabitAdapter(
    private val onCompleteClick: (Habit) -> Unit,
    private val onItemClick: (Habit) -> Unit
) : ListAdapter<Habit, TodayHabitAdapter.TodayViewHolder>(HabitDiffCallback()) {

    // Map of habitId to completion status for today
    private val completionStatusMap = mutableMapOf<Int, Boolean>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TodayViewHolder {
        val binding = ItemTodayHabitBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TodayViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TodayViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    /**
     * Update completion status for habits
     */
    fun setCompletionStatus(statusMap: Map<Int, Boolean>) {
        completionStatusMap.clear()
        completionStatusMap.putAll(statusMap)
        notifyDataSetChanged()
    }

    inner class TodayViewHolder(
        private val binding: ItemTodayHabitBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(habit: Habit) {
            binding.apply {
                textHabitIcon.text = habit.icon
                textHabitName.text = habit.name
                textStreak.text = "${habit.currentStreak} day streak"

                // Use backgroundTintList to preserve circular shape
                val lightColor = adjustColorAlpha(habit.color, 0.3f)
                iconColorBackground.backgroundTintList =
                    android.content.res.ColorStateList.valueOf(lightColor)

                // Check if completed today from the status map
                val isCompletedToday = completionStatusMap[habit.id] ?: false

                if (isCompletedToday) {
                    buttonMarkComplete.text = "✓ Completed"
                    buttonMarkComplete.isEnabled = false
                    buttonMarkComplete.alpha = 0.6f
                    cardHabit.alpha = 0.7f
                } else {
                    buttonMarkComplete.text = "Mark Complete"
                    buttonMarkComplete.isEnabled = true
                    buttonMarkComplete.alpha = 1.0f
                    cardHabit.alpha = 1.0f
                }

                // Sync button color with habit color
                buttonMarkComplete.backgroundTintList =
                    android.content.res.ColorStateList.valueOf(habit.color)

                // UPDATED: Card click listener for navigation
                cardHabit.setOnClickListener {
                    onItemClick(habit)
                }

                // Button click for marking complete
                buttonMarkComplete.setOnClickListener {
                    onCompleteClick(habit)
                }
            }
        }

        /**
         * Adjust color alpha for lighter background
         */
        private fun adjustColorAlpha(color: Int, factor: Float): Int {
            val alpha = (255 * factor).toInt()
            val red = Color.red(color)
            val green = Color.green(color)
            val blue = Color.blue(color)
            return Color.argb(alpha, red, green, blue)
        }
    }

    private class HabitDiffCallback : DiffUtil.ItemCallback<Habit>() {
        override fun areItemsTheSame(oldItem: Habit, newItem: Habit) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Habit, newItem: Habit) = oldItem == newItem
    }
}