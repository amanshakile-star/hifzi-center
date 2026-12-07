package com.example.myapplication.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "hifz_logs")
data class HifzLogEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val studentName: String,
    val teacherId: String,
    val date: Long = System.currentTimeMillis(),
    val logType: String = "SABAQ",
    val surahNumber: Int,
    val surahName: String,
    val startAyah: Int,
    val endAyah: Int,
    val juzNumber: Int,
    val pageNumber: Int? = null,
    val status: String = "PENDING_REVIEW",
    val grade: String = "GOOD",
    val audioRecordingPath: String? = null,
    val notes: String = ""
)
