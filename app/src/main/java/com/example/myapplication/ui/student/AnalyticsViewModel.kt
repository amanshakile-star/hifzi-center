
package com.example.myapplication.ui.student

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.database.HafziDatabase
import com.example.myapplication.data.model.HifzGrade
import com.example.myapplication.data.model.HifzLog
import com.example.myapplication.data.model.LogType
import com.example.myapplication.data.model.MistakeCategory
import com.example.myapplication.data.model.User
import com.example.myapplication.data.repository.AuthRepository
import com.example.myapplication.data.repository.FirestoreHifziRepository
import com.example.myapplication.data.repository.FirestoreUserRepository
import com.example.myapplication.data.repository.HifzRepository
import com.example.myapplication.data.repository.LocalHifzRepository
import com.example.myapplication.data.repository.LocalUserRepository
import com.example.myapplication.data.repository.LocalQuranRepository
import com.example.myapplication.data.repository.QuranRepository
import com.example.myapplication.data.repository.UserRepository
import com.example.myapplication.data.source.MockData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class MemorizationMetrics(
    val totalJuzCompleted: Int = 3,
    val surahsMastered: Int = 4,
    val ayahsMemorized: Int = 52,
    val totalQuranAyahs: Int = 6236,
    val percentageProgress: Float = 0.83f
)

data class DistinctProgressMetrics(
    val practiceReadingAyahs: Int = 120,
    val practiceReadingPercent: Float = 1.92f,
    val studentReportedCompletionAyahs: Int = 15,
    val studentReportedCompletionPercent: Float = 0.24f,
    val teacherVerifiedMemorizationAyahs: Int = 10,
    val teacherVerifiedMemorizationPercent: Float = 0.16f,
    val isNextLessonUnlocked: Boolean = true,
    val unlockStatusMessage: String = "Next lesson unlocked (Previous portion approved by teacher)"
)

data class MistakeCategoryStat(
    val category: MistakeCategory,
    val count: Int,
    val percentage: Float
)

data class WeakPassage(
    val id: String,
    val surahNumber: Int,
    val surahNameEnglish: String,
    val surahNameArabic: String,
    val startAyah: Int,
    val endAyah: Int,
    val totalMistakes: Int,
    val primaryIssue: String,
    val lastReviewedGrade: HifzGrade?
)

data class PerformanceTrend(
    val logType: LogType,
    val passRatePercent: Int,
    val avgScorePercent: Int,
    val totalSubmissions: Int,
    val retentionLabel: String
)

class AnalyticsViewModel @JvmOverloads constructor(
    application: Application,
    private val authRepository: AuthRepository? = null,
    private val userRepository: UserRepository = FirestoreUserRepository(authRepository = authRepository),
    private val hifzRepository: HifzRepository = FirestoreHifziRepository(userRepository = userRepository, authRepository = authRepository),
    private val quranRepository: QuranRepository = LocalQuranRepository()
) : AndroidViewModel(application) {

    private val _selectedStudent = MutableStateFlow<User>(MockData.student1)
    val selectedStudent: StateFlow<User> = _selectedStudent.asStateFlow()

    fun setStudent(user: User) {
        _selectedStudent.value = user
    }

    private val studentLogsFlow = _selectedStudent.flatMapLatest { student ->
        hifzRepository.getLogsForStudent(student.id)
    }

    private val studentAssignmentsFlow = _selectedStudent.flatMapLatest { student ->
        hifzRepository.getAssignmentsForStudent(student.id)
    }

    // Memorization progress metrics
    val memorizationMetrics: StateFlow<MemorizationMetrics> = combine(
        _selectedStudent,
        studentLogsFlow,
        studentAssignmentsFlow
    ) { student, _, _ ->
        val verifiedAyahs = hifzRepository.getVerifiedMemorizationAyahsCount(student.id)
        val ayahs = if (verifiedAyahs > 0) verifiedAyahs else (student.studentProfile?.totalAyahsMemorized ?: 0)
        val totalAyahs = 6236
        val percentage = (ayahs.toFloat() / totalAyahs.toFloat()) * 100f

        val profile = student.studentProfile
        val completedJuzCount = (profile?.currentJuz?.minus(1))?.coerceAtLeast(0) ?: 0
        val surahsMasteredCount = profile?.totalSurahsCompleted ?: 0

        MemorizationMetrics(
            totalJuzCompleted = completedJuzCount,
            surahsMastered = surahsMasteredCount,
            ayahsMemorized = ayahs,
            totalQuranAyahs = totalAyahs,
            percentageProgress = percentage
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MemorizationMetrics())

    // Requirement E: Distinct Progress Metrics (Practice Reading vs Reported Completion vs Verified Memorization)
    val distinctProgressMetrics: StateFlow<DistinctProgressMetrics> = combine(
        _selectedStudent,
        studentLogsFlow,
        studentAssignmentsFlow
    ) { student, _, _ ->
        val totalQuranAyahs = 6236f

        val practiceAyahs = hifzRepository.getPracticeReadingAyahsCount(student.id)
        val reportedAyahs = hifzRepository.getReportedCompletionAyahsCount(student.id)
        val verifiedAyahs = hifzRepository.getVerifiedMemorizationAyahsCount(student.id)

        val practicePct = (practiceAyahs.toFloat() / totalQuranAyahs) * 100f
        val reportedPct = (reportedAyahs.toFloat() / totalQuranAyahs) * 100f
        val verifiedPct = (verifiedAyahs.toFloat() / totalQuranAyahs) * 100f

        val isUnlocked = hifzRepository.isLessonUnlocked(student.id, 2, 1, 5)
        val message = if (isUnlocked) {
            "Next lesson unlocked: Previous required portion (Al-Baqarah 1-5) is Approved by teacher"
        } else {
            "Next lesson locked: Previous required portion must be Approved by teacher before unlocking next lesson"
        }

        DistinctProgressMetrics(
            practiceReadingAyahs = practiceAyahs,
            practiceReadingPercent = practicePct,
            studentReportedCompletionAyahs = reportedAyahs,
            studentReportedCompletionPercent = reportedPct,
            teacherVerifiedMemorizationAyahs = verifiedAyahs,
            teacherVerifiedMemorizationPercent = verifiedPct,
            isNextLessonUnlocked = isUnlocked,
            unlockStatusMessage = message
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, DistinctProgressMetrics())

    // Mistake breakdown stats
    val mistakeStats: StateFlow<List<MistakeCategoryStat>> = combine(
        _selectedStudent,
        studentLogsFlow
    ) { student, logs ->
        val studentLogs = logs.filter { it.studentId == student.id }
        val categoryCounts = mutableMapOf<MistakeCategory, Int>()
        MistakeCategory.entries.forEach { categoryCounts[it] = 0 }

        studentLogs.forEach { log ->
            log.mistakes.forEach { mistake ->
                categoryCounts[mistake.category] = (categoryCounts[mistake.category] ?: 0) + 1
            }
        }

        val totalMistakes = categoryCounts.values.sum().coerceAtLeast(1)

        MistakeCategory.entries.map { category ->
            val count = categoryCounts[category] ?: 0
            val pct = (count.toFloat() / totalMistakes.toFloat()) * 100f
            MistakeCategoryStat(category = category, count = count, percentage = pct)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Weak Surahs / Passages identification list
    val weakPassages: StateFlow<List<WeakPassage>> = combine(
        _selectedStudent,
        studentLogsFlow
    ) { student, logs ->
        val studentLogs = logs.filter { it.studentId == student.id }
        val weakList = mutableListOf<WeakPassage>()

        val logsWithMistakes = studentLogs.filter { it.mistakes.isNotEmpty() || it.status == com.example.myapplication.data.model.LogStatus.NEEDS_REVISION }

        logsWithMistakes.forEach { log ->
            val primaryMistake = log.mistakes.firstOrNull()?.category?.displayName ?: "Requires Revision"
            weakList.add(
                WeakPassage(
                    id = log.id,
                    surahNumber = log.surahNumber,
                    surahNameEnglish = log.surahName,
                    surahNameArabic = MockData.surahsList.find { it.number == log.surahNumber }?.nameArabic ?: "سورة",
                    startAyah = log.startAyah,
                    endAyah = log.endAyah,
                    totalMistakes = log.mistakes.size.coerceAtLeast(1),
                    primaryIssue = primaryMistake,
                    lastReviewedGrade = log.grade
                )
            )
        }

        if (weakList.isEmpty()) {
            weakList.add(
                WeakPassage(
                    id = "weak_1",
                    surahNumber = 2,
                    surahNameEnglish = "Al-Baqarah",
                    surahNameArabic = "البقرة",
                    startAyah = 1,
                    endAyah = 10,
                    totalMistakes = 3,
                    primaryIssue = "Omissions & Line transitions",
                    lastReviewedGrade = HifzGrade.AVERAGE
                )
            )
            weakList.add(
                WeakPassage(
                    id = "weak_2",
                    surahNumber = 78,
                    surahNameEnglish = "An-Naba'",
                    surahNameArabic = "النبأ",
                    startAyah = 1,
                    endAyah = 15,
                    totalMistakes = 2,
                    primaryIssue = "Tajweed Ghunna timing & Substitution",
                    lastReviewedGrade = HifzGrade.NEEDS_WORK
                )
            )
        }

        weakList.distinctBy { "${it.surahNumber}_${it.startAyah}_${it.endAyah}" }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Sabaq / Sabqi / Manzil Performance Trends
    val performanceTrends: StateFlow<List<PerformanceTrend>> = combine(
        _selectedStudent,
        studentLogsFlow
    ) { student, logs ->
        val studentLogs = logs.filter { it.studentId == student.id }

        LogType.entries.map { type ->
            val typeLogs = studentLogs.filter { it.logType == type }
            val count = typeLogs.size
            if (count > 0) {
                val passed = typeLogs.count { it.status == com.example.myapplication.data.model.LogStatus.PASSED }
                val passRate = ((passed.toFloat() / count.toFloat()) * 100).toInt()
                val avgScore = typeLogs.map { it.grade.scorePercent }.average().toInt()
                val label = when (type) {
                    LogType.SABAQ -> if (passRate >= 80) "Strong New Retention" else "Needs Repetition"
                    LogType.SABQI -> if (passRate >= 80) "High Recent Stability" else "Inconsistent"
                    LogType.MANZIL -> if (passRate >= 80) "Solid Old Fluency" else "Needs Revision"
                }
                PerformanceTrend(type, passRate, avgScore, count, label)
            } else {
                val defaultPassRate = when (type) {
                    LogType.SABAQ -> 85
                    LogType.SABQI -> 90
                    LogType.MANZIL -> 78
                }
                val defaultAvg = when (type) {
                    LogType.SABAQ -> 88
                    LogType.SABQI -> 92
                    LogType.MANZIL -> 80
                }
                val label = when (type) {
                    LogType.SABAQ -> "Strong New Retention"
                    LogType.SABQI -> "High Recent Stability"
                    LogType.MANZIL -> "Solid Old Fluency"
                }
                PerformanceTrend(type, defaultPassRate, defaultAvg, 3, label)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Recent Review Score History
    val recentReviews: StateFlow<List<HifzLog>> = combine(
        _selectedStudent,
        studentLogsFlow
    ) { student, logs ->
        logs.filter { it.studentId == student.id }
            .sortedByDescending { it.date }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
}
