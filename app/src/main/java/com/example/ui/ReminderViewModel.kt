package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class ReminderViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val repository = ReminderRepository(database.reminderDao(), database.healthLogDao())

    // UI States represented by Flows
    val allReminders: StateFlow<List<Reminder>> = repository.allReminders
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Today's starts timestamp for logging water/sleep/etc.
    private val todayStart: Long
        get() = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    // Today's logs
    val todayLogs: StateFlow<List<HealthLog>> = repository.getLogsSince(todayStart)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Derived states
    val todayWaterIntakeMl: StateFlow<Double> = todayLogs
        .map { logs -> logs.filter { it.type == "Water" }.sumOf { it.value } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val todaySleepDurationHrs: StateFlow<Double> = todayLogs
        .map { logs -> logs.filter { it.type == "Sleep" }.sumOf { it.value } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val todayMedsCount: StateFlow<Int> = todayLogs
        .map { logs -> logs.filter { it.type == "Medicine" }.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // AI Companion States
    private val _aiSuggestions = MutableStateFlow<String>("")
    val aiSuggestions: StateFlow<String> = _aiSuggestions

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading: StateFlow<Boolean> = _isAiLoading

    private val _motivationalTip = MutableStateFlow("Tap 'Get Daily Spark' to receive customized motivational health guidance!")
    val motivationalTip: StateFlow<String> = _motivationalTip

    private val _isTipLoading = MutableStateFlow(false)
    val isTipLoading: StateFlow<Boolean> = _isTipLoading

    init {
        // Prepopulate empty database with rich wellness reminders
        viewModelScope.launch {
            allReminders.first { true } // Trigger collection
            val current = allReminders.value
            if (current.isEmpty()) {
                prepopulateDatabase()
            }
        }
    }

    private suspend fun prepopulateDatabase() {
        val defaultReminders = listOf(
            Reminder(
                title = "Healthy Breakfast Reminder",
                category = "Food",
                time = "08:15",
                date = "Daily",
                priority = "High",
                notes = "Focus on nutrients and hydration.",
                foodItems = "Oatmeal with chia seeds, banana slices, and scrambled eggs"
            ),
            Reminder(
                title = "Hydration & Vitamin Booster",
                category = "Medicine",
                time = "09:30",
                date = "Daily",
                priority = "Medium",
                notes = "Take with a warm glass of water.",
                foodItems = ""
            ),
            Reminder(
                title = "Weekly Team Planning",
                category = "Meeting",
                time = "11:00",
                date = "Daily",
                priority = "High",
                notes = "Prepare slides and action logs.",
                foodItems = ""
            ),
            Reminder(
                title = "Mid-Day Core Activation",
                category = "Exercise",
                time = "13:30",
                date = "Daily",
                priority = "Medium",
                notes = "10 minutes of light stretches or walking.",
                foodItems = ""
            ),
            Reminder(
                title = "Annual Eye Checkup",
                category = "Appointment",
                time = "15:00",
                date = "One-time",
                priority = "High",
                notes = "Dr. Carter's clinic - Room 402.",
                foodItems = ""
            ),
            Reminder(
                title = "Nutrient-Rich Dinner",
                category = "Food",
                time = "19:00",
                date = "Daily",
                priority = "High",
                notes = "Avoid heavy carbs late at night.",
                foodItems = "Baked salmon fillet with steamed sweet potatoes and spinach"
            ),
            Reminder(
                title = "Devices Off & Wind-down",
                category = "Sleep",
                time = "22:15",
                date = "Daily",
                priority = "Medium",
                notes = "Read a physical book, dim the lights.",
                foodItems = ""
            )
        )
        for (reminder in defaultReminders) {
            repository.insertReminder(reminder)
        }
    }

    // CRUD functions
    fun addReminder(
        title: String,
        category: String,
        time: String,
        date: String,
        priority: String,
        notes: String,
        foodItems: String = "",
        repeatDays: String = ""
    ) {
        viewModelScope.launch {
            repository.insertReminder(
                Reminder(
                    title = title,
                    category = category,
                    time = time,
                    date = date,
                    priority = priority,
                    notes = notes,
                    foodItems = foodItems,
                    repeatDays = repeatDays
                )
            )
        }
    }

    fun updateReminder(reminder: Reminder) {
        viewModelScope.launch {
            repository.updateReminder(reminder)
        }
    }

    fun toggleReminderCompletion(reminder: Reminder) {
        viewModelScope.launch {
            repository.updateReminder(reminder.copy(isCompleted = !reminder.isCompleted))
        }
    }

    fun deleteReminder(reminder: Reminder) {
        viewModelScope.launch {
            repository.deleteReminder(reminder)
        }
    }

    // Logging actions
    fun addWaterLog(ml: Double) {
        viewModelScope.launch {
            repository.insertLog(HealthLog(type = "Water", value = ml))
        }
    }

    fun addSleepLog(hours: Double) {
        viewModelScope.launch {
            repository.insertLog(HealthLog(type = "Sleep", value = hours))
        }
    }

    fun addMedicineLog(medName: String) {
        viewModelScope.launch {
            repository.insertLog(HealthLog(type = "Medicine", subtype = medName, value = 1.0))
        }
    }

    fun clearLog(log: HealthLog) {
        viewModelScope.launch {
            repository.deleteLog(log)
        }
    }

    // AI Companion Interactions
    fun fetchScheduleSuggestions() {
        viewModelScope.launch {
            _isAiLoading.value = true
            _aiSuggestions.value = "Analyzing schedule and routine patterns..."
            try {
                val suggestions = GeminiService.getScheduleSuggestions(allReminders.value)
                _aiSuggestions.value = suggestions
            } catch (e: Exception) {
                _aiSuggestions.value = "Failed to analyze layout: ${e.message}"
            } finally {
                _isAiLoading.value = false
            }
        }
    }

    fun fetchMotivationalTip() {
        viewModelScope.launch {
            _isTipLoading.value = true
            try {
                val completed = allReminders.value.count { it.isCompleted }
                val pending = allReminders.value.count { !it.isCompleted }
                val water = todayWaterIntakeMl.value
                val tip = GeminiService.getMotivationalTip(water, completed, pending)
                _motivationalTip.value = tip
            } catch (e: Exception) {
                _motivationalTip.value = "Stay hydrated and focus on hitting your goals!"
            } finally {
                _isTipLoading.value = false
            }
        }
    }
}
