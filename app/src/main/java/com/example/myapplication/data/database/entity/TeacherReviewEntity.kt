package com.example.myapplication.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "teacher_reviews")
data class TeacherReviewEntity(
    @PrimaryKey val id: String,
    val submissionId: String? = null,
    val assignmentId: String? = null,
    val logId: String? = null,
    val teacherId: String,
    val teacherName: String = "",
    val studentId: String = "",
    val rating: Int = 5,
    val grade: String = "GOOD",
    val comments: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val audioFeedbackPath: String? = null
)
