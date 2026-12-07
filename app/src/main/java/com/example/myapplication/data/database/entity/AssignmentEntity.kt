package com.example.myapplication.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "assignments")
data class AssignmentEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val teacherId: String,
    val surahNumber: Int,
    val surahName: String = "",
    val startAyah: Int,
    val endAyah: Int,
    val logType: String = "SABAQ",
    val createdTimestamp: Long = System.currentTimeMillis(),
    val dueDateTimestamp: Long? = null,
    val status: String = "PRACTICE_IN_PROGRESS", // PRACTICE_IN_PROGRESS, ASSIGNED, SUBMITTED, UNDER_REVIEW, REVISION_REQUESTED, TEACHER_VERIFIED, APPROVED
    val notes: String = "",
    val submissionTimestamp: Long? = null,
    val audioRecordingPath: String? = null,
    val studentNotes: String = "",
    val reviewedTimestamp: Long? = null,
    val teacherReviewNotes: String = ""
)
