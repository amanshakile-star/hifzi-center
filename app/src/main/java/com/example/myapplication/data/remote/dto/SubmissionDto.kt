package com.example.myapplication.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SubmissionDto(
    @SerialName("id") val id: String,
    @SerialName("assignment_id") val assignmentId: String,
    @SerialName("student_id") val studentId: String,
    @SerialName("teacher_id") val teacherId: String,
    @SerialName("surah_number") val surahNumber: Int? = null,
    @SerialName("surah_name") val surahName: String? = null,
    @SerialName("start_ayah") val startAyah: Int? = null,
    @SerialName("end_ayah") val endAyah: Int? = null,
    @SerialName("log_type") val logType: String? = "SABAQ",
    @SerialName("audio_recording_url") val audioRecordingUrl: String? = null,
    @SerialName("audio_path") val audioPath: String? = null,
    @SerialName("student_notes") val studentNotes: String? = null,
    @SerialName("status") val status: String = "SUBMITTED",
    @SerialName("attempt_number") val attemptNumber: Int = 1,
    @SerialName("submitted_at") val submittedAt: String? = null,
    @SerialName("submission_timestamp") val submissionTimestamp: Long? = null,
    @SerialName("reviewed_at") val reviewedAt: String? = null,
    @SerialName("reviewed_timestamp") val reviewedTimestamp: Long? = null,
    @SerialName("feedback") val feedback: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)
