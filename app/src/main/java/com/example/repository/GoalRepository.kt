package com.example.repository

import com.example.data.DailyGoal
import com.example.data.GoalCompletion
import com.example.data.GoalDao
import kotlinx.coroutines.flow.Flow

import com.example.data.DailyReflection

class GoalRepository(private val goalDao: GoalDao) {
    val allGoals: Flow<List<DailyGoal>> = goalDao.getGoalsFlow()
    val allCompletions: Flow<List<GoalCompletion>> = goalDao.getCompletionsFlow()
    val allReflections: Flow<List<DailyReflection>> = goalDao.getReflectionsFlow()

    suspend fun getReflectionByDate(date: String): DailyReflection? {
        return goalDao.getReflectionByDate(date)
    }

    suspend fun saveReflection(reflection: DailyReflection) {
        goalDao.insertReflection(reflection)
    }

    suspend fun deleteReflection(date: String) {
        goalDao.deleteReflection(date)
    }

    suspend fun insertGoal(goal: DailyGoal): Long {
        return goalDao.insertGoal(goal)
    }

    suspend fun updateGoal(goal: DailyGoal) {
        goalDao.updateGoal(goal)
    }

    suspend fun deleteGoal(goal: DailyGoal) {
        goalDao.deleteCompletionsForGoal(goal.id)
        goalDao.deleteGoal(goal)
    }

    suspend fun toggleGoalCompletion(goalId: Int, date: String, isCompleted: Boolean) {
        if (isCompleted) {
            goalDao.insertCompletion(GoalCompletion(goalId = goalId, date = date))
        } else {
            goalDao.deleteCompletion(goalId, date)
        }
    }
}
