package com.example.happierhabittracker.ui.statistics

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.example.happierhabittracker.R
import com.example.happierhabittracker.data.database.HabitDatabase
import com.example.happierhabittracker.data.model.Habit
import com.example.happierhabittracker.data.repository.HabitRepository
import com.example.happierhabittracker.databinding.FragmentStatisticsBinding
import com.example.happierhabittracker.viewmodel.HabitViewModel
import com.example.happierhabittracker.viewmodel.HabitViewModelFactory
import java.text.SimpleDateFormat
import java.util.*

/**
 * Statistics Fragment - Displays overall habit statistics and insights
 * COS30017 - Additional screen demonstrating multi-screen navigation
 * Student: plebaotrn
 * Date: 2025-11-22 (FIXED)
 */
class StatisticsFragment : Fragment() {

    private var _binding: FragmentStatisticsBinding? = null
    private val binding get() = _binding!!

    private lateinit var habitViewModel: HabitViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStatisticsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // FIXED: Pass both DAOs to repository
        val database = HabitDatabase.getDatabase(requireContext())
        val repository = HabitRepository(database.habitDao(), database.completionHistoryDao())
        val factory = HabitViewModelFactory(repository)
        habitViewModel = ViewModelProvider(this, factory)[HabitViewModel::class.java]

        loadStatistics()
        setupButtons()
    }

    private fun loadStatistics() {
        habitViewModel.allHabits.observe(viewLifecycleOwner) { habits ->
            if (habits.isEmpty()) {
                showEmptyState()
            } else {
                displayStatistics(habits)
            }
        }
    }

    private fun showEmptyState() {
        binding.apply {
            scrollViewStats.visibility = View.GONE
            emptyStateLayout.visibility = View.VISIBLE
        }
    }

    private fun displayStatistics(habits: List<Habit>) {
        binding.apply {
            scrollViewStats.visibility = View.VISIBLE
            emptyStateLayout.visibility = View.GONE

            // Total Habits
            textTotalHabits.text = habits.size.toString()

            // Active Habits
            val activeHabits = habits.filter { it.isActive }
            textActiveHabits.text = activeHabits.size.toString()

            // Total Completed Days
            val totalCompleted = habits.sumOf { it.completedDays }
            textTotalCompleted.text = totalCompleted.toString()

            // Average Streak
            val avgStreak = if (habits.isNotEmpty()) {
                habits.map { it.currentStreak }.average()
            } else 0.0
            textAverageStreak.text = String.format("%.1f days", avgStreak)

            // Longest Streak Overall
            val longestStreakOverall = habits.maxOfOrNull { it.longestStreak } ?: 0
            textLongestStreak.text = "$longestStreakOverall days"

            // Current Longest Streak
            val currentLongestStreak = habits.maxOfOrNull { it.currentStreak } ?: 0
            textCurrentLongestStreak.text = "$currentLongestStreak days"

            // Best Habit (by current streak)
            val bestHabit = habits.maxByOrNull { it.currentStreak }
            textBestHabit.text = if (bestHabit != null) {
                "${bestHabit.icon} ${bestHabit.name} (${bestHabit.currentStreak} days)"
            } else {
                "None"
            }

            // Most Completed Habit
            val mostCompletedHabit = habits.maxByOrNull { it.completedDays }
            textMostCompleted.text = if (mostCompletedHabit != null) {
                "${mostCompletedHabit.icon} ${mostCompletedHabit.name} (${mostCompletedHabit.completedDays} days)"
            } else {
                "None"
            }

            // Category Breakdown
            val categoryMap = habits.groupBy { it.category }
            val categoryText = if (categoryMap.isNotEmpty()) {
                categoryMap.entries.sortedByDescending { it.value.size }
                    .joinToString("\n") { (category, habitList) ->
                        "• $category: ${habitList.size} habit${if (habitList.size > 1) "s" else ""}"
                    }
            } else {
                "No categories"
            }
            textCategoryBreakdown.text = categoryText

            // Overall Completion Rate
            val totalTargetDays = habits.sumOf { it.targetDays }
            val overallRate = if (totalTargetDays > 0) {
                // Calculate based on completion rate
                val avgCompletionRate = habits.map { it.getCompletionRate() }.average()
                minOf(avgCompletionRate.toFloat(), 100f)
            } else 0f

            textOverallRate.text = String.format("%.1f%%", overallRate)
            progressOverall.progress = overallRate.toInt()

            // Set progress color based on completion rate
            val progressColor = when {
                overallRate >= 80 -> R.color.green_success
                overallRate >= 50 -> R.color.orange_primary
                else -> R.color.red_error
            }
            progressOverall.setIndicatorColor(resources.getColor(progressColor, null))

            // Perfect Streaks (30+ days)
            val perfectStreakHabits = habits.filter { it.currentStreak >= 30 }
            textPerfectStreaks.text = perfectStreakHabits.size.toString()

            // Completed Today
            val today = Calendar.getInstance()
            val completedToday = habits.count { habit ->
                habit.lastCompletedDate?.let { lastDate ->
                    val lastCompleted = Calendar.getInstance().apply { time = Date(lastDate) }
                    today.get(Calendar.YEAR) == lastCompleted.get(Calendar.YEAR) &&
                            today.get(Calendar.DAY_OF_YEAR) == lastCompleted.get(Calendar.DAY_OF_YEAR)
                } ?: false
            }
            textCompletedToday.text = "$completedToday / ${activeHabits.size}"

            // Oldest Habit
            val oldestHabit = habits.minByOrNull { it.createdDate }
            oldestHabit?.let { habit ->
                val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                textOldestHabit.text = "${habit.icon} ${habit.name}\n${dateFormat.format(Date(habit.createdDate))}"
            } ?: run {
                textOldestHabit.text = "None"
            }

            // Newest Habit
            val newestHabit = habits.maxByOrNull { it.createdDate }
            newestHabit?.let { habit ->
                val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                textNewestHabit.text = "${habit.icon} ${habit.name}\n${dateFormat.format(Date(habit.createdDate))}"
            } ?: run {
                textNewestHabit.text = "None"
            }

            // Motivational Message
            val motivationalMessage = when {
                overallRate >= 90 -> "🏆 Outstanding! You're a habit master!"
                overallRate >= 75 -> "🌟 Excellent work! Keep it up!"
                overallRate >= 50 -> "💪 Good progress! You're doing great!"
                overallRate >= 25 -> "🌱 Keep going! Every day counts!"
                else -> "🚀 Start small, dream big!"
            }
            textMotivationalMessage.text = motivationalMessage
        }
    }

    private fun setupButtons() {
        binding.buttonBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.buttonAddNewHabit.setOnClickListener {
            findNavController().navigate(R.id.action_statisticsFragment_to_addHabitFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}