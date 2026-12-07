package com.example.myapplication.data.model

import java.util.UUID

enum class LogType(val displayName: String, val description: String) {
    SABAQ("Sabaq (New Lesson)", "Today's new memorization portion"),
    SABQI("Sabqi (Recent Revision)", "Revision of recently memorized parts (last 5-10 pages)"),
    MANZIL("Manzil (Old Revision)", "Revision of older memorized Juz/Surahs")
}

enum class LogStatus(val displayName: String) {
    PENDING_REVIEW("Pending Review"),
    PASSED("Passed"),
    NEEDS_REVISION("Needs Revision"),
    REPEAT("Repeat Portion")
}

enum class HifzGrade(val displayName: String, val scorePercent: Int) {
    EXCELLENT("Mumtaz (Excellent)", 100),
    GOOD("Jayyid Jiddan (Very Good)", 85),
    AVERAGE("Jayyid (Good)", 70),
    NEEDS_WORK("Maqbul (Needs Work)", 55),
    FAIL("Rasib (Repeat)", 40)
}

data class HifzLog(
    val id: String = UUID.randomUUID().toString(),
    val studentId: String,
    val studentName: String,
    val teacherId: String,
    val date: Long = System.currentTimeMillis(),
    val logType: LogType,
    val surahNumber: Int,
    val surahName: String,
    val startAyah: Int,
    val endAyah: Int,
    val juzNumber: Int,
    val pageNumber: Int? = null,
    val status: LogStatus = LogStatus.PENDING_REVIEW,
    val grade: HifzGrade = HifzGrade.GOOD,
    val mistakes: List<MistakeRecord> = emptyList(),
    val teacherReview: TeacherReview? = null,
    val audioRecordingPath: String? = null,
    val notes: String = ""
) {
    val totalAyahsCount: Int get() = (endAyah - startAyah + 1).coerceAtLeast(1)
    val mistakeCount: Int get() = mistakes.size
}
