package com.example.myapplication.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TeacherReviewDto(
    @SerialName("id") val id: String,
    @SerialName("submission_id") val submissionId: String? = null,
    @SerialName("assignment_id") val assignmentId: String? = null,
    @SerialName("log_id") val logId: String? = null,
    @SerialName("student_id") val studentId: String,
    @SerialName("teacher_id") val teacherId: String,
    @SerialName("teacher_name") val teacherName: String? = null,
    @SerialName("rating") val rating: Int = 5,
    @SerialName("grade") val grade: String = "GOOD",
    @SerialName("voice_feedback_url") val voiceFeedbackUrl: String? = null,
    @SerialName("audio_feedback_path") val audioFeedbackPath: String? = null,
    @SerialName("written_feedback") val writtenFeedback: String? = null,
    @SerialName("comments") val comments: String? = null,
    @SerialName("reviewed_at") val reviewedAt: String? = null,
    @SerialName("timestamp") val timestamp: Long? = null,
    @SerialName("created_at") val createdAt: String? = null
)
