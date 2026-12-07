package com.example.myapplication.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "revision_schedules")
data class RevisionScheduleEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val studentName: String,
    val scheduleDate: Long = System.currentTimeMillis(),
    val sabaqSurahNumber: Int,
    val sabaqSurahName: String,
    val sabaqStartAyah: Int,
    val sabaqEndAyah: Int,
    val sabaqJuz: Int,
    val sabqiSurahNumber: Int,
    val sabqiSurahName: String,
    val sabqiStartAyah: Int,
    val sabqiEndAyah: Int,
    val sabqiJuz: Int,
    val manzilSurahNumber: Int,
    val manzilSurahName: String,
    val manzilStartAyah: Int,
    val manzilEndAyah: Int,
    val manzilJuz: Int,
    val isCompleted: Boolean = false,
    val notes: String = ""
)
