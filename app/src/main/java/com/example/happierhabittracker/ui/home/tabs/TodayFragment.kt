package com.example.happierhabittracker.ui.home.tabs

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import com.example.happierhabittracker.widget.HabitWidget
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.happierhabittracker.R
import com.example.happierhabittracker.data.database.HabitDatabase
import com.example.happierhabittracker.data.model.Habit
import com.example.happierhabittracker.data.repository.HabitRepository
import com.example.happierhabittracker.databinding.FragmentTodayBinding
import com.example.happierhabittracker.ui.home.HomeFragmentDirections
import com.example.happierhabittracker.viewmodel.HabitViewModel
import com.example.happierhabittracker.viewmodel.HabitViewModelFactory
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Today Tab Fragment - Shows simple habit list with mark complete feature
 * UPDATED: Added navigation to habit detail on card click
 * Student: plebaotrn
 * Date: 2025-11-23
 */
class TodayFragment : Fragment() {

    private var _binding: FragmentTodayBinding? = null
    private val binding get() = _binding!!

    private lateinit var habitViewModel: HabitViewModel
    private lateinit var repository: HabitRepository
    private lateinit var todayAdapter: TodayHabitAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTodayBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize ViewModel - pass both DAOs to repository
        val database = HabitDatabase.getDatabase(requireContext())
        repository = HabitRepository(database.habitDao(), database.completionHistoryDao())
        val factory = HabitViewModelFactory(repository)
        habitViewModel = ViewModelProvider(this, factory)[HabitViewModel::class.java]

        setupRecyclerView()
        observeHabits()
    }

    private fun setupRecyclerView() {
        // UPDATED: Added onItemClick callback for navigation
        todayAdapter = TodayHabitAdapter(
            onCompleteClick = { habit -> markHabitComplete(habit) },
            onItemClick = { habit -> navigateToDetail(habit) }
        )

        binding.recyclerViewToday.apply {
            adapter = todayAdapter
            layoutManager = LinearLayoutManager(requireContext())
            setHasFixedSize(true)
        }

        // Enhanced ItemTouchHelper with visual feedback
        val itemTouchHelperCallback = object : ItemTouchHelper.SimpleCallback(
            0,
            ItemTouchHelper.LEFT
        ) {
            private val deleteIcon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_delete)
            private val background = ColorDrawable(Color.RED)

            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return

                val habit = todayAdapter.currentList.getOrNull(position) ?: return

                // Delete the habit immediately
                habitViewModel.delete(habit)

                // Show Snackbar with Undo option
                Snackbar.make(binding.root, "\"${habit.name}\" deleted", Snackbar.LENGTH_LONG)
                    .setAction("UNDO") {
                        habitViewModel.insert(habit)
                    }
                    .setActionTextColor(ContextCompat.getColor(requireContext(), R.color.orange_primary))
                    .show()
            }

            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                val itemView = viewHolder.itemView

                // Draw red background
                background.setBounds(
                    itemView.right + dX.toInt(),
                    itemView.top,
                    itemView.right,
                    itemView.bottom
                )
                background.draw(c)

                // Draw delete icon
                deleteIcon?.let { icon ->
                    val iconMargin = (itemView.height - icon.intrinsicHeight) / 2
                    val iconTop = itemView.top + (itemView.height - icon.intrinsicHeight) / 2
                    val iconBottom = iconTop + icon.intrinsicHeight
                    val iconLeft = itemView.right - iconMargin - icon.intrinsicWidth
                    val iconRight = itemView.right - iconMargin

                    icon.setBounds(iconLeft, iconTop, iconRight, iconBottom)
                    icon.draw(c)
                }

                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            }
        }

        ItemTouchHelper(itemTouchHelperCallback).attachToRecyclerView(binding.recyclerViewToday)
    }

    private fun observeHabits() {
        habitViewModel.allHabits.observe(viewLifecycleOwner) { habits ->
            val activeHabits = habits.filter { it.isActive }

            if (activeHabits.isEmpty()) {
                binding.recyclerViewToday.visibility = View.GONE
                binding.emptyStateToday.visibility = View.VISIBLE
            } else {
                binding.recyclerViewToday.visibility = View.VISIBLE
                binding.emptyStateToday.visibility = View.GONE

                // Process habits in coroutine
                processHabitsForToday(activeHabits)
            }
        }
    }

    /**
     * Process and display habits with their completion status
     */
    private fun processHabitsForToday(habits: List<Habit>) {
        viewLifecycleOwner.lifecycleScope.launch {
            val todayMidnight = repository.normalizeMillisToMidnight(System.currentTimeMillis())

            // Build completion map
            val completionMap = mutableMapOf<Int, Boolean>()
            habits.forEach { habit ->
                completionMap[habit.id] = habitViewModel.isCompletedOnDate(habit.id, todayMidnight)
            }

            // Sort: incomplete first, completed last
            val sortedHabits = habits.sortedBy { completionMap[it.id] == true }

            // Update adapter
            todayAdapter.submitList(sortedHabits)
            todayAdapter.setCompletionStatus(completionMap)
        }
    }

    /**
     * Mark habit as complete for today
     */
    private fun markHabitComplete(habit: Habit) {
        viewLifecycleOwner.lifecycleScope.launch {
            val todayMidnight = repository.normalizeMillisToMidnight(System.currentTimeMillis())
            val isAlreadyCompleted = habitViewModel.isCompletedOnDate(habit.id, todayMidnight)

            if (!isAlreadyCompleted) {
                habitViewModel.addCompletionForDate(habit.id, todayMidnight)
                Toast.makeText(requireContext(), "✓ ${habit.name} completed!", Toast.LENGTH_SHORT).show()

                // UPDATE WIDGET
                HabitWidget.updateWidgets(requireContext())

                // Refresh display
                habitViewModel.allHabits.value?.let { allHabits ->
                    processHabitsForToday(allHabits.filter { it.isActive })
                }
            } else {
                Toast.makeText(requireContext(), "Already completed today!", Toast.LENGTH_SHORT).show()
            }
        }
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