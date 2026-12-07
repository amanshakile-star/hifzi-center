package com.example.myapplication.data.repository

import com.example.myapplication.data.database.HafziDatabase
import com.example.myapplication.data.database.entity.AssignmentEntity
import com.example.myapplication.data.database.entity.AuditLogEntity
import com.example.myapplication.data.database.entity.HifzLogEntity
import com.example.myapplication.data.database.entity.MistakeRecordEntity
import com.example.myapplication.data.database.entity.RevisionScheduleEntity
import com.example.myapplication.data.database.entity.SubmissionEntity
import com.example.myapplication.data.database.entity.TeacherReviewEntity
import com.example.myapplication.data.database.entity.VerifiedProgressEntity
import com.example.myapplication.data.model.AssignmentAttempt
import com.example.myapplication.data.model.AssignmentStatus
import com.example.myapplication.data.model.HifzGrade
import com.example.myapplication.data.model.HifzLog
import com.example.myapplication.data.model.LogStatus
import com.example.myapplication.data.model.LogType
import com.example.myapplication.data.model.MistakeCategory
import com.example.myapplication.data.model.MistakeRecord
import com.example.myapplication.data.model.MistakeSeverity
import com.example.myapplication.data.model.Portion
import com.example.myapplication.data.model.RevisionSchedule
import com.example.myapplication.data.model.TeacherAssignment
import com.example.myapplication.data.model.TeacherAssignmentFilter
import com.example.myapplication.data.model.TeacherReview
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.source.MockData
import kotlinx.coroutines.CoroutineScope
import android.content.Context
import com.example.myapplication.data.database.entity.SyncQueueEntity
import com.example.myapplication.data.remote.dto.toAssignmentDto
import com.example.myapplication.data.remote.dto.toAuditLogDto
import com.example.myapplication.data.remote.dto.toDeterministicUuid
import com.example.myapplication.data.remote.dto.toMistakeRecordDto
import com.example.myapplication.data.remote.dto.toSubmissionDto
import com.example.myapplication.data.remote.dto.toTeacherReviewDto
import com.example.myapplication.data.remote.dto.toVerifiedProgressDto
import com.example.myapplication.data.sync.HafziSyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

import com.example.myapplication.data.remote.ApproveSubmissionParams
import com.example.myapplication.data.remote.CloudHafziRepository

class DatabaseHifzRepository @JvmOverloads constructor(
    private val database: HafziDatabase,
    private val userRepository: UserRepository? = null,
    private val authRepository: AuthRepository? = null,
    private val cloudHafziRepository: CloudHafziRepository = CloudHafziRepository(),
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO),
    private val context: Context? = null
) : HifzRepository {

    private val assignmentDao = database.assignmentDao()
    private val submissionDao = database.submissionDao()
    private val teacherReviewDao = database.teacherReviewDao()
    private val mistakeRecordDao = database.mistakeRecordDao()
    private val verifiedProgressDao = database.verifiedProgressDao()
    private val auditLogDao = database.auditLogDao()
    private val hifzLogDao = database.hifzLogDao()
    private val revisionScheduleDao = database.revisionScheduleDao()
    private val syncQueueDao = database.syncQueueDao()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    // Practice reading ayahs map
    private val _practiceReadingAyahsMap = MutableStateFlow<Map<String, Int>>(
        mapOf("user_student_1" to 120, "user_student_2" to 300)
    )

    override val logs: StateFlow<List<HifzLog>> = hifzLogDao.getAllLogs().map { list ->
        list.map { mapEntityToLog(it) }
    }.stateIn(scope, SharingStarted.Eagerly, MockData.hifzLogsList)

    override val schedules: StateFlow<List<RevisionSchedule>> = revisionScheduleDao.getAllSchedules().map { list ->
        list.map { mapEntityToSchedule(it) }
    }.stateIn(scope, SharingStarted.Eagerly, MockData.revisionSchedulesList)

    override val assignments: StateFlow<List<TeacherAssignment>> = assignmentDao.getAllAssignments().map { list ->
        list.map { mapEntityToAssignment(it) }
    }.stateIn(scope, SharingStarted.Eagerly, MockData.teacherAssignmentsList)

    private fun checkTeacherOrAdminAuthorization(performingUser: User?, studentId: String) {
        if (performingUser == null) {
            throw SecurityException("Authentication required")
        }
        if (performingUser.requiresPasswordChange) {
            throw SecurityException("User must change default password before performing operations")
        }
        if (performingUser.isAdmin) return

        val targetStudent = userRepository?.getUserById(studentId)
            ?: MockData.usersList.find { it.id == studentId }

        val assignedTeacherId = targetStudent?.assignedTeacherId
        val isAssigned = performingUser.isTeacher &&
                (performingUser.id == assignedTeacherId ||
                 performingUser.studentIds.contains(studentId) ||
                 (assignedTeacherId != null && toDeterministicUuid(performingUser.id) == toDeterministicUuid(assignedTeacherId)) ||
                 performingUser.studentIds.map { toDeterministicUuid(it) }.contains(toDeterministicUuid(studentId)))

        if (!isAssigned) {
            throw SecurityException("Unauthorized: Only the assigned teacher or Admin can perform this action for student $studentId")
        }
    }

    override fun getAllLogs(): Flow<List<HifzLog>> {
        return hifzLogDao.getAllLogs().map { list -> list.map { mapEntityToLog(it) } }
    }

    override fun getLogsForStudent(studentId: String): Flow<List<HifzLog>> {
        return hifzLogDao.getLogsForStudent(studentId).map { list -> list.map { mapEntityToLog(it) } }
    }

    override fun getLogsForTeacher(teacherId: String): Flow<List<HifzLog>> {
        return hifzLogDao.getLogsForTeacher(teacherId).map { list -> list.map { mapEntityToLog(it) } }
    }

    override fun getLogById(id: String): HifzLog? {
        return runBlocking(Dispatchers.IO) {
            val entity = hifzLogDao.getLogById(id) ?: return@runBlocking null
            mapEntityToLog(entity)
        }
    }

    override fun addLog(log: HifzLog): HifzLog {
        runBlocking(Dispatchers.IO) {
            val entity = HifzLogEntity(
                id = log.id,
                studentId = log.studentId,
                studentName = log.studentName,
                teacherId = log.teacherId,
                date = log.date,
                logType = log.logType.name,
                surahNumber = log.surahNumber,
                surahName = log.surahName,
                startAyah = log.startAyah,
                endAyah = log.endAyah,
                juzNumber = log.juzNumber,
                pageNumber = log.pageNumber,
                status = log.status.name,
                grade = log.grade.name,
                audioRecordingPath = log.audioRecordingPath,
                notes = log.notes
            )
            hifzLogDao.insertLog(entity)

            // Save mistakes
            log.mistakes.forEach { mstk ->
                mistakeRecordDao.insertMistake(
                    MistakeRecordEntity(
                        id = mstk.id,
                        logId = log.id,
                        surahNumber = mstk.surahNumber,
                        ayahNumber = mstk.ayahNumber,
                        category = mstk.category.name,
                        severity = mstk.severity.name,
                        note = mstk.note,
                        lineIndex = mstk.lineIndex,
                        audioTimestampMs = mstk.audioTimestampMs
                    )
                )
            }

            // Save teacher review if present
            if (log.teacherReview != null) {
                val rev = log.teacherReview!!
                teacherReviewDao.insertReview(
                    TeacherReviewEntity(
                        id = rev.id,
                        logId = log.id,
                        teacherId = rev.teacherId,
                        teacherName = rev.teacherName,
                        studentId = log.studentId,
                        rating = rev.rating,
                        grade = log.grade.name,
                        comments = rev.feedback,
                        timestamp = rev.reviewedAt,
                        audioFeedbackPath = rev.audioFeedbackPath
                    )
                )
            }

            // Audit Log
            auditLogDao.insertLog(
                AuditLogEntity(
                    id = "audit_log_${System.currentTimeMillis()}",
                    actorUserId = log.studentId,
                    action = "ADD_HIFZ_LOG",
                    targetUserId = log.studentId,
                    details = "Submitted ${log.logType.displayName} for Surah ${log.surahName} (${log.startAyah}-${log.endAyah})",
                    timestamp = System.currentTimeMillis()
                )
            )

            // Increment practice count
            val map = _practiceReadingAyahsMap.value.toMutableMap()
            map[log.studentId] = (map[log.studentId] ?: 0) + log.totalAyahsCount
            _practiceReadingAyahsMap.value = map
        }
        return log
    }

    override fun updateLog(log: HifzLog): Boolean {
        return runBlocking(Dispatchers.IO) {
            val entity = hifzLogDao.getLogById(log.id) ?: return@runBlocking false
            val updated = entity.copy(
                status = log.status.name,
                grade = log.grade.name,
                notes = log.notes
            )
            hifzLogDao.updateLog(updated)
            true
        }
    }

    override fun deleteLog(id: String): Boolean {
        return runBlocking(Dispatchers.IO) {
            val entity = hifzLogDao.getLogById(id) ?: return@runBlocking false
            hifzLogDao.deleteLog(entity.id)
            mistakeRecordDao.deleteMistakesForLog(id)
            true
        }
    }

    override fun addTeacherReview(logId: String, review: TeacherReview): Boolean {
        return runBlocking(Dispatchers.IO) {
            val logEntity = hifzLogDao.getLogById(logId) ?: return@runBlocking false
            val newStatus = if (review.rating >= 3) LogStatus.PASSED.name else LogStatus.NEEDS_REVISION.name

            hifzLogDao.updateLog(logEntity.copy(status = newStatus))

            teacherReviewDao.insertReview(
                TeacherReviewEntity(
                    id = review.id,
                    logId = logId,
                    teacherId = review.teacherId,
                    teacherName = review.teacherName,
                    studentId = logEntity.studentId,
                    rating = review.rating,
                    comments = review.feedback,
                    timestamp = review.reviewedAt,
                    audioFeedbackPath = review.audioFeedbackPath
                )
            )

            auditLogDao.insertLog(
                AuditLogEntity(
                    id = "audit_review_${System.currentTimeMillis()}",
                    actorUserId = review.teacherId,
                    action = "ADD_TEACHER_REVIEW",
                    targetUserId = logEntity.studentId,
                    details = "Reviewed log $logId with rating ${review.rating}",
                    timestamp = System.currentTimeMillis()
                )
            )

            true
        }
    }

    override fun updateLogWithReview(
        logId: String,
        status: LogStatus,
        grade: HifzGrade,
        mistakes: List<MistakeRecord>,
        review: TeacherReview
    ): Boolean {
        return runBlocking(Dispatchers.IO) {
            val logEntity = hifzLogDao.getLogById(logId) ?: return@runBlocking false

            hifzLogDao.updateLog(
                logEntity.copy(
                    status = status.name,
                    grade = grade.name
                )
            )

            // Replace mistakes
            mistakeRecordDao.deleteMistakesForLog(logId)
            mistakes.forEach { mstk ->
                mistakeRecordDao.insertMistake(
                    MistakeRecordEntity(
                        id = mstk.id,
                        logId = logId,
                        surahNumber = mstk.surahNumber,
                        ayahNumber = mstk.ayahNumber,
                        category = mstk.category.name,
                        severity = mstk.severity.name,
                        note = mstk.note,
                        lineIndex = mstk.lineIndex,
                        audioTimestampMs = mstk.audioTimestampMs
                    )
                )
            }

            // Insert Review
            teacherReviewDao.insertReview(
                TeacherReviewEntity(
                    id = review.id,
                    logId = logId,
                    teacherId = review.teacherId,
                    teacherName = review.teacherName,
                    studentId = logEntity.studentId,
                    rating = review.rating,
                    grade = grade.name,
                    comments = review.feedback,
                    timestamp = review.reviewedAt,
                    audioFeedbackPath = review.audioFeedbackPath
                )
            )

            auditLogDao.insertLog(
                AuditLogEntity(
                    id = "audit_log_review_${System.currentTimeMillis()}",
                    actorUserId = review.teacherId,
                    action = "REVIEW_LOG",
                    targetUserId = logEntity.studentId,
                    details = "Evaluated log $logId with status ${status.displayName} and grade ${grade.displayName}",
                    timestamp = System.currentTimeMillis()
                )
            )

            true
        }
    }

    override fun getMistakeStatsForStudent(studentId: String): Map<MistakeCategory, Int> {
        return runBlocking(Dispatchers.IO) {
            val logsList = hifzLogDao.getLogsListForStudent(studentId)
            val assignList = assignmentDao.getAssignmentsListForStudent(studentId)

            val counts = mutableMapOf<MistakeCategory, Int>()
            MistakeCategory.entries.forEach { counts[it] = 0 }

            logsList.forEach { log ->
                val mistakes = mistakeRecordDao.getMistakesForLog(log.id)
                mistakes.forEach { mstk ->
                    val cat = try { MistakeCategory.valueOf(mstk.category) } catch (_: Exception) { MistakeCategory.OMISSION }
                    counts[cat] = (counts[cat] ?: 0) + 1
                }
            }

            assignList.forEach { assign ->
                val mistakes = mistakeRecordDao.getMistakesForAssignment(assign.id)
                mistakes.forEach { mstk ->
                    val cat = try { MistakeCategory.valueOf(mstk.category) } catch (_: Exception) { MistakeCategory.OMISSION }
                    counts[cat] = (counts[cat] ?: 0) + 1
                }
            }

            counts
        }
    }

    override fun getRevisionSchedule(studentId: String): Flow<RevisionSchedule?> {
        return revisionScheduleDao.getScheduleForStudent(studentId).map { entity ->
            if (entity != null) mapEntityToSchedule(entity) else null
        }
    }

    override fun getAllRevisionSchedules(): Flow<List<RevisionSchedule>> {
        return revisionScheduleDao.getAllSchedules().map { list -> list.map { mapEntityToSchedule(it) } }
    }

    override fun updateRevisionSchedule(schedule: RevisionSchedule): Boolean {
        return runBlocking(Dispatchers.IO) {
            val entity = RevisionScheduleEntity(
                id = schedule.id,
                studentId = schedule.studentId,
                studentName = schedule.studentName,
                scheduleDate = schedule.scheduleDate,
                sabaqSurahNumber = schedule.sabaqTarget.surahNumber,
                sabaqSurahName = schedule.sabaqTarget.surahName,
                sabaqStartAyah = schedule.sabaqTarget.startAyah,
                sabaqEndAyah = schedule.sabaqTarget.endAyah,
                sabaqJuz = schedule.sabaqTarget.juzNumber,
                sabqiSurahNumber = schedule.sabqiTarget.surahNumber,
                sabqiSurahName = schedule.sabqiTarget.surahName,
                sabqiStartAyah = schedule.sabqiTarget.startAyah,
                sabqiEndAyah = schedule.sabqiTarget.endAyah,
                sabqiJuz = schedule.sabqiTarget.juzNumber,
                manzilSurahNumber = schedule.manzilTarget.surahNumber,
                manzilSurahName = schedule.manzilTarget.surahName,
                manzilStartAyah = schedule.manzilTarget.startAyah,
                manzilEndAyah = schedule.manzilTarget.endAyah,
                manzilJuz = schedule.manzilTarget.juzNumber,
                isCompleted = schedule.isCompleted,
                notes = schedule.notes
            )
            revisionScheduleDao.insertSchedule(entity)

            auditLogDao.insertLog(
                AuditLogEntity(
                    id = "audit_sched_${System.currentTimeMillis()}",
                    actorUserId = schedule.studentId,
                    action = "UPDATE_REVISION_SCHEDULE",
                    targetUserId = schedule.studentId,
                    details = "Updated revision schedule for ${schedule.studentName}",
                    timestamp = System.currentTimeMillis()
                )
            )

            true
        }
    }

    // --- TEACHER ASSIGNMENTS IMPLEMENTATION ---

    override fun getAllAssignments(): Flow<List<TeacherAssignment>> {
        return assignmentDao.getAllAssignments().map { list -> list.map { mapEntityToAssignment(it) } }
    }

    override fun getAssignmentsForStudent(studentId: String): Flow<List<TeacherAssignment>> {
        scope.launch(Dispatchers.IO) {
            runCatching {
                cloudHafziRepository.fetchAssignmentsForStudent(studentId, database)
                cloudHafziRepository.fetchVerifiedProgressForStudent(studentId, database)
            }
        }
        return assignmentDao.getAssignmentsForStudent(studentId).map { list -> list.map { mapEntityToAssignment(it) } }
    }

    override fun getAssignmentsForTeacher(teacherId: String): Flow<List<TeacherAssignment>> {
        scope.launch(Dispatchers.IO) {
            runCatching {
                cloudHafziRepository.fetchAssignmentsForTeacher(teacherId, database)
                cloudHafziRepository.fetchSubmissionsForTeacher(teacherId, database)
            }
        }
        return assignmentDao.getAllAssignments().map { list ->
            list.map { mapEntityToAssignment(it) }.filter { assign ->
                assign.teacherId == teacherId ||
                        userRepository?.getUserById(teacherId)?.isAdmin == true ||
                        MockData.teacherManager.id == teacherId ||
                        (userRepository?.getUserById(teacherId)?.studentIds?.contains(assign.studentId) == true)
            }
        }
    }

    override fun getAssignmentById(id: String): TeacherAssignment? {
        return runBlocking(Dispatchers.IO) {
            val entity = assignmentDao.getAssignmentById(id) ?: return@runBlocking null
            mapEntityToAssignment(entity)
        }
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
        val actor = performingUser ?: authRepository?.currentUser
            ?: throw SecurityException("Authentication required")

        return runBlocking(Dispatchers.IO) {
            val createdList = mutableListOf<TeacherAssignment>()

            for (studentId in studentIds) {
                checkTeacherOrAdminAuthorization(actor, studentId)

                val id = "assign_${UUID.randomUUID().toString().take(8)}"
                val entity = AssignmentEntity(
                    id = id,
                    studentId = studentId,
                    teacherId = teacherId,
                    surahNumber = surahNumber,
                    surahName = surahName,
                    startAyah = startAyah,
                    endAyah = endAyah,
                    logType = logType.name,
                    createdTimestamp = System.currentTimeMillis(),
                    dueDateTimestamp = dueDateTimestamp,
                    status = AssignmentStatus.ASSIGNED.name,
                    notes = notes
                )

                assignmentDao.insertAssignment(entity)

                val assignDto = entity.toAssignmentDto()
                syncQueueDao.insertSyncItem(
                    SyncQueueEntity(
                        id = "sync_assign_${entity.id}",
                        entityType = "assignments",
                        entityId = entity.id,
                        operation = "INSERT",
                        payloadJson = json.encodeToString(assignDto)
                    )
                )

                auditLogDao.insertLog(
                    AuditLogEntity(
                        id = "audit_create_assign_${System.currentTimeMillis()}",
                        actorUserId = actor.id,
                        action = "CREATE_ASSIGNMENT",
                        targetUserId = studentId,
                        details = "Created assignment $id for Surah $surahName ($startAyah-$endAyah)",
                        timestamp = System.currentTimeMillis()
                    )
                )

                createdList.add(mapEntityToAssignment(entity))
            }

            context?.let { ctx ->
                runCatching { HafziSyncWorker.syncNow(ctx) }
            }

            createdList
        }
    }

    override fun submitAssignment(
        assignmentId: String,
        studentId: String,
        audioRecordingPath: String?,
        notes: String,
        performingUser: User?
    ): Boolean {
        val actor = performingUser ?: authRepository?.currentUser
            ?: throw SecurityException("Authentication required")

        if (actor.requiresPasswordChange) {
            throw SecurityException("User must change default password before performing operations")
        }

        return runBlocking(Dispatchers.IO) {
            if (actor.isStudent && actor.id != studentId && toDeterministicUuid(actor.id) != toDeterministicUuid(studentId)) {
                throw SecurityException("Unauthorized: Student ${actor.id} cannot submit assignment for student $studentId")
            }

            val targetEntity = assignmentDao.getAssignmentById(assignmentId) ?: return@runBlocking false
            if (targetEntity.studentId != studentId && toDeterministicUuid(targetEntity.studentId) != toDeterministicUuid(studentId)) {
                throw SecurityException("Assignment does not belong to student $studentId")
            }

            val isTeacherAssigned = actor.id == targetEntity.teacherId ||
                    toDeterministicUuid(actor.id) == toDeterministicUuid(targetEntity.teacherId) ||
                    actor.studentIds.contains(studentId) ||
                    actor.studentIds.map { toDeterministicUuid(it) }.contains(toDeterministicUuid(studentId))

            if (actor.isTeacher && !actor.isAdmin && !isTeacherAssigned) {
                throw SecurityException("Unauthorized: Teacher ${actor.id} is not assigned to student $studentId")
            }

            val currentStatus = try {
                AssignmentStatus.valueOf(targetEntity.status)
            } catch (_: Exception) {
                AssignmentStatus.ASSIGNED
            }

            if (currentStatus == AssignmentStatus.SUBMITTED || currentStatus == AssignmentStatus.UNDER_REVIEW || currentStatus == AssignmentStatus.APPROVED || currentStatus == AssignmentStatus.TEACHER_VERIFIED) {
                return@runBlocking false
            }

            val previousSubmissions = submissionDao.getSubmissionsForAssignment(assignmentId)
            val attemptNumber = previousSubmissions.size + 1

            val submissionEntity = SubmissionEntity(
                id = "sub_${UUID.randomUUID().toString().take(8)}",
                assignmentId = assignmentId,
                studentId = studentId,
                teacherId = targetEntity.teacherId,
                surahNumber = targetEntity.surahNumber,
                surahName = targetEntity.surahName,
                startAyah = targetEntity.startAyah,
                endAyah = targetEntity.endAyah,
                logType = targetEntity.logType,
                submissionTimestamp = System.currentTimeMillis(),
                audioPath = audioRecordingPath ?: targetEntity.audioRecordingPath,
                status = AssignmentStatus.SUBMITTED.name,
                attemptNumber = attemptNumber,
                studentNotes = notes,
                reviewedTimestamp = targetEntity.reviewedTimestamp,
                feedback = targetEntity.teacherReviewNotes
            )
            submissionDao.insertSubmission(submissionEntity)

            val updatedAssignment = targetEntity.copy(
                status = AssignmentStatus.SUBMITTED.name,
                submissionTimestamp = System.currentTimeMillis(),
                audioRecordingPath = audioRecordingPath ?: targetEntity.audioRecordingPath,
                studentNotes = notes
            )
            assignmentDao.updateAssignment(updatedAssignment)

            val submissionDto = submissionEntity.toSubmissionDto()
            val assignmentDto = updatedAssignment.toAssignmentDto()

            syncQueueDao.insertSyncItem(
                SyncQueueEntity(
                    id = "sync_sub_${submissionEntity.id}",
                    entityType = "submissions",
                    entityId = submissionEntity.id,
                    operation = "INSERT",
                    payloadJson = json.encodeToString(submissionDto)
                )
            )
            syncQueueDao.insertSyncItem(
                SyncQueueEntity(
                    id = "sync_assign_sub_${updatedAssignment.id}",
                    entityType = "assignments",
                    entityId = updatedAssignment.id,
                    operation = "UPDATE",
                    payloadJson = json.encodeToString(assignmentDto)
                )
            )

            auditLogDao.insertLog(
                AuditLogEntity(
                    id = "audit_sub_${System.currentTimeMillis()}",
                    actorUserId = actor.id,
                    action = "SUBMIT_ASSIGNMENT",
                    targetUserId = studentId,
                    details = "User ${actor.id} submitted claim for assignment $assignmentId (Attempt $attemptNumber)",
                    timestamp = System.currentTimeMillis()
                )
            )

            context?.let { ctx ->
                runCatching { HafziSyncWorker.syncNow(ctx) }
            }

            true
        }
    }

    override fun evaluateSubmission(
        assignmentId: String,
        teacherId: String,
        isApproved: Boolean,
        mistakes: List<MistakeRecord>,
        feedback: String,
        performingUser: User?
    ): Boolean {
        val actor = performingUser ?: authRepository?.currentUser
            ?: throw SecurityException("Authentication required")

        return runBlocking(Dispatchers.IO) {
            val targetEntity = assignmentDao.getAssignmentById(assignmentId) ?: return@runBlocking false

            checkTeacherOrAdminAuthorization(actor, targetEntity.studentId)

            val newStatus = if (isApproved) AssignmentStatus.APPROVED else AssignmentStatus.REVISION_REQUESTED
            val teacherName = actor.name.ifBlank { "Teacher" }
            val now = System.currentTimeMillis()

            // Update latest submission for this assignment with evaluation feedback
            val latestSub = submissionDao.getSubmissionsForAssignment(assignmentId).lastOrNull()
            if (latestSub != null) {
                val updatedSub = latestSub.copy(
                    status = newStatus.name,
                    reviewedTimestamp = now,
                    feedback = feedback
                )
                submissionDao.updateSubmission(updatedSub)
                syncQueueDao.insertSyncItem(
                    SyncQueueEntity(
                        id = "sync_sub_eval_${updatedSub.id}",
                        entityType = "submissions",
                        entityId = updatedSub.id,
                        operation = "UPDATE",
                        payloadJson = json.encodeToString(updatedSub.toSubmissionDto())
                    )
                )
            }

            // Insert Teacher Review Record
            val reviewEntity = TeacherReviewEntity(
                id = "rev_${UUID.randomUUID().toString().take(6)}",
                assignmentId = assignmentId,
                teacherId = teacherId,
                teacherName = teacherName,
                studentId = targetEntity.studentId,
                rating = if (isApproved) 5 else 3,
                comments = feedback,
                timestamp = now
            )
            teacherReviewDao.insertReview(reviewEntity)

            syncQueueDao.insertSyncItem(
                SyncQueueEntity(
                    id = "sync_rev_${reviewEntity.id}",
                    entityType = "teacher_reviews",
                    entityId = reviewEntity.id,
                    operation = "INSERT",
                    payloadJson = json.encodeToString(reviewEntity.toTeacherReviewDto())
                )
            )

            // Save mistakes
            mistakeRecordDao.deleteMistakesForAssignment(assignmentId)
            mistakes.forEach { mstk ->
                val mstkEntity = MistakeRecordEntity(
                    id = mstk.id,
                    reviewId = reviewEntity.id,
                    assignmentId = assignmentId,
                    surahNumber = targetEntity.surahNumber,
                    ayahNumber = mstk.ayahNumber,
                    category = mstk.category.name,
                    severity = mstk.severity.name,
                    note = mstk.note,
                    lineIndex = mstk.lineIndex,
                    audioTimestampMs = mstk.audioTimestampMs
                )
                mistakeRecordDao.insertMistake(mstkEntity)
                syncQueueDao.insertSyncItem(
                    SyncQueueEntity(
                        id = "sync_mstk_${mstkEntity.id}",
                        entityType = "mistake_records",
                        entityId = mstkEntity.id,
                        operation = "INSERT",
                        payloadJson = json.encodeToString(mstkEntity.toMistakeRecordDto())
                    )
                )
            }

            if (isApproved) {
                // Atomically create/update VerifiedProgressEntity locally
                val verEntity = VerifiedProgressEntity(
                    id = "ver_${targetEntity.studentId}_${targetEntity.surahNumber}_${targetEntity.startAyah}_${targetEntity.endAyah}",
                    studentId = targetEntity.studentId,
                    surahNumber = targetEntity.surahNumber,
                    startAyah = targetEntity.startAyah,
                    endAyah = targetEntity.endAyah,
                    verifiedTimestamp = now,
                    verifiedByTeacherId = teacherId
                )
                verifiedProgressDao.insertVerifiedProgress(verEntity)
                syncQueueDao.insertSyncItem(
                    SyncQueueEntity(
                        id = "sync_ver_${verEntity.id}",
                        entityType = "verified_progress",
                        entityId = verEntity.id,
                        operation = "INSERT",
                        payloadJson = json.encodeToString(verEntity.toVerifiedProgressDto())
                    )
                )

                // Enqueue RPC procedure approve_submission_and_verify
                val mistakesDtoJson = json.encodeToString(mistakes.map { it.toMistakeRecordDto() })
                val subId = latestSub?.id ?: assignmentId
                val rpcParams = ApproveSubmissionParams(
                    submissionId = subId,
                    rating = 5,
                    grade = "GOOD",
                    comments = feedback,
                    mistakesJson = mistakesDtoJson,
                    assignmentId = assignmentId,
                    teacherId = teacherId,
                    feedback = feedback
                )
                syncQueueDao.insertSyncItem(
                    SyncQueueEntity(
                        id = "sync_rpc_$subId",
                        entityType = "rpc",
                        entityId = subId,
                        operation = "APPROVE_RPC",
                        payloadJson = json.encodeToString(rpcParams)
                    )
                )
            }

            // Update assignment status
            val updated = targetEntity.copy(
                status = newStatus.name,
                reviewedTimestamp = now,
                teacherReviewNotes = feedback
            )
            assignmentDao.updateAssignment(updated)
            syncQueueDao.insertSyncItem(
                SyncQueueEntity(
                    id = "sync_assign_eval_${updated.id}",
                    entityType = "assignments",
                    entityId = updated.id,
                    operation = "UPDATE",
                    payloadJson = json.encodeToString(updated.toAssignmentDto())
                )
            )

            auditLogDao.insertLog(
                AuditLogEntity(
                    id = "audit_eval_${System.currentTimeMillis()}",
                    actorUserId = teacherId,
                    action = if (isApproved) "APPROVE_MEMORIZATION" else "REQUEST_REVISION",
                    targetUserId = targetEntity.studentId,
                    details = "Teacher $teacherId evaluated assignment $assignmentId as ${newStatus.displayName}",
                    timestamp = now
                )
            )

            context?.let { ctx ->
                runCatching { HafziSyncWorker.syncNow(ctx) }
            }

            true
        }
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
                    it.status == AssignmentStatus.APPROVED || it.status == AssignmentStatus.TEACHER_VERIFIED
                }
                TeacherAssignmentFilter.ALL -> list
            }
        }
    }

    override fun getVerifiedMemorizationAyahsCount(studentId: String): Int {
        return runBlocking(Dispatchers.IO) {
            val verifiedProgressList = verifiedProgressDao.getVerifiedProgressListForStudent(studentId)
            var countFromProgress = verifiedProgressList.sumOf { (it.endAyah - it.startAyah + 1).coerceAtLeast(1) }

            val approvedAssignments = assignmentDao.getAssignmentsListForStudent(studentId).filter {
                it.status == AssignmentStatus.APPROVED.name || it.status == AssignmentStatus.TEACHER_VERIFIED.name
            }
            val passedLogs = hifzLogDao.getLogsListForStudent(studentId).filter {
                it.status == LogStatus.PASSED.name
            }

            val assignAyahs = approvedAssignments.sumOf { (it.endAyah - it.startAyah + 1).coerceAtLeast(1) }
            val logAyahs = passedLogs.sumOf { (it.endAyah - it.startAyah + 1).coerceAtLeast(1) }

            maxOf(countFromProgress, assignAyahs + logAyahs)
        }
    }

    override fun getReportedCompletionAyahsCount(studentId: String): Int {
        return runBlocking(Dispatchers.IO) {
            val reportedAssignments = assignmentDao.getAssignmentsListForStudent(studentId).filter {
                it.status == AssignmentStatus.SUBMITTED.name ||
                        it.status == AssignmentStatus.UNDER_REVIEW.name ||
                        it.status == AssignmentStatus.APPROVED.name ||
                        it.status == AssignmentStatus.TEACHER_VERIFIED.name ||
                        it.status == AssignmentStatus.REVISION_REQUESTED.name
            }
            val reportedLogs = hifzLogDao.getLogsListForStudent(studentId)

            val assignAyahs = reportedAssignments.sumOf { (it.endAyah - it.startAyah + 1).coerceAtLeast(1) }
            val logAyahs = reportedLogs.sumOf { (it.endAyah - it.startAyah + 1).coerceAtLeast(1) }
            assignAyahs + logAyahs
        }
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
        return runBlocking(Dispatchers.IO) {
            val verifiedPortion = verifiedProgressDao.getVerifiedPortion(
                studentId, requiredSurah, requiredStartAyah, requiredEndAyah
            )
            if (verifiedPortion != null) return@runBlocking true

            val verifiedAssignment = assignmentDao.getAssignmentsListForStudent(studentId).any {
                (it.status == AssignmentStatus.APPROVED.name || it.status == AssignmentStatus.TEACHER_VERIFIED.name) &&
                        it.surahNumber == requiredSurah &&
                        it.startAyah <= requiredStartAyah &&
                        it.endAyah >= requiredEndAyah
            }
            if (verifiedAssignment) return@runBlocking true

            val verifiedLog = hifzLogDao.getLogsListForStudent(studentId).any {
                it.status == LogStatus.PASSED.name &&
                        it.surahNumber == requiredSurah &&
                        it.startAyah <= requiredStartAyah &&
                        it.endAyah >= requiredEndAyah
            }
            verifiedLog
        }
    }

    // --- ENTITY MAPPING HELPERS ---

    private fun mapEntityToAssignment(entity: AssignmentEntity): TeacherAssignment {
        val status = try { AssignmentStatus.valueOf(entity.status) } catch (_: Exception) { AssignmentStatus.ASSIGNED }
        val logType = try { LogType.valueOf(entity.logType) } catch (_: Exception) { LogType.SABAQ }

        val mistakesList = runBlocking(Dispatchers.IO) {
            mistakeRecordDao.getMistakesForAssignment(entity.id).map { mstk ->
                val cat = try { MistakeCategory.valueOf(mstk.category) } catch (_: Exception) { MistakeCategory.OMISSION }
                val sev = try { MistakeSeverity.valueOf(mstk.severity) } catch (_: Exception) { MistakeSeverity.MINOR }
                MistakeRecord(
                    id = mstk.id,
                    category = cat,
                    surahNumber = mstk.surahNumber,
                    ayahNumber = mstk.ayahNumber,
                    lineIndex = mstk.lineIndex,
                    audioTimestampMs = mstk.audioTimestampMs,
                    severity = sev,
                    note = mstk.note
                )
            }
        }

        val reviewEntity = runBlocking(Dispatchers.IO) {
            teacherReviewDao.getReviewByAssignmentId(entity.id)
        }

        val teacherReview = reviewEntity?.let {
            TeacherReview(
                id = it.id,
                logId = entity.id,
                teacherId = it.teacherId,
                teacherName = it.teacherName,
                rating = it.rating,
                feedback = it.comments,
                audioFeedbackPath = it.audioFeedbackPath,
                reviewedAt = it.timestamp
            )
        }

        val attemptsList = runBlocking(Dispatchers.IO) {
            submissionDao.getSubmissionsForAssignment(entity.id).map { sub ->
                val subStatus = try { AssignmentStatus.valueOf(sub.status) } catch (_: Exception) { AssignmentStatus.SUBMITTED }
                AssignmentAttempt(
                    attemptNumber = sub.attemptNumber,
                    submissionTimestamp = sub.submissionTimestamp,
                    audioRecordingPath = sub.audioPath,
                    studentNotes = sub.studentNotes,
                    reviewedTimestamp = sub.reviewedTimestamp,
                    teacherId = sub.teacherId,
                    status = subStatus,
                    mistakes = mistakesList,
                    feedback = sub.feedback
                )
            }
        }

        return TeacherAssignment(
            id = entity.id,
            studentId = entity.studentId,
            teacherId = entity.teacherId,
            surahNumber = entity.surahNumber,
            surahName = entity.surahName,
            startAyah = entity.startAyah,
            endAyah = entity.endAyah,
            logType = logType,
            createdTimestamp = entity.createdTimestamp,
            dueDateTimestamp = entity.dueDateTimestamp,
            status = status,
            notes = entity.notes,
            submissionTimestamp = entity.submissionTimestamp,
            audioRecordingPath = entity.audioRecordingPath,
            studentNotes = entity.studentNotes,
            reviewedTimestamp = entity.reviewedTimestamp,
            mistakes = mistakesList,
            teacherReviewNotes = entity.teacherReviewNotes,
            teacherReview = teacherReview,
            attemptsHistory = attemptsList
        )
    }

    private fun mapEntityToLog(entity: HifzLogEntity): HifzLog {
        val status = try { LogStatus.valueOf(entity.status) } catch (_: Exception) { LogStatus.PENDING_REVIEW }
        val grade = try { HifzGrade.valueOf(entity.grade) } catch (_: Exception) { HifzGrade.GOOD }
        val logType = try { LogType.valueOf(entity.logType) } catch (_: Exception) { LogType.SABAQ }

        val mistakesList = runBlocking(Dispatchers.IO) {
            mistakeRecordDao.getMistakesForLog(entity.id).map { mstk ->
                val cat = try { MistakeCategory.valueOf(mstk.category) } catch (_: Exception) { MistakeCategory.OMISSION }
                val sev = try { MistakeSeverity.valueOf(mstk.severity) } catch (_: Exception) { MistakeSeverity.MINOR }
                MistakeRecord(
                    id = mstk.id,
                    category = cat,
                    surahNumber = mstk.surahNumber,
                    ayahNumber = mstk.ayahNumber,
                    lineIndex = mstk.lineIndex,
                    audioTimestampMs = mstk.audioTimestampMs,
                    severity = sev,
                    note = mstk.note
                )
            }
        }

        val reviewEntity = runBlocking(Dispatchers.IO) {
            teacherReviewDao.getReviewByLogId(entity.id)
        }

        val teacherReview = reviewEntity?.let {
            TeacherReview(
                id = it.id,
                logId = entity.id,
                teacherId = it.teacherId,
                teacherName = it.teacherName,
                rating = it.rating,
                feedback = it.comments,
                audioFeedbackPath = it.audioFeedbackPath,
                reviewedAt = it.timestamp
            )
        }

        return HifzLog(
            id = entity.id,
            studentId = entity.studentId,
            studentName = entity.studentName,
            teacherId = entity.teacherId,
            date = entity.date,
            logType = logType,
            surahNumber = entity.surahNumber,
            surahName = entity.surahName,
            startAyah = entity.startAyah,
            endAyah = entity.endAyah,
            juzNumber = entity.juzNumber,
            pageNumber = entity.pageNumber,
            status = status,
            grade = grade,
            mistakes = mistakesList,
            teacherReview = teacherReview,
            audioRecordingPath = entity.audioRecordingPath,
            notes = entity.notes
        )
    }

    private fun mapEntityToSchedule(entity: RevisionScheduleEntity): RevisionSchedule {
        return RevisionSchedule(
            id = entity.id,
            studentId = entity.studentId,
            studentName = entity.studentName,
            scheduleDate = entity.scheduleDate,
            sabaqTarget = Portion(
                surahNumber = entity.sabaqSurahNumber,
                surahName = entity.sabaqSurahName,
                startAyah = entity.sabaqStartAyah,
                endAyah = entity.sabaqEndAyah,
                juzNumber = entity.sabaqJuz
            ),
            sabqiTarget = Portion(
                surahNumber = entity.sabqiSurahNumber,
                surahName = entity.sabqiSurahName,
                startAyah = entity.sabqiStartAyah,
                endAyah = entity.sabqiEndAyah,
                juzNumber = entity.sabqiJuz
            ),
            manzilTarget = Portion(
                surahNumber = entity.manzilSurahNumber,
                surahName = entity.manzilSurahName,
                startAyah = entity.manzilStartAyah,
                endAyah = entity.manzilEndAyah,
                juzNumber = entity.manzilJuz
            ),
            isCompleted = entity.isCompleted,
            notes = entity.notes
        )
    }
}
