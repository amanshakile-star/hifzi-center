package com.example.myapplication.data.repository

import com.example.myapplication.data.model.AssignmentAttempt
import com.example.myapplication.data.model.AssignmentStatus
import com.example.myapplication.data.model.HifzGrade
import com.example.myapplication.data.model.HifzLog
import com.example.myapplication.data.model.LogStatus
import com.example.myapplication.data.model.LogType
import com.example.myapplication.data.model.MistakeCategory
import com.example.myapplication.data.model.MistakeRecord
import com.example.myapplication.data.model.RevisionSchedule
import com.example.myapplication.data.model.TeacherAssignment
import com.example.myapplication.data.model.TeacherAssignmentFilter
import com.example.myapplication.data.model.TeacherReview
import com.example.myapplication.data.model.User
import com.example.myapplication.data.source.MockData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

interface HifzRepository {
    val logs: StateFlow<List<HifzLog>>
    val schedules: StateFlow<List<RevisionSchedule>>
    val assignments: StateFlow<List<TeacherAssignment>>

    fun getAllLogs(): Flow<List<HifzLog>>
    fun getLogsForStudent(studentId: String): Flow<List<HifzLog>>
    fun getLogsForTeacher(teacherId: String): Flow<List<HifzLog>>
    fun getLogById(id: String): HifzLog?
    fun addLog(log: HifzLog): HifzLog
    fun updateLog(log: HifzLog): Boolean
    fun deleteLog(id: String): Boolean
    fun addTeacherReview(logId: String, review: TeacherReview): Boolean
    fun updateLogWithReview(
        logId: String,
        status: LogStatus,
        grade: HifzGrade,
        mistakes: List<MistakeRecord>,
        review: TeacherReview
    ): Boolean
    fun getMistakeStatsForStudent(studentId: String): Map<MistakeCategory, Int>
    fun getRevisionSchedule(studentId: String): Flow<RevisionSchedule?>
    fun getAllRevisionSchedules(): Flow<List<RevisionSchedule>>
    fun updateRevisionSchedule(schedule: RevisionSchedule): Boolean
    fun updateRevisionScheduleResult(schedule: RevisionSchedule, performingUser: User? = null): Result<Unit> {
        val ok = updateRevisionSchedule(schedule)
        return if (ok) Result.success(Unit) else Result.failure(Exception("Failed to save revision schedule"))
    }

    // --- TEACHER ASSIGNMENTS & VERIFIED PROGRESS METHODS ---
    fun getAllAssignments(): Flow<List<TeacherAssignment>>
    fun getAssignmentsForStudent(studentId: String): Flow<List<TeacherAssignment>>
    fun getAssignmentsForTeacher(teacherId: String): Flow<List<TeacherAssignment>>
    fun getAssignmentById(id: String): TeacherAssignment?
    fun createAssignments(
        teacherId: String,
        studentIds: List<String>,
        surahNumber: Int,
        surahName: String,
        startAyah: Int,
        endAyah: Int,
        logType: LogType = LogType.SABAQ,
        dueDateTimestamp: Long? = null,
        notes: String = "",
        performingUser: User? = null
    ): List<TeacherAssignment>

    fun submitAssignment(
        assignmentId: String,
        studentId: String,
        audioRecordingPath: String?,
        notes: String,
        performingUser: User? = null
    ): Boolean

    fun evaluateSubmission(
        assignmentId: String,
        teacherId: String,
        isApproved: Boolean,
        mistakes: List<MistakeRecord> = emptyList(),
        feedback: String = "",
        performingUser: User? = null
    ): Boolean

    fun getFilteredAssignmentsForTeacher(
        teacherId: String,
        filter: TeacherAssignmentFilter
    ): Flow<List<TeacherAssignment>>

    fun getVerifiedMemorizationAyahsCount(studentId: String): Int
    fun getReportedCompletionAyahsCount(studentId: String): Int
    fun getPracticeReadingAyahsCount(studentId: String): Int
    fun isLessonUnlocked(
        studentId: String,
        requiredSurah: Int,
        requiredStartAyah: Int,
        requiredEndAyah: Int
    ): Boolean
}

class LocalHifzRepository(
    private val userRepository: UserRepository? = null
) : HifzRepository {

    private val _logs = MutableStateFlow<List<HifzLog>>(MockData.hifzLogsList)
    override val logs: StateFlow<List<HifzLog>> = _logs.asStateFlow()

    private val _schedules = MutableStateFlow<List<RevisionSchedule>>(MockData.revisionSchedulesList)
    override val schedules: StateFlow<List<RevisionSchedule>> = _schedules.asStateFlow()

    private val _assignments = MutableStateFlow<List<TeacherAssignment>>(MockData.teacherAssignmentsList)
    override val assignments: StateFlow<List<TeacherAssignment>> = _assignments.asStateFlow()

    // Practice reading ayahs tracked strictly separately
    private val _practiceReadingAyahsMap = MutableStateFlow<Map<String, Int>>(mapOf("user_student_1" to 120, "user_student_2" to 300))

    private fun checkTeacherOrAdminAuthorization(performingUser: User?, studentId: String) {
        if (performingUser == null) return
        if (performingUser.isAdmin) return

        val targetStudent = userRepository?.getUserById(studentId)
            ?: MockData.usersList.find { it.id == studentId }

        val assignedTeacherId = targetStudent?.assignedTeacherId
        val isAssigned = performingUser.isTeacher &&
                (performingUser.id == assignedTeacherId || performingUser.studentIds.contains(studentId))

        if (!isAssigned) {
            throw SecurityException("Unauthorized: Only the assigned teacher or Admin can perform this action for student $studentId")
        }
    }

    override fun getAllLogs(): Flow<List<HifzLog>> = _logs

    override fun getLogsForStudent(studentId: String): Flow<List<HifzLog>> {
        return _logs.map { list -> list.filter { it.studentId == studentId } }
    }

    override fun getLogsForTeacher(teacherId: String): Flow<List<HifzLog>> {
        return _logs.map { list -> list.filter { it.teacherId == teacherId } }
    }

    override fun getLogById(id: String): HifzLog? {
        return _logs.value.find { it.id == id }
    }

    override fun addLog(log: HifzLog): HifzLog {
        val currentList = _logs.value.toMutableList()
        currentList.add(0, log)
        _logs.value = currentList

        // Increment practice reading ayahs when logging practice/reading
        val currentPractice = _practiceReadingAyahsMap.value.toMutableMap()
        currentPractice[log.studentId] = (currentPractice[log.studentId] ?: 0) + log.totalAyahsCount
        _practiceReadingAyahsMap.value = currentPractice

        return log
    }

    override fun updateLog(log: HifzLog): Boolean {
        val currentList = _logs.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == log.id }
        return if (index != -1) {
            currentList[index] = log
            _logs.value = currentList
            true
        } else {
            false
        }
    }

    override fun deleteLog(id: String): Boolean {
        val currentList = _logs.value.toMutableList()
        val removed = currentList.removeIf { it.id == id }
        if (removed) {
            _logs.value = currentList
        }
        return removed
    }

    override fun addTeacherReview(logId: String, review: TeacherReview): Boolean {
        val targetLog = getLogById(logId) ?: return false
        val updatedLog = targetLog.copy(
            teacherReview = review,
            status = if (review.rating >= 3) LogStatus.PASSED else LogStatus.NEEDS_REVISION
        )
        return updateLog(updatedLog)
    }

    override fun updateLogWithReview(
        logId: String,
        status: LogStatus,
        grade: HifzGrade,
        mistakes: List<MistakeRecord>,
        review: TeacherReview
    ): Boolean {
        val targetLog = getLogById(logId) ?: return false
        val updatedLog = targetLog.copy(
            status = status,
            grade = grade,
            mistakes = mistakes,
            teacherReview = review
        )
        return updateLog(updatedLog)
    }

    override fun getMistakeStatsForStudent(studentId: String): Map<MistakeCategory, Int> {
        val studentLogs = _logs.value.filter { it.studentId == studentId }
        val studentAssignments = _assignments.value.filter { it.studentId == studentId }
        val counts = mutableMapOf<MistakeCategory, Int>()
        MistakeCategory.entries.forEach { counts[it] = 0 }

        studentLogs.forEach { log ->
            log.mistakes.forEach { mistake ->
                counts[mistake.category] = (counts[mistake.category] ?: 0) + 1
            }
        }
        studentAssignments.forEach { assign ->
            assign.mistakes.forEach { mistake ->
                counts[mistake.category] = (counts[mistake.category] ?: 0) + 1
            }
        }
        return counts
    }

    override fun getRevisionSchedule(studentId: String): Flow<RevisionSchedule?> {
        return _schedules.map { list -> list.find { it.studentId == studentId } }
    }

    override fun getAllRevisionSchedules(): Flow<List<RevisionSchedule>> = _schedules

    override fun updateRevisionSchedule(schedule: RevisionSchedule): Boolean {
        val currentList = _schedules.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == schedule.id }
        return if (index != -1) {
            currentList[index] = schedule
            _schedules.value = currentList
            true
        } else {
            currentList.add(schedule)
            _schedules.value = currentList
            true
        }
    }

    // --- TEACHER ASSIGNMENTS IMPLEMENTATION ---

    override fun getAllAssignments(): Flow<List<TeacherAssignment>> = _assignments

    override fun getAssignmentsForStudent(studentId: String): Flow<List<TeacherAssignment>> {
        return _assignments.map { list -> list.filter { it.studentId == studentId } }
    }

    override fun getAssignmentsForTeacher(teacherId: String): Flow<List<TeacherAssignment>> {
        return _assignments.map { list ->
            list.filter { assign ->
                assign.teacherId == teacherId ||
                        userRepository?.getUserById(teacherId)?.isAdmin == true ||
                        MockData.teacherManager.id == teacherId
            }
        }
    }

    override fun getAssignmentById(id: String): TeacherAssignment? {
        return _assignments.value.find { it.id == id }
    }

    override fun createAssignments(
        teacherId: String,
        studentIds: List<String>,
        surahNumber: Int,
        surahName: String,
        startAyah: Int,
        endAyah: Int,
        logType: LogType,
        dueDateTimestamp: Long?,
        notes: String,
        performingUser: User?
    ): List<TeacherAssignment> {
        val createdList = mutableListOf<TeacherAssignment>()
        val currentAssignments = _assignments.value.toMutableList()

        for (studentId in studentIds) {
            checkTeacherOrAdminAuthorization(performingUser, studentId)

            val newAssignment = TeacherAssignment(
                id = "assign_${UUID.randomUUID().toString().take(8)}",
                studentId = studentId,
                teacherId = teacherId,
                surahNumber = surahNumber,
                surahName = surahName,
                startAyah = startAyah,
                endAyah = endAyah,
                logType = logType,
                createdTimestamp = System.currentTimeMillis(),
                dueDateTimestamp = dueDateTimestamp,
                status = AssignmentStatus.ASSIGNED,
                notes = notes
            )
            createdList.add(newAssignment)
            currentAssignments.add(0, newAssignment)
        }

        _assignments.value = currentAssignments
        return createdList
    }

    override fun submitAssignment(
        assignmentId: String,
        studentId: String,
        audioRecordingPath: String?,
        notes: String,
        performingUser: User?
    ): Boolean {
        if (performingUser != null && performingUser.isStudent && performingUser.id != studentId) {
            throw SecurityException("Unauthorized: Student ${performingUser.id} cannot submit assignment for student $studentId")
        }

        val target = getAssignmentById(assignmentId) ?: return false
        if (target.studentId != studentId) {
            throw SecurityException("Assignment does not belong to student $studentId")
        }

        // Prevent duplicate submissions if already submitted/under review/approved
        if (target.status == AssignmentStatus.SUBMITTED || target.status == AssignmentStatus.UNDER_REVIEW || target.status == AssignmentStatus.APPROVED) {
            return false
        }

        val history = target.attemptsHistory.toMutableList()
        if (target.status == AssignmentStatus.REVISION_REQUESTED) {
            history.add(
                AssignmentAttempt(
                    attemptNumber = history.size + 1,
                    submissionTimestamp = target.submissionTimestamp ?: System.currentTimeMillis(),
                    audioRecordingPath = target.audioRecordingPath,
                    studentNotes = target.studentNotes,
                    reviewedTimestamp = target.reviewedTimestamp,
                    teacherId = target.teacherId,
                    status = target.status,
                    mistakes = target.mistakes,
                    feedback = target.teacherReviewNotes
                )
            )
        }

        val updated = target.copy(
            status = AssignmentStatus.SUBMITTED,
            submissionTimestamp = System.currentTimeMillis(),
            audioRecordingPath = audioRecordingPath ?: target.audioRecordingPath,
            studentNotes = notes,
            attemptsHistory = history
        )

        val currentList = _assignments.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == assignmentId }
        return if (index != -1) {
            currentList[index] = updated
            _assignments.value = currentList
            true
        } else false
    }

    override fun evaluateSubmission(
        assignmentId: String,
        teacherId: String,
        isApproved: Boolean,
        mistakes: List<MistakeRecord>,
        feedback: String,
        performingUser: User?
    ): Boolean {
        val target = getAssignmentById(assignmentId) ?: return false

        checkTeacherOrAdminAuthorization(performingUser, target.studentId)

        val teacherName = performingUser?.name ?: "Teacher"
        val newStatus = if (isApproved) AssignmentStatus.APPROVED else AssignmentStatus.REVISION_REQUESTED

        val review = TeacherReview(
            id = "rev_${UUID.randomUUID().toString().take(6)}",
            logId = assignmentId,
            teacherId = teacherId,
            teacherName = teacherName,
            rating = if (isApproved) 5 else 3,
            feedback = feedback,
            reviewedAt = System.currentTimeMillis()
        )

        val updated = target.copy(
            status = newStatus,
            reviewedTimestamp = System.currentTimeMillis(),
            mistakes = mistakes,
            teacherReviewNotes = feedback,
            teacherReview = review
        )

        val currentList = _assignments.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == assignmentId }
        return if (index != -1) {
            currentList[index] = updated
            _assignments.value = currentList
            true
        } else false
    }

    override fun getFilteredAssignmentsForTeacher(
        teacherId: String,
        filter: TeacherAssignmentFilter
    ): Flow<List<TeacherAssignment>> {
        return getAssignmentsForTeacher(teacherId).map { list ->
            when (filter) {
                TeacherAssignmentFilter.PENDING_SUBMISSIONS -> list.filter {
                    it.status == AssignmentStatus.SUBMITTED || it.status == AssignmentStatus.UNDER_REVIEW
                }
                TeacherAssignmentFilter.OVERDUE -> list.filter {
                    it.isOverdue
                }
                TeacherAssignmentFilter.REVISION_REQUIRED -> list.filter {
                    it.status == AssignmentStatus.REVISION_REQUESTED
                }
                TeacherAssignmentFilter.RECENTLY_COMPLETED -> list.filter {
                    it.status == AssignmentStatus.APPROVED
                }
                TeacherAssignmentFilter.ALL -> list
            }
        }
    }

    override fun getVerifiedMemorizationAyahsCount(studentId: String): Int {
        val approvedAssignments = _assignments.value.filter {
            it.studentId == studentId && it.status == AssignmentStatus.APPROVED
        }
        val passedLogs = _logs.value.filter {
            it.studentId == studentId && it.status == LogStatus.PASSED
        }

        val assignmentAyahs = approvedAssignments.sumOf { it.totalAyahsCount }
        val logAyahs = passedLogs.sumOf { it.totalAyahsCount }
        return (assignmentAyahs + logAyahs).coerceAtLeast(0)
    }

    override fun getReportedCompletionAyahsCount(studentId: String): Int {
        val reportedAssignments = _assignments.value.filter {
            it.studentId == studentId && (it.status == AssignmentStatus.SUBMITTED ||
                    it.status == AssignmentStatus.UNDER_REVIEW ||
                    it.status == AssignmentStatus.APPROVED ||
                    it.status == AssignmentStatus.REVISION_REQUESTED)
        }
        val reportedLogs = _logs.value.filter { it.studentId == studentId }

        val assignmentAyahs = reportedAssignments.sumOf { it.totalAyahsCount }
        val logAyahs = reportedLogs.sumOf { it.totalAyahsCount }
        return (assignmentAyahs + logAyahs).coerceAtLeast(0)
    }

    override fun getPracticeReadingAyahsCount(studentId: String): Int {
        return _practiceReadingAyahsMap.value[studentId] ?: 120
    }

    override fun isLessonUnlocked(
        studentId: String,
        requiredSurah: Int,
        requiredStartAyah: Int,
        requiredEndAyah: Int
    ): Boolean {
        val verifiedAssignment = _assignments.value.any {
            it.studentId == studentId &&
                    it.status == AssignmentStatus.APPROVED &&
                    it.surahNumber == requiredSurah &&
                    it.startAyah <= requiredStartAyah &&
                    it.endAyah >= requiredEndAyah
        }
        val verifiedLog = _logs.value.any {
            it.studentId == studentId &&
                    it.status == LogStatus.PASSED &&
                    it.surahNumber == requiredSurah &&
                    it.startAyah <= requiredStartAyah &&
                    it.endAyah >= requiredEndAyah
        }
        return verifiedAssignment || verifiedLog
    }
}
