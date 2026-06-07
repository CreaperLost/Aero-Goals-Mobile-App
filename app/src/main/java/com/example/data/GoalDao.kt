package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {
    @Query("SELECT * FROM daily_goals ORDER BY createdAt DESC")
    fun getGoalsFlow(): Flow<List<DailyGoal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: DailyGoal): Long

    @Update
    suspend fun updateGoal(goal: DailyGoal)

    @Delete
    suspend fun deleteGoal(goal: DailyGoal)

    @Query("SELECT * FROM goal_completions")
    fun getCompletionsFlow(): Flow<List<GoalCompletion>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletion(completion: GoalCompletion)

    @Query("DELETE FROM goal_completions WHERE goalId = :goalId AND date = :date")
    suspend fun deleteCompletion(goalId: Int, date: String)

    @Query("DELETE FROM goal_completions WHERE goalId = :goalId")
    suspend fun deleteCompletionsForGoal(goalId: Int)

    @Query("SELECT * FROM daily_reflections ORDER BY date DESC")
    fun getReflectionsFlow(): Flow<List<DailyReflection>>

    @Query("SELECT * FROM daily_reflections WHERE date = :date LIMIT 1")
    suspend fun getReflectionByDate(date: String): DailyReflection?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReflection(reflection: DailyReflection)

    @Query("DELETE FROM daily_reflections WHERE date = :date")
    suspend fun deleteReflection(date: String)
}
