package com.example.myapplication.data.model

import java.util.UUID

enum class NotificationType(val label: String, val arabicLabel: String) {
    LESSON_UPDATED("Lesson Limits Updated", "تحديث خطة الحفظ"),
    ASSIGNMENT_CREATED("New Teacher Assignment", "واجب جديد"),
    SUBMISSION_REVIEWED("Recitation Reviewed", "تم تقييم التلاوة"),
    SUBMISSION_RECEIVED("New Student Submission", "تسميع جديد"),
    ACCOUNT_UPDATE("Account & Halaqah Update", "تحديث الحساب")
}

data class AppNotification(
    val id: String = "notif_${UUID.randomUUID().toString().take(8)}",
    val recipientId: String,
    val senderId: String,
    val senderName: String,
    val type: NotificationType,
    val title: String,
    val message: String,
    val targetRoute: String = "assigned_lessons",
    val relatedId: String = "",
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

