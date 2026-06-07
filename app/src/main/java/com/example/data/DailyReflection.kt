package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_reflections")
data class DailyReflection(
    @PrimaryKey val date: String, // Format: "YYYY-MM-DD"
    val journalText: String,
    val moodTag: String = "Neutral 😐", // Analyzed by Gemini: e.g. "Peaceful 🧘", "Energized ⚡", "Relaxed 🍃", "Anxious 🌧️", "Productive 🔥"
    val analyzedAt: Long = System.currentTimeMillis()
)
