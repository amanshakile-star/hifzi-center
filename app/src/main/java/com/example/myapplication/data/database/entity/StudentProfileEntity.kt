package com.example.myapplication.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "student_profiles")
data class StudentProfileEntity(
    @PrimaryKey val userId: String,
    val assignedTeacherId: String? = null,
    val targetSabaq: String = "1 Page",
    val targetSabqi: String = "0.5 Juz",
    val targetManzil: String = "1 Juz",
    val currentJuz: Int = 1,
    val currentSurahNumber: Int = 1,
    val currentAyahNumber: Int = 1,
    val assignedGroup: String = "Group A",
    val totalAyahsMemorized: Int = 0,
    val totalSurahsCompleted: Int = 0,
    val hifzStartDate: Long = System.currentTimeMillis() - 86400000L * 180,
    val targetCompletionDate: Long = System.currentTimeMillis() + 86400000L * 365 * 2
)
