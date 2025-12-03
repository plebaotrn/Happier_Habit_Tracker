package com.example.happierhabittracker.ui.home.tabs

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.happierhabittracker.widget.HabitWidget
import com.example.happierhabittracker.data.database.HabitDatabase
import com.example.happierhabittracker.data.model.Habit
import com.example.happierhabittracker.data.repository.HabitRepository
import com.example.happierhabittracker.databinding.FragmentOverallBinding
import com.example.happierhabittracker.viewmodel.HabitViewModel
import com.example.happierhabittracker.viewmodel.HabitViewModelFactory

/**
 * Overall Tab Fragment - Shows comprehensive statistics ONLY
 * UPDATED: Removed habit list, showing only statistics card
 * Student: plebaotrn
 * Date: 2025-11-23
 */
class OverallFragment : Fragment() {

    private var _binding: FragmentOverallBinding? = null
    private val binding get() = _binding!!

    private lateinit var habitViewModel: HabitViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOverallBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize ViewModel
        val database = HabitDatabase.getDatabase(requireContext())
        val repository = HabitRepository(database.habitDao(), database.completionHistoryDao())
        val factory = HabitViewModelFactory(repository)
        habitViewModel = ViewModelProvider(this, factory)[HabitViewModel::class.java]

        observeHabits()
    }

    private fun observeHabits() {
        habitViewModel.allHabits.observe(viewLifecycleOwner) { habits ->
            val activeHabits = habits.filter { it.isActive }

            if (activeHabits.isEmpty()) {
                binding.emptyStateOverall.visibility = View.VISIBLE
                binding.statsCard.visibility = View.GONE
            } else {
                binding.emptyStateOverall.visibility = View.GONE
                binding.statsCard.visibility = View.VISIBLE
                updateStatistics(activeHabits)
            }
        }
    }

    private fun updateStatistics(habits: List<Habit>) {
        binding.apply {
            // Total habits
            textTotalHabits.text = habits.size.toString()

            // Total completions
            val totalCompletions = habits.sumOf { it.completedDays }
            textTotalCompletions.text = totalCompletions.toString()

            // Best streak
            val bestStreak = habits.maxOfOrNull { it.longestStreak } ?: 0
            textBestStreak.text = bestStreak.toString()

            // Average completion rate
            val avgRate = if (habits.isNotEmpty()) {
                habits.map { it.getCompletionRate() }.average()
            } else 0.0
            textAvgCompletion.text = String.format("%.0f%%", avgRate)

            // Active streaks
            val activeStreaks = habits.count { it.currentStreak > 0 }
            textActiveStreaks.text = activeStreaks.toString()

            // Most consistent habit
            val mostConsistent = habits.maxByOrNull { it.getCompletionRate() }
            textMostConsistent.text = mostConsistent?.name ?: "None"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}