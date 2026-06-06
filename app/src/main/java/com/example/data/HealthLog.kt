package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "health_logs")
data class HealthLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String,       // "Water", "Sleep", "Medicine"
    val subtype: String = "", // e.g. Medicine Name or Custom Details
    val value: Double,      // ml of water, hours of sleep, etc.
    val timestamp: Long = System.currentTimeMillis()
)
