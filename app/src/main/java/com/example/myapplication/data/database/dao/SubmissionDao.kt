package com.example.myapplication.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.myapplication.data.database.entity.SubmissionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SubmissionDao {
    @Query("SELECT * FROM submissions ORDER BY submissionTimestamp DESC")
    fun getAllSubmissions(): Flow<List<SubmissionEntity>>

    @Query("SELECT * FROM submissions WHERE id = :id LIMIT 1")
    suspend fun getSubmissionById(id: String): SubmissionEntity?

    @Query("SELECT * FROM submissions WHERE assignmentId = :assignmentId ORDER BY attemptNumber ASC")
    suspend fun getSubmissionsForAssignment(assignmentId: String): List<SubmissionEntity>

    @Query("SELECT * FROM submissions WHERE studentId = :studentId ORDER BY submissionTimestamp DESC")
    fun getSubmissionsForStudent(studentId: String): Flow<List<SubmissionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubmission(submission: SubmissionEntity)

    @Update
    suspend fun updateSubmission(submission: SubmissionEntity)
}
