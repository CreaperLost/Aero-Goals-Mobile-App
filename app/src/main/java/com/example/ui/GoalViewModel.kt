package com.example.ui

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DailyGoal
import com.example.data.DailyReflection
import com.example.data.GoalCompletion
import com.example.data.GoalDatabase
import com.example.receiver.DailyGoalReminderReceiver
import com.example.repository.GoalRepository
import com.example.service.GeminiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class UserStats(
    val currentStreak: Int,
    val bestStreak: Int,
    val completionRate: Float, // Today's percentage (0.0 to 1.0)
    val completedToday: Int,
    val totalToday: Int,
    val totalCompletedAllTime: Int
)

data class DayOverview(
    val dateLabel: String, // e.g. "Mon"
    val dateString: String, // "yyyy-MM-dd"
    val completionPercentage: Float // 0f to 1f
)

class GoalViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GoalRepository(GoalDatabase.getDatabase(application).goalDao())
    val goals: StateFlow<List<DailyGoal>> = repository.allGoals.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    val completions: StateFlow<List<GoalCompletion>> = repository.allCompletions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val reflections: StateFlow<List<DailyReflection>> = repository.allReflections.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // UI States for modern AI features
    private val _isAnalyzingMood = MutableStateFlow(false)
    val isAnalyzingMood: StateFlow<Boolean> = _isAnalyzingMood.asStateFlow()

    private val _habitSuggestions = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val habitSuggestions: StateFlow<List<Pair<String, String>>> = _habitSuggestions.asStateFlow()

    private val _isGeneratingSuggestions = MutableStateFlow(false)
    val isGeneratingSuggestions: StateFlow<Boolean> = _isGeneratingSuggestions.asStateFlow()

    // 14-day activity heatmap
    val heatmapOverview: StateFlow<List<DayOverview>> = combine(goals, completions) { goalList, completionList ->
        val overviewList = mutableListOf<DayOverview>()
        val dayOfWeekFormat = SimpleDateFormat("E", Locale.getDefault())
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        for (i in -13..0) {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, i)
            val dateStr = dateFormat.format(calendar.time)
            // Single-letter day label for heatmap grid
            val dayLabel = dayOfWeekFormat.format(calendar.time).firstOrNull()?.toString() ?: "D"

            val dayCompletions = completionList.filter { it.date == dateStr && it.isCompleted }.size
            val pct = if (goalList.isNotEmpty()) dayCompletions.toFloat() / goalList.size else 0f

            overviewList.add(DayOverview(dayLabel, dateStr, pct))
        }
        overviewList
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Combined Flow containing calculated streaks and statistics!
    val stats: StateFlow<UserStats> = combine(goals, completions) { goalList, completionList ->
        val todayStr = getDateString(0)
        
        // Find goals completed today
        val completedTodayList = completionList.filter { it.date == todayStr && it.isCompleted }
        val completedTodayCount = completedTodayList.size
        val totalTodayCount = goalList.size
        val rate = if (totalTodayCount > 0) completedTodayCount.toFloat() / totalTodayCount else 0f

        val totalCompletedAllTime = completionList.filter { it.isCompleted }.size

        // Simple Streak Calculation
        // A day is fully completed if the completion percentage is 1.0 (or at least 1 goal completed, but let's say 100% of tasks)
        // Group completions by date
        val datesWithFullCompletion = completionList
            .filter { it.isCompleted }
            .groupBy { it.date }
            .filter { (_, completionsForDate) ->
                // Check if they completed all of current goal definitions for that day
                // To keep it simple and ultra robust: fully completed if completions count == goalList.size (and goalList is not empty)
                val completedCount = completionsForDate.map { it.goalId }.distinct().size
                goalList.isNotEmpty() && completedCount >= goalList.size
            }
            .keys
            .toSet()

        val currentStr = calculateCurrentStreak(datesWithFullCompletion)
        val bestStr = calculateBestStreak(datesWithFullCompletion)

        UserStats(
            currentStreak = currentStr,
            bestStreak = bestStr,
            completionRate = rate,
            completedToday = completedTodayCount,
            totalToday = totalTodayCount,
            totalCompletedAllTime = totalCompletedAllTime
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserStats(0, 0, 0f, 0, 0, 0)
    )

    // Flow for last 7 days progress to populate daily metrics card!
    val weeklyOverview: StateFlow<List<DayOverview>> = combine(goals, completions) { goalList, completionList ->
        val overviewList = mutableListOf<DayOverview>()
        val dayOfWeekFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        // Compile past 7 days (including today)
        for (i in -6..0) {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, i)
            val dateStr = dateFormat.format(calendar.time)
            val dayLabel = dayOfWeekFormat.format(calendar.time)

            val dayCompletions = completionList.filter { it.date == dateStr && it.isCompleted }.size
            val pct = if (goalList.isNotEmpty()) dayCompletions.toFloat() / goalList.size else 0f

            overviewList.add(DayOverview(dayLabel, dateStr, pct))
        }
        overviewList
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // AI Motivation State
    private val _aiMotivation = MutableStateFlow("Loading your daily boost...")
    val aiMotivation: StateFlow<String> = _aiMotivation.asStateFlow()

    private val _isGeneratingMotivation = MutableStateFlow(false)
    val isGeneratingMotivation: StateFlow<Boolean> = _isGeneratingMotivation.asStateFlow()

    init {
        // Generate initial offline motivation or load AI motivation when database has stats
        viewModelScope.launch {
            generateMotivationQuote()
        }
    }

    // Helper to get formatted string for any date offset (0 = today, -1 = yesterday, etc.)
    fun getDateString(dayOffset: Int = 0): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, dayOffset)
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return format.format(calendar.time)
    }

    // Toggle a goal checkbox
    fun toggleGoal(goalId: Int, date: String, isCompleted: Boolean) {
        viewModelScope.launch {
            repository.toggleGoalCompletion(goalId, date, isCompleted)
            // Recalculate motivation lightly based on update
            generateMotivationQuote()
        }
    }

    // Standard CRUD
    fun addGoal(title: String, description: String, category: String, reminderTime: String?, reminderEnabled: Boolean) {
        viewModelScope.launch {
            val newGoal = DailyGoal(
                title = title,
                description = description,
                category = category,
                reminderTime = reminderTime,
                reminderEnabled = reminderEnabled
            )
            val generatedId = repository.insertGoal(newGoal)
            if (reminderEnabled && reminderTime != null) {
                scheduleReminder(getApplication(), newGoal.copy(id = generatedId.toInt()))
            }
        }
    }

    fun updateGoal(goal: DailyGoal) {
        viewModelScope.launch {
            repository.updateGoal(goal)
            cancelReminder(getApplication(), goal)
            if (goal.reminderEnabled && goal.reminderTime != null) {
                scheduleReminder(getApplication(), goal)
            }
        }
    }

    fun deleteGoal(goal: DailyGoal) {
        viewModelScope.launch {
            cancelReminder(getApplication(), goal)
            repository.deleteGoal(goal)
        }
    }

    // Save or update evening reflection with optional AI mood analysis
    fun saveReflection(date: String, journalText: String, analyzeMood: Boolean) {
        viewModelScope.launch {
            _isAnalyzingMood.value = true
            val mood = if (analyzeMood && journalText.isNotBlank()) {
                GeminiService.analyzeReflectionMood(journalText)
            } else {
                "Reflective 📝"
            }
            val reflection = com.example.data.DailyReflection(
                date = date,
                journalText = journalText,
                moodTag = mood
            )
            repository.saveReflection(reflection)
            _isAnalyzingMood.value = false
        }
    }

    // Fetch SMART recommendations based on Category
    fun fetchHabitSuggestions(category: String) {
        viewModelScope.launch {
            _isGeneratingSuggestions.value = true
            _habitSuggestions.value = emptyList()
            val result = GeminiService.generateHabitSuggestions(category)
            _habitSuggestions.value = result
            _isGeneratingSuggestions.value = false
        }
    }

    fun clearHabitSuggestions() {
        _habitSuggestions.value = emptyList()
    }

    // Generate dynamic quote via Gemini
    fun generateMotivationQuote() {
        viewModelScope.launch {
            _isGeneratingMotivation.value = true
            val currentStats = stats.value
            val quote = GeminiService.generateMotivation(
                tasksTotal = currentStats.totalToday,
                tasksCompleted = currentStats.completedToday,
                currentStreak = currentStats.currentStreak
            )
            _aiMotivation.value = quote
            _isGeneratingMotivation.value = false
        }
    }

    private fun calculateCurrentStreak(completedDates: Set<String>): Int {
        if (completedDates.isEmpty()) return 0
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        
        var streak = 0
        val calendar = Calendar.getInstance()
        val todayStr = dateFormat.format(calendar.time)
        
        // If today is completed, streak starts from today. Otherwise, it starts from yesterday
        val startFromToday = completedDates.contains(todayStr)
        if (!startFromToday) {
            calendar.add(Calendar.DAY_OF_YEAR, -1) // check yesterday
        }

        while (true) {
            val dateStr = dateFormat.format(calendar.time)
            if (completedDates.contains(dateStr)) {
                streak++
                calendar.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    private fun calculateBestStreak(completedDates: Set<String>): Int {
        if (completedDates.isEmpty()) return 0
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        
        // Convert to sorted Date objects
        val sortedDates = completedDates.mapNotNull { 
            try { dateFormat.parse(it) } catch (e: Exception) { null } 
        }.sorted()

        if (sortedDates.isEmpty()) return 0

        var bestStreak = 0
        var currentStreak = 1
        
        for (i in 1 until sortedDates.size) {
            val diff = sortedDates[i].time - sortedDates[i-1].time
            val daysDiff = diff / (1000 * 60 * 60 * 24)
            if (daysDiff == 1L) {
                currentStreak++
            } else if (daysDiff > 1L) {
                if (currentStreak > bestStreak) {
                    bestStreak = currentStreak
                }
                currentStreak = 1
            }
        }
        return maxOf(bestStreak, currentStreak)
    }

    // Trigger immediate Notification for validation of reminder
    fun triggerImmediateReminder(context: Context, goalTitle: String) {
        val intent = Intent(context, DailyGoalReminderReceiver::class.java).apply {
            putExtra("GOAL_TITLE", goalTitle)
            putExtra("GOAL_ID", System.currentTimeMillis().toInt() % 100000)
        }
        context.sendBroadcast(intent)
    }

    // Schedule actual Alarms via AlarmManager
    private fun scheduleReminder(context: Context, goal: DailyGoal) {
        if (goal.reminderTime == null || !goal.reminderEnabled) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DailyGoalReminderReceiver::class.java).apply {
            putExtra("GOAL_TITLE", goal.title)
            putExtra("GOAL_ID", goal.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            goal.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val parts = goal.reminderTime.split(":")
        if (parts.size != 2) return
        val hour = parts[0].toIntOrNull() ?: return
        val minute = parts[1].toIntOrNull() ?: return

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (timeInMillis < System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
            }
            Log.d("GoalViewModel", "Scheduled reminder alarm for ${goal.title} at ${goal.reminderTime}")
        } catch (e: SecurityException) {
            try {
                alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
            } catch (ex: Exception) {
                Log.e("GoalViewModel", "Failed to schedule alarm", ex)
            }
        }
    }

    private fun cancelReminder(context: Context, goal: DailyGoal) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, DailyGoalReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            goal.id,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
            Log.d("GoalViewModel", "Cancelled reminder alarm for ${goal.title}")
        }
    }
}
