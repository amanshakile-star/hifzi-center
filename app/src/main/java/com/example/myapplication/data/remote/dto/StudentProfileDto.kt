package com.example.myapplication.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StudentProfileDto(
    @SerialName("user_id") val userId: String,
    @SerialName("assigned_teacher_id") val assignedTeacherId: String? = null,
    @SerialName("target_sabaq") val targetSabaq: String = "1 Page",
    @SerialName("target_sabqi") val targetSabqi: String = "0.5 Juz",
    @SerialName("target_manzil") val targetManzil: String = "1 Juz",
    @SerialName("current_juz") val currentJuz: Int = 1,
    @SerialName("current_surah_number") val currentSurahNumber: Int = 1,
    @SerialName("current_ayah_number") val currentAyahNumber: Int = 1,
    @SerialName("assigned_group") val assignedGroup: String = "Group A",
    @SerialName("total_ayahs_memorized") val totalAyahsMemorized: Int = 0,
    @SerialName("total_surahs_completed") val totalSurahsCompleted: Int = 0,
    @SerialName("hifz_start_date") val hifzStartDate: String? = null,
    @SerialName("target_completion_date") val targetCompletionDate: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)
