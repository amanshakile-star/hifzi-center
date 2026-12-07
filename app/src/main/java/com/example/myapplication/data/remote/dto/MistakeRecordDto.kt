package com.example.myapplication.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MistakeRecordDto(
    @SerialName("id") val id: String,
    @SerialName("review_id") val reviewId: String? = null,
    @SerialName("assignment_id") val assignmentId: String? = null,
    @SerialName("submission_id") val submissionId: String? = null,
    @SerialName("log_id") val logId: String? = null,
    @SerialName("student_id") val studentId: String? = null,
    @SerialName("surah_number") val surahNumber: Int = 1,
    @SerialName("ayah_number") val ayahNumber: Int = 1,
    @SerialName("mistake_type") val mistakeType: String? = null,
    @SerialName("category") val category: String? = null,
    @SerialName("severity") val severity: String = "MINOR",
    @SerialName("word_offset") val wordOffset: Int? = null,
    @SerialName("word_index") val wordIndex: Int? = null,
    @SerialName("line_index") val lineIndex: Int? = null,
    @SerialName("audio_timestamp_ms") val audioTimestampMs: Long? = null,
    @SerialName("comments") val comments: String? = null,
    @SerialName("note") val note: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)
