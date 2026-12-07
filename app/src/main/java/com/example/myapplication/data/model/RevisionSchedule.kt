package com.example.myapplication.data.model

import java.util.UUID

data class Portion(
    val surahNumber: Int,
    val surahName: String,
    val startAyah: Int,
    val endAyah: Int,
    val juzNumber: Int,
    val pageStart: Int? = null,
    val pageEnd: Int? = null
)

data class RevisionSchedule(
    val id: String = UUID.randomUUID().toString(),
    val studentId: String,
    val studentName: String,
    val scheduleDate: Long = System.currentTimeMillis(),
    val sabaqTarget: Portion,
    val sabqiTarget: Portion,
    val manzilTarget: Portion,
    val isCompleted: Boolean = false,
    val notes: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val assignmentStatus: String = "ASSIGNED"
)
