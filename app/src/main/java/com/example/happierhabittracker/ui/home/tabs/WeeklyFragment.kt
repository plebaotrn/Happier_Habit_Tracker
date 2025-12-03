package com.example.happierhabittracker.ui.home.tabs

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.ViewModelProvider
import com.example.happierhabittracker.widget.HabitWidget
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.happierhabittracker.data.database.HabitDatabase
import com.example.happierhabittracker.data.model.Habit
import com.example.happierhabittracker.data.repository.HabitRepository
import com.example.happierhabittracker.databinding.FragmentWeeklyBinding
import com.example.happierhabittracker.ui.home.HomeFragmentDirections
import com.example.happierhabittracker.viewmodel.HabitViewModel
import com.example.happierhabittracker.viewmodel.HabitViewModelFactory
import kotlinx.coroutines.launch
import java.util.*

/**
 * Weekly Tab Fragment - Shows habits with 7-day completion indicators
 * UPDATED: Sort habits - incomplete first, completed at the end
 * Student: plebaotrn
 * Date: 2025-11-23
 */
class WeeklyFragment : Fragment() {

    private var _binding: FragmentWeeklyBinding? = null
    private val binding get() = _binding!!

    private lateinit var habitViewModel: HabitViewModel
    private lateinit var repository: HabitRepository
    private lateinit var weeklyAdapter: WeeklyHabitAdapter

    // Store completion counts for sorting
    private val habitCompletionCounts = mutableMapOf<Int, Int>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWeeklyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize ViewModel
        val database = HabitDatabase.getDatabase(requireContext())
        repository = HabitRepository(database.habitDao(), database.completionHistoryDao())
        val factory = HabitViewModelFactory(repository)
        habitViewModel = ViewModelProvider(this, factory)[HabitViewModel::class.java]

        setupRecyclerView()
        observeHabits()
    }

    private fun setupRecyclerView() {
        weeklyAdapter = WeeklyHabitAdapter(
            onToggleDay = { habitId, dateMidnight, currentlyCompleted ->
                // Toggle completion
                lifecycleScope.launch {
                    if (currentlyCompleted) {
                        habitViewModel.removeCompletionForDate(habitId, dateMidnight)
                    } else {
                        habitViewModel.addCompletionForDate(habitId, dateMidnight)
                    }
                    // Refresh the completions for the habit after toggle
                    loadAndSetCompletionsForHabit(habitId)

                    // UPDATE WIDGET
                    HabitWidget.updateWidgets(requireContext())

                    // Re-sort the list after toggle
                    habitViewModel.allHabits.value?.let { habits ->
                        displaySortedHabits(habits.filter { it.isActive })
                    }
                }
            },
            onItemClick = { habit -> navigateToDetail(habit) }
        )

        binding.recyclerViewWeekly.apply {
            adapter = weeklyAdapter
            layoutManager = LinearLayoutManager(requireContext())
            setHasFixedSize(true)
        }
    }

    private fun observeHabits() {
        habitViewModel.allHabits.observe(viewLifecycleOwner) { habits ->
            val activeHabits = habits.filter { it.isActive }

            if (activeHabits.isEmpty()) {
                binding.recyclerViewWeekly.visibility = View.GONE
                binding.emptyStateWeekly.visibility = View.VISIBLE
            } else {
                binding.recyclerViewWeekly.visibility = View.VISIBLE
                binding.emptyStateWeekly.visibility = View.GONE

                // Load completions and sort habits
                displaySortedHabits(activeHabits)
            }
        }
    }

    /**
     * Load completions for all habits and display them sorted
     */
    private fun displaySortedHabits(habits: List<Habit>) {
        lifecycleScope.launch {
            val (start, end) = computeCurrentWeekRange()

            // Load completions for all habits
            habits.forEach { habit ->
                val completions = habitViewModel.getCompletionsForWeekSync(habit.id, start, end)
                val datesSet = completions.map { it.completionDate }.toSet()
                habitCompletionCounts[habit.id] = datesSet.size
                weeklyAdapter.setCompletionsForHabit(habit.id, datesSet)
            }

            // Sort habits: incomplete first, completed at the end
            val sortedHabits = habits.sortedWith(compareBy(
                // First criteria: Target reached (false comes first, so incomplete habits first)
                { habit ->
                    val completedThisWeek = habitCompletionCounts[habit.id] ?: 0
                    completedThisWeek >= habit.targetDays
                },
                // Second criteria: Completion count (descending for incomplete, so closer to target first)
                { habit ->
                    val completedThisWeek = habitCompletionCounts[habit.id] ?: 0
                    if (completedThisWeek >= habit.targetDays) {
                        completedThisWeek // Completed habits sorted by count
                    } else {
                        -(completedThisWeek) // Incomplete habits with more progress first
                    }
                }
            ))

            weeklyAdapter.submitList(sortedHabits)
        }
    }

    private fun loadAndSetCompletionsForHabit(habitId: Int) {
        lifecycleScope.launch {
            val (start, end) = computeCurrentWeekRange()
            val completions = habitViewModel.getCompletionsForWeekSync(habitId, start, end)
            val datesSet = completions.map { it.completionDate }.toSet()
            habitCompletionCounts[habitId] = datesSet.size
            weeklyAdapter.setCompletionsForHabit(habitId, datesSet)
        }
    }

    private fun computeCurrentWeekRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        // Move to Sunday (start of week)
        val dow = Calendar.SUNDAY
        while (cal.get(Calendar.DAY_OF_WEEK) != dow) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        val start = cal.timeInMillis

        // Move to Saturday (end of week)
        cal.add(Calendar.DAY_OF_YEAR, 6)
        val end = cal.timeInMillis

        return Pair(start, end)
    }

    /**
     * Navigate to habit detail screen
     */
    private fun navigateToDetail(habit: Habit) {
        val action = HomeFragmentDirections.actionHomeFragmentToHabitDetailFragment(habit.id)
        findNavController().navigate(action)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}