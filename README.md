# Happier Habit Tracker

A comprehensive mobile application for tracking daily habits, building positive routines, and visualizing progress with an intuitive interface.

## Student Information
- **Name:** Pham Le Bao Tran
- **Student ID:** 104997371
- **Course:** COS30017 - Mobile Application Development
- **Date:** November 23, 2025

## Features

### Core Functionality
- ✅ **Create Habits** - Add new habits with custom icons, colors, and target days
- 📊 **Track Progress** - Monitor completion rates with visual progress bars and streaks
- 🔄 **Reset Cycle** - Automatically restart habits when reaching 100% completion
- 📈 **Statistics** - View comprehensive habit analytics and insights
- ✏️ **Edit Habits** - Update habit details anytime
- 🗑️ **Delete Habits** - Swipe-to-delete with undo functionality
- 📅 **Daily Tracking** - Mark habits complete with per-day completion history
- 📆 **Weekly View** - Visual 7-day calendar with clickable day indicators
- 📱 **Home Widget** - Quick stats widget for your home screen

### User Interface
- 🎨 **Color-Coded Habits** - Each habit has a customizable color theme
- ⭕ **Circular Icon Backgrounds** - Beautiful circular backgrounds synced with habit colors
- 📋 **Three-Tab Layout** - Today, Weekly, and Overall views
- 🔥 **Streak Tracking** - Current streak and longest streak display
- 💪 **Motivational Messages** - Dynamic messages based on progress

### Recent Updates (Nov 23, 2025)
- **CompletionHistory System** - Accurate per-day completion tracking in separate database table
- **Today Tab** - Click habits to view details, swipe left to delete with visual feedback
- **Weekly Tab** - Interactive 7-day calendar, tap days to toggle completion status
- **Widget Integration** - Home screen widget showing total habits, completed today, and best streak
- **Color Sync** - Habit colors now sync across all UI elements (icons, buttons, progress bars)
- **Enhanced Swipe-to-Delete** - Red background with delete icon animation
- **Navigation Flow** - Click any habit card to navigate to detailed view
- **Progress Visualization** - Color-coded progress bars (green ≥80%, orange ≥50%, red <50%)

## Technical Stack
- **Language:** Kotlin
- **Architecture:** MVVM (Model-View-ViewModel)
- **Database:** Room (SQLite) with two entities (Habit, CompletionHistory)
- **Async Operations:** Kotlin Coroutines with lifecycleScope
- **UI Components:**
   - Material Design 3
   - RecyclerView with DiffUtil
   - ViewPager2 + TabLayout
   - Navigation Component with Safe Args
   - View Binding
   - ItemTouchHelper for swipe gestures
   - AppWidget for home screen integration

## Database Schema

### Habit Entity
```kotlin
- id: Int (Primary Key)
- name: String
- description: String
- category: String
- icon: String (emoji)
- color: Int (ARGB color code)
- targetDays: Int (1-7)
- currentStreak: Int
- longestStreak: Int
- completedDays: Int
- createdDate: Long (timestamp)
- lastCompletedDate: Long? (nullable timestamp)
- isActive: Boolean