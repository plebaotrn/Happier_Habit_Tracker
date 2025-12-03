package com.example.happierhabittracker.ui.edit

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
import androidx.navigation.fragment.navArgs
import com.example.happierhabittracker.data.database.HabitDatabase
import com.example.happierhabittracker.data.model.Habit
import com.example.happierhabittracker.data.repository.HabitRepository
import com.example.happierhabittracker.databinding.FragmentEditHabitBinding
import com.example.happierhabittracker.viewmodel.HabitViewModel
import com.example.happierhabittracker.viewmodel.HabitViewModelFactory

/**
 * Edit Habit Fragment - Screen for updating existing habits
 * COS30017 - Demonstrates UPDATE operation in CRUD
 * Student: plebaotrn
 * Date: 2025-11-22 (FIXED)
 */
class EditHabitFragment : Fragment() {

    private var _binding: FragmentEditHabitBinding? = null
    private val binding get() = _binding!!

    private lateinit var habitViewModel: HabitViewModel
    private val args: EditHabitFragmentArgs by navArgs()

    private var currentHabit: Habit? = null
    private var selectedColor: Int = Color.parseColor("#FF9800")
    private val availableIcons = listOf("🍊", "🧘", "💧", "📚", "🏃", "💪", "🎯", "❤️", "🌟", "✨", "🔥", "⚡", "🌈", "☀️", "🌙")
    private var selectedIcon = "🍊"
    private var currentIconIndex = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEditHabitBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // FIXED: Pass both DAOs to repository
        val database = HabitDatabase.getDatabase(requireContext())
        val repository = HabitRepository(database.habitDao(), database.completionHistoryDao())
        val factory = HabitViewModelFactory(repository)
        habitViewModel = ViewModelProvider(this, factory)[HabitViewModel::class.java]

        setupCategorySpinner()
        loadHabitData()
        setupIconPicker()
        setupColorPicker()
        setupValidation()
        setupButtons()
    }

    /**
     * Real-time validation for the name field in Edit screen
     */
    private fun setupValidation() {
        binding.buttonUpdate.isEnabled = false

        binding.editTextName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val name = s?.toString()?.trim() ?: ""
                val containsDigit = name.any { it.isDigit() }

                when {
                    name.isEmpty() -> {
                        binding.editTextName.error = "Habit name is required"
                        binding.buttonUpdate.isEnabled = false
                    }
                    containsDigit -> {
                        binding.editTextName.error = "Name must not contain numbers"
                        binding.buttonUpdate.isEnabled = false
                    }
                    name.length <= 3 || name.length >= 18 -> {
                        binding.editTextName.error = "Name must be between 4 and 9 characters"
                        binding.buttonUpdate.isEnabled = false
                    }
                    else -> {
                        binding.editTextName.error = null
                        binding.buttonUpdate.isEnabled = true
                    }
                }
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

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

    private fun loadHabitData() {
        habitViewModel.getHabitById(args.habitId).observe(viewLifecycleOwner) { habit ->
            habit?.let {
                currentHabit = it
                populateFields(it)
            } ?: run {
                Toast.makeText(requireContext(), "Habit not found", Toast.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }
        }
    }

    private fun populateFields(habit: Habit) {
        binding.apply {
            editTextName.setText(habit.name)
            editTextDescription.setText(habit.description)
            editTextTargetDays.setText(habit.targetDays.toString())

            val categories = arrayOf("Health", "Fitness", "Mindfulness", "Learning", "Productivity", "Social", "Finance", "Creativity")
            val categoryPosition = categories.indexOf(habit.category)
            if (categoryPosition >= 0) {
                spinnerCategory.setSelection(categoryPosition)
            }

            selectedIcon = habit.icon
            selectedColor = habit.color
            currentIconIndex = availableIcons.indexOf(selectedIcon).takeIf { it >= 0 } ?: 0
            textSelectedIcon.text = selectedIcon

            previewCard.setCardBackgroundColor(selectedColor)

            highlightColorBasedOnValue(selectedColor)
        }
    }

    private fun highlightColorBasedOnValue(color: Int) {
        val colorMap = mapOf(
            Color.parseColor("#4CAF50") to binding.colorGreen,
            Color.parseColor("#2196F3") to binding.colorBlue,
            Color.parseColor("#FF9800") to binding.colorOrange,
            Color.parseColor("#E91E63") to binding.colorPink,
            Color.parseColor("#9C27B0") to binding.colorPurple,
            Color.parseColor("#009688") to binding.colorTeal,
            Color.parseColor("#F44336") to binding.colorRed,
            Color.parseColor("#3F51B5") to binding.colorIndigo
        )

        colorMap[color]?.let { view ->
            highlightSelectedColor(view)
        }
    }

    private fun setupIconPicker() {
        binding.textSelectedIcon.text = selectedIcon

        binding.buttonSelectIcon.setOnClickListener {
            currentIconIndex = (currentIconIndex + 1) % availableIcons.size
            selectedIcon = availableIcons[currentIconIndex]
            binding.textSelectedIcon.text = selectedIcon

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

        binding.textSelectedIcon.setOnClickListener {
            binding.buttonSelectIcon.performClick()
        }
    }

    private fun setupColorPicker() {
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

        colorOptions.forEach { (view, color) ->
            view.setOnClickListener {
                selectedColor = color
                highlightSelectedColor(view)
                binding.previewCard.setCardBackgroundColor(selectedColor)
            }
        }
    }

    private fun highlightSelectedColor(selectedView: View) {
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

        selectedView.scaleX = 1.2f
        selectedView.scaleY = 1.2f
        selectedView.alpha = 1.0f
    }

    private fun setupButtons() {
        binding.buttonUpdate.setOnClickListener {
            updateHabit()
        }

        binding.buttonCancel.setOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun updateHabit() {
        val name = binding.editTextName.text.toString().trim()
        val description = binding.editTextDescription.text.toString().trim()
        val category = binding.spinnerCategory.selectedItem.toString()
        val targetDaysStr = binding.editTextTargetDays.text.toString()

        // Name: required, no digits, length 4..9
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

        currentHabit?.let { habit ->
            val updatedHabit = habit.copy(
                name = name,
                description = description,
                category = category,
                icon = selectedIcon,
                color = selectedColor,
                targetDays = targetDays
            )

            habitViewModel.update(updatedHabit)

            Toast.makeText(
                requireContext(),
                "✅ Habit '$name' updated successfully!",
                Toast.LENGTH_SHORT
            ).show()

            findNavController().navigateUp()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}