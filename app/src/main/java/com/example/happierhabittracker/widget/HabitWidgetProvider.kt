package com.example.happierhabittracker.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.work.*
import com.example.happierhabittracker.MainActivity
import com.example.happierhabittracker.R
import com.example.happierhabittracker.data.database.HabitDatabase
import com.example.happierhabittracker.data.repository.HabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Habit Tracker Widget - Shows quick stats on home screen
 * UPDATED: Proper coroutine management and auto-refresh
 * Student: plebaotrn
 * Date: 2025-11-23
 */
class HabitWidget : AppWidgetProvider() {

    private val widgetScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleWidgetUpdate(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WorkManager.getInstance(context).cancelUniqueWork(WIDGET_WORK_NAME)
        widgetScope.cancel()
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH_WIDGET, ACTION_UPDATE_WIDGET -> {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val appWidgetIds = appWidgetManager.getAppWidgetIds(
                    ComponentName(context, HabitWidget::class.java)
                )
                onUpdate(context, appWidgetManager, appWidgetIds)
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.happierhabittracker.REFRESH_WIDGET"
        const val ACTION_UPDATE_WIDGET = "com.example.happierhabittracker.UPDATE_WIDGET"
        private const val WIDGET_WORK_NAME = "habit_widget_update_work"

        private fun scheduleWidgetUpdate(context: Context) {
            val updateRequest = PeriodicWorkRequestBuilder<WidgetUpdateWorker>(
                15, TimeUnit.MINUTES
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiresBatteryNotLow(true)
                        .build()
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WIDGET_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                updateRequest
            )
        }

        fun updateWidgets(context: Context) {
            val intent = Intent(context, HabitWidget::class.java).apply {
                action = ACTION_UPDATE_WIDGET
            }
            context.sendBroadcast(intent)
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.habit_widget)

            // Click on widget to open app
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            // Refresh button
            val refreshIntent = Intent(context, HabitWidget::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context, 0, refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh, refreshPendingIntent)

            // Load data and update widget
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val database = HabitDatabase.getDatabase(context)
                    val habitDao = database.habitDao()
                    val completionHistoryDao = database.completionHistoryDao()
                    val repository = HabitRepository(habitDao, completionHistoryDao)

                    val habits = habitDao.getAllHabitsSync()
                    val activeHabits = habits.filter { it.isActive }

                    val totalHabits = activeHabits.size
                    val bestStreak = activeHabits.maxOfOrNull { it.longestStreak } ?: 0

                    // Calculate completed today using CompletionHistory
                    val todayMidnight = repository.normalizeMillisToMidnight(System.currentTimeMillis())
                    var completedToday = 0

                    activeHabits.forEach { habit ->
                        val isCompleted = completionHistoryDao.findByHabitAndDate(habit.id, todayMidnight) != null
                        if (isCompleted) completedToday++
                    }

                    // Motivational message
                    val motivationMessage = when {
                        completedToday >= totalHabits && totalHabits > 0 -> "🏆 Perfect day!"
                        completedToday > 0 -> "💪 Keep going!"
                        totalHabits == 0 -> "🌟 Create a habit!"
                        else -> "🌟 Start today!"
                    }

                    withContext(Dispatchers.Main) {
                        views.setTextViewText(R.id.widget_total_habits, totalHabits.toString())
                        views.setTextViewText(R.id.widget_completed_today, completedToday.toString())
                        views.setTextViewText(R.id.widget_streak, bestStreak.toString())
                        views.setTextViewText(R.id.widget_motivation, motivationMessage)

                        appWidgetManager.updateAppWidget(appWidgetId, views)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}