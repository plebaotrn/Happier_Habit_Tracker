package com.example.happierhabittracker.ui.detail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.happierhabittracker.widget.HabitWidget
import androidx.navigation.fragment.navArgs
import com.example.happierhabittracker.R
import com.example.happierhabittracker.data.database.HabitDatabase
import com.example.happierhabittracker.data.model.Habit
import com.example.happierhabittracker.data.repository.HabitRepository
import com.example.happierhabittracker.databinding.FragmentHabitDetailBinding
import com.example.happierhabittracker.viewmodel.HabitViewModel
import com.example.happierhabittracker.viewmodel.HabitViewModelFactory
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

/**
 * Habit Detail Fragment - Displays detailed information about a habit
 * UPDATED: Toggle completion for today (Complete/Undo)
 * Student: plebaotrn
 * Date: 2025-11-23
 */
class HabitDetailFragment : Fragment() {

    private var _binding: FragmentHabitDetailBinding? = null
    private val binding get() = _binding!!

    private lateinit var habitViewModel: HabitViewModel
    private lateinit var repository: HabitRepository
    private val args: HabitDetailFragmentArgs by navArgs()

    private var currentHabit: Habit? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHabitDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize ViewModel
        val database = HabitDatabase.getDatabase(requireContext())
        repository = HabitRepository(database.habitDao(), database.completionHistoryDao())
        val factory = HabitViewModelFactory(repository)
        habitViewModel = ViewModelProvider(this, factory)[HabitViewModel::class.java]

        loadHabitDetails()
        setupButtons()
    }

    /**
     * Load habit details from database
     */
    private fun loadHabitDetails() {
        habitViewModel.getHabitById(args.habitId).observe(viewLifecycleOwner) { habit ->
            habit?.let {
                currentHabit = it
                displayHabitDetails(it)
            } ?: run {
                Toast.makeText(requireContext(), "Habit not found", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }
        }
    }

    /**
     * Display habit details in UI
     */
    private fun displayHabitDetails(habit: Habit) {
        binding.apply {
            // Header section
            textHabitName.text = habit.name
            textHabitIcon.text = habit.icon
            textDescription.text = habit.description
            textCategory.text = "Category: ${habit.category}"
            textTargetDays.text = "Target: ${habit.targetDays} days per week"
            textCompletedDays.text = "Completed: ${habit.completedDays} days"
            textCurrentStreak.text = "Current Streak: ${habit.currentStreak} days"
            textLongestStreak.text = "Longest Streak: ${habit.longestStreak} days"

            // Statistics
            textCurrentStreak.text = habit.currentStreak.toString()
            textLongestStreak.text = habit.longestStreak.toString()
            textCompletedDays.text = habit.completedDays.toString()

            // Adjusted calculation for completion rate per week
            val completionRate = (habit.completedDays / habit.targetDays.toFloat()) * 100
            textCompletionRate.text = String.format("%.0f%%", completionRate)
            progressBarDetail.progress = minOf(completionRate.toInt(), 100)

            // Set progress color based on completion rate
            val progressColor = when {
                completionRate >= 80 -> R.color.green_success
                completionRate >= 50 -> R.color.orange_primary
                else -> R.color.red_error
            }
            progressBarDetail.setIndicatorColor(resources.getColor(progressColor, null))

            // Dates
            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            textCreatedDate.text = "Created: ${dateFormat.format(Date(habit.createdDate))}"

            // Days active
            val daysActive = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - habit.createdDate)
            textDaysActive.text = "Active for: $daysActive days"

            // Check if completed today using CompletionHistory
            lifecycleScope.launch {
                val todayMidnight = repository.normalizeMillisToMidnight(System.currentTimeMillis())
                val isCompletedToday = habitViewModel.isCompletedOnDate(habit.id, todayMidnight)

                habit.lastCompletedDate?.let { lastDate ->
                    val lastCompletedDate = Date(lastDate)
                    textLastCompleted.text = "Last completed: ${dateFormat.format(lastCompletedDate)}"
                } ?: run {
                    textLastCompleted.text = "Not completed yet"
                }

                // Update button state based on today's completion
                updateButtonState(isCompletedToday)
            }

            // Set card background color
            cardDetail.setCardBackgroundColor(habit.color)

            // Motivational message based on streak
            val motivationMessage = when {
                habit.currentStreak == 0 -> "Start your journey today! 🌱"
                habit.currentStreak < 7 -> "Keep going! You're building momentum! 💪"
                habit.currentStreak < 30 -> "Amazing progress! You're on fire! 🔥"
                habit.currentStreak < 100 -> "Incredible dedication! You're a champion! 🏆"
                else -> "Legendary status achieved! 👑"
            }
            textMotivation.text = motivationMessage
        }
    }

    /**
     * Update button state based on completion status
     */
    private fun updateButtonState(isCompletedToday: Boolean) {
        binding.buttonMarkComplete.apply {
            if (isCompletedToday) {
                text = "↻ Undo Today"
                isEnabled = true
                setBackgroundColor(resources.getColor(R.color.orange_primary, null))
            } else {
                text = "✓ Mark Complete"
                isEnabled = true
                setBackgroundColor(resources.getColor(R.color.green_success, null))
            }
        }
    }

    /**
     * Setup button click listeners
     */
    private fun setupButtons() {
        binding.buttonMarkComplete.setOnClickListener {
            currentHabit?.let { habit ->
                toggleCompletionForToday(habit)
            }
        }

        binding.buttonEdit.setOnClickListener {
            currentHabit?.let { habit ->
                val action = HabitDetailFragmentDirections
                    .actionHabitDetailFragmentToEditHabitFragment(habit.id)
                findNavController().navigate(action)
            }
        }

        binding.buttonDelete.setOnClickListener {
            showDeleteConfirmationDialog()
        }

        binding.buttonBack.setOnClickListener {
            findNavController().navigateUp()
        }
    }

    /**
     * UPDATED: Toggle completion for today (add or remove)
     */
    private fun toggleCompletionForToday(habit: Habit) {
        lifecycleScope.launch {
            val todayMidnight = repository.normalizeMillisToMidnight(System.currentTimeMillis())
            val isCompletedToday = habitViewModel.isCompletedOnDate(habit.id, todayMidnight)

            if (isCompletedToday) {
                // Remove completion (Undo)
                habitViewModel.removeCompletionForDate(habit.id, todayMidnight)
                Toast.makeText(
                    requireContext(),
                    "↺ ${habit.name} unmarked for today",
                    Toast.LENGTH_SHORT
                ).show()
                updateButtonState(false)
            } else {
                // Add completion
                habitViewModel.addCompletionForDate(habit.id, todayMidnight)
                Toast.makeText(
                    requireContext(),
                    "🎉 Great job! Habit completed!",
                    Toast.LENGTH_SHORT
                ).show()
                updateButtonState(true)
            }

            // UPDATE WIDGET
            HabitWidget.updateWidgets(requireContext())

            // Refresh the habit data
            loadHabitDetails()
        }
    }

    /**
     * Show delete confirmation dialog
     */
    private fun showDeleteConfirmationDialog() {
        currentHabit?.let { habit ->
            AlertDialog.Builder(requireContext())
                .setTitle("Delete Habit")
                .setMessage("Are you sure you want to delete '${habit.name}'? This action cannot be undone.")
                .setIcon(R.drawable.ic_delete)
                .setPositiveButton("Delete") { dialog, _ ->
                    habitViewModel.delete(habit)
                    Toast.makeText(requireContext(), "Habit deleted", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                    findNavController().navigateUp()
                }
                .setNegativeButton("Cancel") { dialog, _ ->
                    dialog.dismiss()
                }
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}