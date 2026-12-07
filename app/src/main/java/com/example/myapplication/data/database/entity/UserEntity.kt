package com.example.myapplication.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val firebaseUid: String = "",
    val email: String,
    val passwordHash: String = "",
    val salt: String = "",
    val name: String,
    val role: String, // TEACHER_MANAGER, TEACHER, STUDENT
    val teacherId: String? = null,
    val status: String = "ACTIVE",
    val createdTimestamp: Long = System.currentTimeMillis(),
    val phoneNumber: String = "",
    val avatarUrl: String = "",
    val studentIdsJson: String = "[]",
    val requiresPasswordChange: Boolean = false
)
