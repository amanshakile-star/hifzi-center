package com.example.myapplication.data.model

import java.util.UUID

enum class UserRole {
    TEACHER_MANAGER,
    TEACHER,
    STUDENT
}

data class StudentProfile(
    val currentJuz: Int = 1,
    val currentSurahNumber: Int = 1,
    val currentAyahNumber: Int = 1,
    val assignedGroup: String = "Group A",
    val dailySabaqTarget: String = "1 Page",
    val dailySabqiTarget: String = "0.5 Juz",
    val dailyManzilTarget: String = "1 Juz",
    val totalAyahsMemorized: Int = 0,
    val totalSurahsCompleted: Int = 0,
    val hifzStartDate: Long = System.currentTimeMillis() - 86400000L * 180, // 6 months ago default
    val targetCompletionDate: Long = System.currentTimeMillis() + 86400000L * 365 * 2 // 2 years default
)

data class User(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val email: String,
    val role: UserRole,
    val firebaseUid: String = "",
    val phoneNumber: String = "",
    val avatarUrl: String = "",
    val assignedTeacherId: String? = null,
    val studentIds: List<String> = emptyList(),
    val studentProfile: StudentProfile? = null,
    val requiresPasswordChange: Boolean = false,
    val status: String = "ACTIVE"
) {
    val isStudent: Boolean get() = role == UserRole.STUDENT
    val isTeacher: Boolean get() = role == UserRole.TEACHER
    val isTeacherManager: Boolean get() = role == UserRole.TEACHER_MANAGER
    val isAdmin: Boolean get() = role == UserRole.TEACHER_MANAGER
    val canReview: Boolean get() = role == UserRole.TEACHER || role == UserRole.TEACHER_MANAGER
    val isActive: Boolean get() = status.equals("ACTIVE", ignoreCase = true)
    val isPending: Boolean get() = status.equals("PENDING", ignoreCase = true)
    val isPendingApproval: Boolean get() = isPending
    val isRejected: Boolean get() = status.equals("REJECTED", ignoreCase = true)
}

data class LoginHistoryRecord(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val userName: String,
    val role: UserRole,
    val loginTimestamp: Long = System.currentTimeMillis(),
    val ipAddress: String = "192.168.1.10",
    val deviceName: String = "Android Device",
    val status: String = "SUCCESS"
)
