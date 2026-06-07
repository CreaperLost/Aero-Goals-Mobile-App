package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_goals")
data class DailyGoal(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String = "",
    val category: String = "General", // e.g., "Health", "Fitness", "Mind", "Work", "General"
    val reminderTime: String? = null, // e.g. "08:30"
    val reminderEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
