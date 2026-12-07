package com.example.myapplication.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "verified_progress")
data class VerifiedProgressEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val surahNumber: Int,
    val startAyah: Int,
    val endAyah: Int,
    val verifiedTimestamp: Long = System.currentTimeMillis(),
    val verifiedByTeacherId: String
)
