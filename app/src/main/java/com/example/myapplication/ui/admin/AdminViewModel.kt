package com.example.myapplication.ui.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.database.HafziDatabase
import com.example.myapplication.data.model.AppNotification
import com.example.myapplication.data.model.HifzLog
import com.example.myapplication.data.model.LogStatus
import com.example.myapplication.data.model.LoginHistoryRecord
import com.example.myapplication.data.model.MistakeCategory
import com.example.myapplication.data.model.NotificationType
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.repository.AuthRepository
import com.example.myapplication.data.repository.FirebaseAuthRepository
import com.example.myapplication.data.repository.FirestoreHifziRepository
import com.example.myapplication.data.repository.FirestoreNotificationRepository
import com.example.myapplication.data.repository.FirestoreUserRepository
import com.example.myapplication.data.repository.HifzRepository
import com.example.myapplication.data.repository.NotificationRepository
import com.example.myapplication.data.repository.UserRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ActivitySummaryStats(
    val totalReviewsCount: Int = 0,
    val pendingReviewsCount: Int = 0,
    val passedCount: Int = 0,
    val needsRevisionCount: Int = 0,
    val passRatePercent: Int = 0,
    val mistakesByCategory: Map<MistakeCategory, Int> = emptyMap()
)

data class TeacherActivityRecord(
    val teacherId: String,
    val teacherName: String,
    val assignedStudentsCount: Int,
    val reviewsDoneCount: Int,
    val passRatePercent: Int
)

class AdminViewModel @JvmOverloads constructor(
    application: Application,
    private val authRepository: AuthRepository = FirebaseAuthRepository(),
    private val userRepository: UserRepository = FirestoreUserRepository(authRepository = authRepository),
    private val hifzRepository: HifzRepository = FirestoreHifziRepository(userRepository = userRepository, authRepository = authRepository),
    private val notificationRepository: NotificationRepository = FirestoreNotificationRepository()
) : AndroidViewModel(application) {

    private val _currentManager = MutableStateFlow<User?>(authRepository.getCurrentUser())
    val currentManager: StateFlow<User?> = _currentManager.asStateFlow()

    fun setManagerUser(user: User?) {
        _currentManager.value = user
    }

    init {
        viewModelScope.launch {
            authRepository.currentAuthenticatedUser.collect { user ->
                if (user != null && user.isTeacherManager) {
                    _currentManager.value = user
                    userRepository.refreshUsers()
                }
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            userRepository.refreshUsers()
        }
    }

    val allUsers: StateFlow<List<User>> = userRepository.users

    // Eligible active teachers who can receive student assignments (strictly TEACHER and ACTIVE)
    val activeTeachers: StateFlow<List<User>> = userRepository.users.map { list ->
        list.filter { it.role == UserRole.TEACHER && it.status.equals("ACTIVE", ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val teachers: StateFlow<List<User>> = userRepository.users.map { list ->
        list.filter { it.role == UserRole.TEACHER || it.role == UserRole.TEACHER_MANAGER }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val students: StateFlow<List<User>> = userRepository.users.map { list ->
        list.filter { it.role == UserRole.STUDENT }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Pending student registrations requiring Manager review & approval
    val pendingStudents: StateFlow<List<User>> = userRepository.users.map { list ->
        list.filter { it.role == UserRole.STUDENT && it.status.equals("PENDING", ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Approved active students
    val activeStudents: StateFlow<List<User>> = userRepository.users.map { list ->
        list.filter { it.role == UserRole.STUDENT && it.status.equals("ACTIVE", ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Students with no assigned teacher
    val unassignedStudents: StateFlow<List<User>> = userRepository.users.map { list ->
        list.filter { it.role == UserRole.STUDENT && (it.assignedTeacherId.isNullOrBlank()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val loginHistory: StateFlow<List<LoginHistoryRecord>> = userRepository.getLoginHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLogs: StateFlow<List<HifzLog>> = hifzRepository.getAllLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Activity Summary Stats
    val activitySummary: StateFlow<ActivitySummaryStats> = hifzRepository.getAllLogs().map { logs ->
        val total = logs.size
        val pending = logs.count { it.status == LogStatus.PENDING_REVIEW }
        val passed = logs.count { it.status == LogStatus.PASSED }
        val needsRevision = logs.count { it.status == LogStatus.NEEDS_REVISION || it.status == LogStatus.REPEAT }
        val reviewedCount = (passed + needsRevision).coerceAtLeast(1)
        val passRate = (passed * 100) / reviewedCount

        val mistakeCounts = mutableMapOf<MistakeCategory, Int>()
        MistakeCategory.entries.forEach { mistakeCounts[it] = 0 }
        logs.forEach { log ->
            log.mistakes.forEach { mstk ->
                mistakeCounts[mstk.category] = (mistakeCounts[mstk.category] ?: 0) + 1
            }
        }

        ActivitySummaryStats(
            totalReviewsCount = total,
            pendingReviewsCount = pending,
            passedCount = passed,
            needsRevisionCount = needsRevision,
            passRatePercent = passRate,
            mistakesByCategory = mistakeCounts
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ActivitySummaryStats())

    // Teacher Summary Leaderboard
    val teacherSummaries: StateFlow<List<TeacherActivityRecord>> = combine(
        teachers,
        students,
        hifzRepository.getAllLogs()
    ) { teacherList, studentList, logs ->
        teacherList.map { teacher ->
            val assignedCount = studentList.count { it.assignedTeacherId == teacher.id }
            val teacherLogs = logs.filter { it.teacherId == teacher.id }
            val doneCount = teacherLogs.count { it.status != LogStatus.PENDING_REVIEW }
            val passedCount = teacherLogs.count { it.status == LogStatus.PASSED }
            val passRate = if (doneCount > 0) (passedCount * 100) / doneCount else 0

            TeacherActivityRecord(
                teacherId = teacher.id,
                teacherName = teacher.name,
                assignedStudentsCount = assignedCount,
                reviewsDoneCount = doneCount,
                passRatePercent = passRate
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun assignStudentToTeacher(studentId: String, teacherId: String?): Result<Unit> {
        // Enforce requirement: Do not assign students to inactive teachers or Teacher Managers
        if (teacherId != null) {
            val eligible = activeTeachers.value.any { it.id == teacherId }
            if (!eligible) {
                return Result.failure(IllegalArgumentException("Cannot assign: Target user is not an active Teacher."))
            }
        }
        val manager = _currentManager.value ?: authRepository.getCurrentUser()
        val result = userRepository.assignStudentToTeacherResult(studentId, teacherId, manager)
        if (result.isSuccess && manager != null) {
            val studentName = allUsers.value.find { it.id == studentId }?.name ?: "Student"
            val teacherName = activeTeachers.value.find { it.id == teacherId }?.name
            viewModelScope.launch {
                notificationRepository.sendNotification(
                    AppNotification(
                        recipientId = studentId,
                        senderId = manager.id,
                        senderName = manager.name,
                        type = NotificationType.ACCOUNT_UPDATE,
                        title = "Halaqah Teacher Updated",
                        message = if (teacherName != null) "You have been assigned to $teacherName." else "Your teacher assignment was cleared.",
                        targetRoute = "assigned_lessons",
                        relatedId = studentId
                    )
                )
                if (!teacherId.isNullOrBlank()) {
                    notificationRepository.sendNotification(
                        AppNotification(
                            recipientId = teacherId,
                            senderId = manager.id,
                            senderName = manager.name,
                            type = NotificationType.ACCOUNT_UPDATE,
                            title = "New Student Assigned",
                            message = "$studentName has been assigned to your Halaqah.",
                            targetRoute = "scheduling",
                            relatedId = studentId
                        )
                    )
                }
            }
        }
        return result
    }

    fun approveStudent(studentId: String): Result<Unit> {
        val manager = _currentManager.value ?: authRepository.getCurrentUser()
        val result = userRepository.updateStudentStatusResult(studentId, "ACTIVE", manager)
        if (result.isSuccess && manager != null) {
            viewModelScope.launch {
                notificationRepository.sendNotification(
                    AppNotification(
                        recipientId = studentId,
                        senderId = manager.id,
                        senderName = manager.name,
                        type = NotificationType.ACCOUNT_UPDATE,
                        title = "Account Approved",
                        message = "Assalamu Alaikum! Your Hifzi Center student account is now ACTIVE.",
                        targetRoute = "assigned_lessons",
                        relatedId = studentId
                    )
                )
            }
        }
        return result
    }

    fun rejectStudent(studentId: String): Result<Unit> {
        val manager = _currentManager.value ?: authRepository.getCurrentUser()
        return userRepository.updateStudentStatusResult(studentId, "REJECTED", manager)
    }

    fun promoteToTeacher(userId: String): Result<Unit> {
        val manager = _currentManager.value ?: authRepository.getCurrentUser()
        val result = userRepository.promoteToTeacherResult(userId, manager)
        if (result.isSuccess && manager != null) {
            viewModelScope.launch {
                notificationRepository.sendNotification(
                    AppNotification(
                        recipientId = userId,
                        senderId = manager.id,
                        senderName = manager.name,
                        type = NotificationType.ACCOUNT_UPDATE,
                        title = "Promoted to Quran Teacher",
                        message = "Your role has been updated to ACTIVE Quran Teacher by ${manager.name}.",
                        targetRoute = "teacher_review",
                        relatedId = userId
                    )
                )
            }
        }
        return result
    }

    fun registerTeacherOrManagerByAdmin(
        name: String,
        email: String,
        password: String,
        role: UserRole
    ): Result<User> {
        val newUser = User(
            id = UUID.randomUUID().toString(),
            name = name,
            email = email,
            role = role,
            requiresPasswordChange = true
        )
        return userRepository.registerUserByAdmin(newUser, password)
    }

    fun updateUserRole(userId: String, newRole: UserRole): Boolean {
        return userRepository.updateUserRole(userId, newRole)
    }

    fun registerStudent(
        name: String,
        email: String,
        password: String,
        phoneNumber: String = "",
        currentJuz: Int = 1,
        targetSabaq: String = "1 Page",
        targetSabqi: String = "0.5 Juz",
        targetManzil: String = "1 Juz",
        assignedGroup: String = "Group A",
        teacherId: String? = null,
        onResult: (Result<User>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = userRepository.registerStudentByManager(
                name = name,
                email = email,
                password = password,
                phoneNumber = phoneNumber,
                currentJuz = currentJuz,
                targetSabaq = targetSabaq,
                targetSabqi = targetSabqi,
                targetManzil = targetManzil,
                assignedGroup = assignedGroup,
                teacherId = teacherId,
                performingUser = _currentManager.value ?: authRepository.getCurrentUser()
            )
            refresh()
            onResult(result)
        }
    }
}
