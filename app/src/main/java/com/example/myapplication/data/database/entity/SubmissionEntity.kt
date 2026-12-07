package com.example.myapplication.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "submissions")
data class SubmissionEntity(
    @PrimaryKey val id: String,
    val assignmentId: String,
    val studentId: String,
    val teacherId: String,
    val surahNumber: Int,
    val surahName: String = "",
    val startAyah: Int,
    val endAyah: Int,
    val logType: String = "SABAQ",
    val submissionTimestamp: Long = System.currentTimeMillis(),
    val audioPath: String? = null,
    val status: String = "SUBMITTED",
    val attemptNumber: Int = 1,
    val studentNotes: String = "",
    val reviewedTimestamp: Long? = null,
    val feedback: String = ""
)
