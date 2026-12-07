package com.example.myapplication.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface ScreenRoute : NavKey {
    @Serializable
    data object Login : ScreenRoute

    @Serializable
    data object StudentRegistration : ScreenRoute

    @Serializable
    data class GuestQuranReader(val surahNumber: Int = 1) : ScreenRoute

    @Serializable
    data class StandaloneQuranReader(val surahNumber: Int = 1, val startAyah: Int = 1) : ScreenRoute

    @Serializable
    data object AdminDashboard : ScreenRoute

    @Serializable
    data object TeacherReviewWorkspace : ScreenRoute

    @Serializable
    data object RevisionScheduling : ScreenRoute

    @Serializable
    data object StudentAssignedLessons : ScreenRoute

    @Serializable
    data object StudentPrivateTasks : ScreenRoute

    @Serializable
    data class StudentLessonPractice(
        val surahNumber: Int,
        val startAyah: Int,
        val endAyah: Int,
        val lessonTitle: String = "Assigned Lesson"
    ) : ScreenRoute

    @Serializable
    data class StudentQuranReader(val surahNumber: Int = 1, val startAyah: Int = 1) : ScreenRoute

    @Serializable
    data object StudentDailyHifzLog : ScreenRoute

    @Serializable
    data object StudentAnalyticsDashboard : ScreenRoute

    @Serializable
    data object StudentProfile : ScreenRoute

    @Serializable
    data object UserProfile : ScreenRoute

    @Serializable
    data object Notifications : ScreenRoute

    @Serializable
    data object PendingApproval : ScreenRoute

    @Serializable
    data object RejectedRegistration : ScreenRoute
}
