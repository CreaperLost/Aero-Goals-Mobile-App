package com.example.data

import androidx.room.Entity

@Entity(
    tableName = "goal_completions",
    primaryKeys = ["goalId", "date"]
)
data class GoalCompletion(
    val goalId: Int,
    val date: String, // Format: "YYYY-MM-DD"
    val isCompleted: Boolean = true,
    val completedAt: Long = System.currentTimeMillis()
)
