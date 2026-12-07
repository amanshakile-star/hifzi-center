package com.example.myapplication.data.model

import java.util.UUID

enum class AssignmentStatus(val displayName: String) {
    ASSIGNED("Assigned"),
    PRACTICE_IN_PROGRESS("Practice In Progress"),
    IN_PROGRESS("In Progress"),
    SUBMITTED("Submitted"),
    UNDER_REVIEW("Under Review"),
    APPROVED("Approved"),
    TEACHER_VERIFIED("Teacher Verified"),
    REVISION_REQUESTED("Revision Requested")
}

data class AssignmentAttempt(
    val attemptNumber: Int,
    val submissionTimestamp: Long = System.currentTimeMillis(),
    val audioRecordingPath: String? = null,
    val studentNotes: String = "",
    val reviewedTimestamp: Long? = null,
    val teacherId: String? = null,
    val status: AssignmentStatus = AssignmentStatus.SUBMITTED,
    val mistakes: List<MistakeRecord> = emptyList(),
    val feedback: String = ""
)

data class TeacherAssignment(
    val id: String = UUID.randomUUID().toString(),
    val studentId: String,
    val teacherId: String,
    val surahNumber: Int,
    val surahName: String = "",
    val startAyah: Int,
    val endAyah: Int,
    val logType: LogType = LogType.SABAQ,
    val createdTimestamp: Long = System.currentTimeMillis(),
    val dueDateTimestamp: Long? = null,
    val status: AssignmentStatus = AssignmentStatus.ASSIGNED,
    val notes: String = "",
    val submissionTimestamp: Long? = null,
    val audioRecordingPath: String? = null,
    val studentNotes: String = "",
    val reviewedTimestamp: Long? = null,
    val mistakes: List<MistakeRecord> = emptyList(),
    val teacherReviewNotes: String = "",
    val teacherReview: TeacherReview? = null,
    val attemptsHistory: List<AssignmentAttempt> = emptyList()
) {
    val totalAyahsCount: Int get() = (endAyah - startAyah + 1).coerceAtLeast(1)
    val isOverdue: Boolean get() = dueDateTimestamp != null && dueDateTimestamp < System.currentTimeMillis() && status != AssignmentStatus.APPROVED
}

enum class TeacherAssignmentFilter(val displayName: String) {
    ALL("All Assignments"),
    PENDING_SUBMISSIONS("Pending Submissions"),
    OVERDUE("Overdue"),
    REVISION_REQUIRED("Revision Required"),
    RECENTLY_COMPLETED("Recently Completed")
}
