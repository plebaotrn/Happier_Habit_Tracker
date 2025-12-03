package com.example.happierhabittracker.ui.home

import android.os.Bundle
import android.view.*
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.example.happierhabittracker.R
import com.example.happierhabittracker.data.database.HabitDatabase
import com.example.happierhabittracker.data.model.Habit
import com.example.happierhabittracker.data.repository.HabitRepository
import com.example.happierhabittracker.databinding.FragmentHomeBinding
import com.example.happierhabittracker.viewmodel.HabitViewModel
import com.example.happierhabittracker.viewmodel.HabitViewModelFactory
import com.google.android.material.tabs.TabLayoutMediator
import java.util.Calendar
import java.util.Date

/**
 * Home Fragment - Main screen with tabs for Today, Weekly, and Overall views
 * COS30017 - Mobile Application Development
 * Student: plebaotrn
 * Updated: 2025-11-21
 */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var habitViewModel: HabitViewModel
    private lateinit var viewPagerAdapter: HomeViewPagerAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize ViewModel - pass both DAOs to repository
        val database = HabitDatabase.getDatabase(requireContext())
        val repository = HabitRepository(database.habitDao(), database.completionHistoryDao())
        val factory = HabitViewModelFactory(repository)
        habitViewModel = ViewModelProvider(this, factory)[HabitViewModel::class.java]

        // Setup menu
        setupMenu()

        // Setup ViewPager with Tabs
        setupViewPager()

        // Observe habits for header stats
        observeHabits()

        // Setup FAB
        binding.fabAddHabit.setOnClickListener {
            navigateToAddHabit()
        }
    }

    /**
     * Setup ViewPager2 with TabLayout
     */
    private fun setupViewPager() {
        viewPagerAdapter = HomeViewPagerAdapter(this)
        binding.viewPager.adapter = viewPagerAdapter

        // Connect TabLayout with ViewPager2
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Today"
                1 -> "Weekly"
                2 -> "Overall"
                else -> "Tab ${position + 1}"
            }
        }.attach()
    }

    /**
     * Setup menu using MenuProvider
     */
    private fun setupMenu() {
        val menuHost: MenuHost = requireActivity()

        menuHost.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.menu_home, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_statistics -> {
                        // Switch to Overall tab instead of navigating
                        binding.viewPager.currentItem = 2
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    /**
     * Observe habits for header statistics
     */
    private fun observeHabits() {
        habitViewModel.allHabits.observe(viewLifecycleOwner) { habits ->
            updateHeaderStats(habits)
        }

        habitViewModel.habitCount.observe(viewLifecycleOwner) { count ->
            binding.textTotalHabits.text = "$count"
        }
    }

    /**
     * Update header statistics
     */
    private fun updateHeaderStats(habits: List<Habit>) {
        val completedToday = habits.count { habit ->
            habit.lastCompletedDate?.let { lastDate ->
                val today = Calendar.getInstance()
                val lastCompleted = Calendar.getInstance().apply { time = Date(lastDate) }
                today.get(Calendar.YEAR) == lastCompleted.get(Calendar.YEAR) &&
                        today.get(Calendar.DAY_OF_YEAR) == lastCompleted.get(Calendar.DAY_OF_YEAR)
            } ?: false
        }

        val bestStreak = habits.maxOfOrNull { it.longestStreak } ?: 0

        binding.textActiveToday.text = "$completedToday"
        binding.textBestStreak.text = "$bestStreak"
    }

    /**
     * Navigate to Add Habit screen
     */
    private fun navigateToAddHabit() {
        findNavController().navigate(R.id.action_homeFragment_to_addHabitFragment)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}