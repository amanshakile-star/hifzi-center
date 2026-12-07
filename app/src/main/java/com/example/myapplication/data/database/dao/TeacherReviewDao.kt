package com.example.myapplication.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.myapplication.data.database.entity.TeacherReviewEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TeacherReviewDao {
    @Query("SELECT * FROM teacher_reviews WHERE submissionId = :submissionId LIMIT 1")
    suspend fun getReviewBySubmissionId(submissionId: String): TeacherReviewEntity?

    @Query("SELECT * FROM teacher_reviews WHERE assignmentId = :assignmentId LIMIT 1")
    suspend fun getReviewByAssignmentId(assignmentId: String): TeacherReviewEntity?

    @Query("SELECT * FROM teacher_reviews WHERE logId = :logId LIMIT 1")
    suspend fun getReviewByLogId(logId: String): TeacherReviewEntity?

    @Query("SELECT * FROM teacher_reviews WHERE studentId = :studentId ORDER BY timestamp DESC")
    fun getReviewsForStudent(studentId: String): Flow<List<TeacherReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: TeacherReviewEntity)
}
