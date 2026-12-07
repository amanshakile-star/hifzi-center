package com.example.myapplication.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VerifiedProgressDto(
    @SerialName("id") val id: String,
    @SerialName("student_id") val studentId: String,
    @SerialName("verified_by_teacher_id") val verifiedByTeacherId: String,
    @SerialName("surah_number") val surahNumber: Int,
    @SerialName("start_ayah") val startAyah: Int,
    @SerialName("end_ayah") val endAyah: Int,
    @SerialName("status") val status: String = "VERIFIED",
    @SerialName("notes") val notes: String? = null,
    @SerialName("verified_at") val verifiedAt: String? = null,
    @SerialName("verified_timestamp") val verifiedTimestamp: Long? = null,
    @SerialName("created_at") val createdAt: String? = null
)
