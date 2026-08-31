package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {

    @Query("SELECT * FROM level_progress ORDER BY levelId ASC")
    fun getAllProgress(): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress WHERE levelId = :levelId LIMIT 1")
    suspend fun getProgressForLevel(levelId: Int): LevelProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProgress(progress: LevelProgressEntity)

    @Query("DELETE FROM level_progress")
    suspend fun resetAllProgress()

    @Query("SELECT COUNT(*) FROM level_progress WHERE completed = 1")
    fun getCompletedLevelsCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(stars), 0) FROM level_progress")
    fun getTotalStarsCount(): Flow<Int>
}
