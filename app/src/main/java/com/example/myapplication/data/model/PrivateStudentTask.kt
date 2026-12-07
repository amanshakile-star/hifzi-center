package com.example.myapplication.data.model

import java.util.UUID

enum class PrivateGoalType(val displayName: String, val arabicLabel: String) {
    MEMORIZATION("Personal Memorization", "حفظ خاص"),
    REVISION("Self Revision", "مراجعة ذاتية"),
    READING("Daily Tilawah", "تلاوة يومية")
}

data class PrivateStudentTask(
    val id: String = "ptask_${UUID.randomUUID().toString().take(8)}",
    val studentId: String,
    val title: String,
    val goalType: PrivateGoalType = PrivateGoalType.MEMORIZATION,
    val surahNumber: Int = 1,
    val surahName: String = "Al-Fatihah",
    val startAyah: Int = 1,
    val endAyah: Int = 7,
    val targetSessions: Int = 3,
    val completedSessions: Int = 0,
    val isCompleted: Boolean = false,
    val personalNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

