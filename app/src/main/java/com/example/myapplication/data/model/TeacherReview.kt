package com.example.myapplication.data.model

import java.util.UUID

data class TeacherReview(
    val id: String = UUID.randomUUID().toString(),
    val logId: String,
    val teacherId: String,
    val teacherName: String,
    val rating: Int = 5, // 1 to 5 scale
    val feedback: String = "",
    val audioFeedbackPath: String? = null,
    val reviewedAt: Long = System.currentTimeMillis()
)
