package com.example.myapplication.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AssignmentDto(
    @SerialName("id") val id: String,
    @SerialName("student_id") val studentId: String,
    @SerialName("teacher_id") val teacherId: String,
    @SerialName("surah_number") val surahNumber: Int,
    @SerialName("surah_name") val surahName: String = "",
    @SerialName("start_ayah") val startAyah: Int,
    @SerialName("end_ayah") val endAyah: Int,
    @SerialName("log_type") val logType: String = "SABAQ",
    @SerialName("created_timestamp") val createdTimestamp: Long = System.currentTimeMillis(),
    @SerialName("due_date_timestamp") val dueDateTimestamp: Long? = null,
    @SerialName("status") val status: String = "PENDING",
    @SerialName("notes") val notes: String? = null,
    @SerialName("submission_timestamp") val submissionTimestamp: Long? = null,
    @SerialName("audio_recording_path") val audioRecordingPath: String? = null,
    @SerialName("audio_recording_url") val audioRecordingUrl: String? = null,
    @SerialName("student_notes") val studentNotes: String? = null,
    @SerialName("reviewed_timestamp") val reviewedTimestamp: Long? = null,
    @SerialName("teacher_review_notes") val teacherReviewNotes: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)
