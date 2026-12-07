package com.example.myapplication.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.myapplication.data.database.entity.MistakeRecordEntity

@Dao
interface MistakeRecordDao {
    @Query("SELECT * FROM mistake_records WHERE assignmentId = :assignmentId")
    suspend fun getMistakesForAssignment(assignmentId: String): List<MistakeRecordEntity>

    @Query("SELECT * FROM mistake_records WHERE logId = :logId")
    suspend fun getMistakesForLog(logId: String): List<MistakeRecordEntity>

    @Query("SELECT * FROM mistake_records WHERE reviewId = :reviewId")
    suspend fun getMistakesForReview(reviewId: String): List<MistakeRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMistake(mistake: MistakeRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMistakes(mistakes: List<MistakeRecordEntity>)

    @Query("DELETE FROM mistake_records WHERE assignmentId = :assignmentId")
    suspend fun deleteMistakesForAssignment(assignmentId: String)

    @Query("DELETE FROM mistake_records WHERE logId = :logId")
    suspend fun deleteMistakesForLog(logId: String)
}
