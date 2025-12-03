package com.example.happierhabittracker.ui.add

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import android.text.Editable
import android.text.TextWatcher
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.example.happierhabittracker.R
import com.example.happierhabittracker.data.database.HabitDatabase
import com.example.happierhabittracker.data.model.Habit
import com.example.happierhabittracker.data.repository.HabitRepository
import com.example.happierhabittracker.databinding.FragmentAddHabitBinding
import com.example.happierhabittracker.viewmodel.HabitViewModel
import com.example.happierhabittracker.viewmodel.HabitViewModelFactory

/**
 * Add Habit Fragment - Screen for creating new habits
 * COS30017 - Demonstrates CREATE operation in CRUD
 * Student: plebaotrn
 * Date: 2025-11-22 (FIXED)
 */
class AddHabitFragment : Fragment() {

    private var _binding: FragmentAddHabitBinding? = null
    private val binding get() = _binding!!

    private lateinit var habitViewModel: HabitViewModel

    private var selectedColor: Int = Color.parseColor("#FF9800") // Orange default
    private val availableIcons = listOf("🍊", "🧘", "💧", "📚", "🏃", "💪", "🎯", "❤️", "🌟", "✨", "🔥", "⚡", "🌈", "☀️", "🌙")
    private var selectedIcon = "🍊"
    private var currentIconIndex = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddHabitBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize ViewModel - FIXED: Pass both DAOs to repository
        val database = HabitDatabase.getDatabase(requireContext())
        val repository = HabitRepository(database.habitDao(), database.completionHistoryDao())
        val factory = HabitViewModelFactory(repository)
        habitViewModel = ViewModelProvider(this, factory)[HabitViewModel::class.java]

        setupCategorySpinner()
        setupIconPicker()
        setupColorPicker()
        setupValidation()
        setupButtons()
    }

    /**
     * Setup real-time validation for the name field (disable Save until valid)
     */
    private fun setupValidation() {
        // Initially disable save until name is valid
        binding.buttonSave.isEnabled = false

        binding.editTextName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val name = s?.toString()?.trim() ?: ""
                // Reject names containing digits
                val containsDigit = name.any { it.isDigit() }

                when {
                    name.isEmpty() -> {
                        binding.editTextName.error = "Habit name is required"
                        binding.buttonSave.isEnabled = false
                    }
                    containsDigit -> {
                        binding.editTextName.error = "Name must not contain numbers"
                        binding.buttonSave.isEnabled = false
                    }
                    name.length <= 3 || name.length >= 18 -> {
                        binding.editTextName.error = "Name must be between 4 and 9 characters"
                        binding.buttonSave.isEnabled = false
                    }
                    else -> {
                        binding.editTextName.error = null
                        binding.buttonSave.isEnabled = true
                    }
                }
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    /**
     * Setup category spinner with predefined categories
     */
    private fun setupCategorySpinner() {
        val categories = arrayOf(
            "Health",
            "Fitness",
            "Mindfulness",
            "Learning",
            "Productivity",
            "Social",
            "Finance",
            "Creativity"
        )

        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            categories
        )

        binding.spinnerCategory.adapter = adapter
    }

    /**
     * Setup icon picker - cycle through available icons
     */
    private fun setupIconPicker() {
        binding.textSelectedIcon.text = selectedIcon

        binding.buttonSelectIcon.setOnClickListener {
            currentIconIndex = (currentIconIndex + 1) % availableIcons.size
            selectedIcon = availableIcons[currentIconIndex]
            binding.textSelectedIcon.text = selectedIcon

            // Add animation effect
            binding.textSelectedIcon.animate()
                .scaleX(1.3f)
                .scaleY(1.3f)
                .setDuration(150)
                .withEndAction {
                    binding.textSelectedIcon.animate()
                        .scaleX(1.0f)
                        .scaleY(1.0f)
                        .setDuration(150)
                        .start()
                }
                .start()
        }

        // Allow tapping the icon directly
        binding.textSelectedIcon.setOnClickListener {
            binding.buttonSelectIcon.performClick()
        }
    }

    /**
     * Setup color picker with Material Design colors
     */
    private fun setupColorPicker() {
        // Define colors with their views
        val colorOptions = mapOf(
            binding.colorGreen to Color.parseColor("#4CAF50"),
            binding.colorBlue to Color.parseColor("#2196F3"),
            binding.colorOrange to Color.parseColor("#FF9800"),
            binding.colorPink to Color.parseColor("#E91E63"),
            binding.colorPurple to Color.parseColor("#9C27B0"),
            binding.colorTeal to Color.parseColor("#009688"),
            binding.colorRed to Color.parseColor("#F44336"),
            binding.colorIndigo to Color.parseColor("#3F51B5")
        )

        // Set click listeners for each color
        colorOptions.forEach { (view, color) ->
            view.setOnClickListener {
                selectedColor = color
                highlightSelectedColor(view)

                // Update preview
                binding.previewCard.setCardBackgroundColor(selectedColor)
            }
        }

        // Set default highlight
        highlightSelectedColor(binding.colorOrange)
    }

    /**
     * Highlight the selected color circle
     */
    private fun highlightSelectedColor(selectedView: View) {
        // Reset all color views
        listOf(
            binding.colorGreen,
            binding.colorBlue,
            binding.colorOrange,
            binding.colorPink,
            binding.colorPurple,
            binding.colorTeal,
            binding.colorRed,
            binding.colorIndigo
        ).forEach { view ->
            view.scaleX = 1.0f
            view.scaleY = 1.0f
            view.alpha = 0.7f
        }

        // Highlight selected
        selectedView.scaleX = 1.2f
        selectedView.scaleY = 1.2f
        selectedView.alpha = 1.0f
    }

    /**
     * Setup save and cancel buttons
     */
    private fun setupButtons() {
        binding.buttonSave.setOnClickListener {
            saveHabit()
        }

        binding.buttonCancel.setOnClickListener {
            findNavController().navigateUp()
        }
    }

    /**
     * Validate input and save habit to database
     */
    private fun saveHabit() {
        val name = binding.editTextName.text.toString().trim()
        val description = binding.editTextDescription.text.toString().trim()
        val category = binding.spinnerCategory.selectedItem.toString()
        val targetDaysStr = binding.editTextTargetDays.text.toString()

        // Validation
        // Name: required, no digits, length >3 and <10
        if (name.isEmpty()) {
            binding.editTextName.error = "Habit name is required"
            binding.editTextName.requestFocus()
            return
        }

        if (name.any { it.isDigit() }) {
            binding.editTextName.error = "Name must not contain numbers"
            binding.editTextName.requestFocus()
            return
        }

        if (name.length <= 3 || name.length >= 23) {
            binding.editTextName.error = "Name must be between 4 and 22 characters"
            binding.editTextName.requestFocus()
            return
        }

        if (description.isEmpty()) {
            binding.editTextDescription.error = "Description is required"
            binding.editTextDescription.requestFocus()
            return
        }

        if (description.length < 10) {
            binding.editTextDescription.error = "Description must be at least 10 characters"
            binding.editTextDescription.requestFocus()
            return
        }

        val targetDays = targetDaysStr.toIntOrNull()
        if (targetDays == null || targetDays < 1 || targetDays > 7) {
            binding.editTextTargetDays.error = "Enter a number between 1 and 7"
            binding.editTextTargetDays.requestFocus()
            return
        }

        // Create new habit
        val newHabit = Habit(
            name = name,
            description = description,
            category = category,
            icon = selectedIcon,
            color = selectedColor,
            targetDays = targetDays,
            currentStreak = 0,
            longestStreak = 0,
            completedDays = 0,
            createdDate = System.currentTimeMillis(),
            isActive = true
        )

        // Save to database using ViewModel
        habitViewModel.insert(newHabit)

        // Show success message
        Toast.makeText(
            requireContext(),
            "✅ Habit '$name' created successfully!",
            Toast.LENGTH_SHORT
        ).show()

        // Navigate back to home
        findNavController().navigateUp()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}