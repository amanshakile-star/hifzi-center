package com.example.myapplication.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mistake_records")
data class MistakeRecordEntity(
    @PrimaryKey val id: String,
    val reviewId: String? = null,
    val assignmentId: String? = null,
    val submissionId: String? = null,
    val logId: String? = null,
    val surahNumber: Int = 1,
    val ayahNumber: Int = 1,
    val category: String = "OMISSION",
    val severity: String = "MINOR",
    val note: String = "",
    val lineIndex: Int? = null,
    val audioTimestampMs: Long? = null
)
