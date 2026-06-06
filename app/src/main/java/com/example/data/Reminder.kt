package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val category: String, // "Food", "Sleep", "Medicine", "Meeting", "Appointment", "Exercise", "Custom"
    val time: String,     // "HH:mm" (e.g. "08:00")
    val date: String,     // "YYYY-MM-DD" or "Daily" / "Weekly"
    val repeatDays: String = "", // Comma-separated or empty (e.g. "Mon,Tue,Wed")
    val priority: String = "Medium", // "Low", "Medium", "High"
    val isCompleted: Boolean = false,
    val notes: String = "",
    val foodItems: String = "", // Optional: e.g. "Oatmeal and Egg white"
    val createdAt: Long = System.currentTimeMillis()
)
