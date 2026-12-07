package com.example.myapplication

import com.example.myapplication.auth.PasswordHasher
import com.example.myapplication.data.database.HafziDatabase
import com.example.myapplication.data.database.dao.AssignmentDao
import com.example.myapplication.data.database.dao.AuditLogDao
import com.example.myapplication.data.database.dao.HifzLogDao
import com.example.myapplication.data.database.dao.MistakeRecordDao
import com.example.myapplication.data.database.dao.RevisionScheduleDao
import com.example.myapplication.data.database.dao.StudentProfileDao
import com.example.myapplication.data.database.dao.SubmissionDao
import com.example.myapplication.data.database.dao.TeacherReviewDao
import com.example.myapplication.data.database.dao.UserDao
import com.example.myapplication.data.database.dao.VerifiedProgressDao
import com.example.myapplication.data.database.entity.AssignmentEntity
import com.example.myapplication.data.database.entity.AuditLogEntity
import com.example.myapplication.data.database.entity.HifzLogEntity
import com.example.myapplication.data.database.entity.MistakeRecordEntity
import com.example.myapplication.data.database.entity.RevisionScheduleEntity
import com.example.myapplication.data.database.entity.StudentProfileEntity
import com.example.myapplication.data.database.entity.SubmissionEntity
import com.example.myapplication.data.database.entity.TeacherReviewEntity
import com.example.myapplication.data.database.entity.UserEntity
import com.example.myapplication.data.database.entity.VerifiedProgressEntity
import com.example.myapplication.data.model.AssignmentStatus
import com.example.myapplication.data.model.LogType
import com.example.myapplication.data.model.MistakeCategory
import com.example.myapplication.data.model.MistakeRecord
import com.example.myapplication.data.model.MistakeSeverity
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.repository.AuthRepository
import com.example.myapplication.data.repository.DatabaseAuthRepository
import com.example.myapplication.data.repository.DatabaseHifzRepository
import com.example.myapplication.data.repository.DatabaseUserRepository
import com.example.myapplication.data.repository.HifzRepository
import com.example.myapplication.data.repository.UserRepository
import com.example.myapplication.data.source.MockData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

    class TestInMemoryDatabase : HafziDatabase() {
    override fun createInvalidationTracker(): androidx.room.InvalidationTracker {
        return object : androidx.room.InvalidationTracker(this@TestInMemoryDatabase, "users", "student_profiles", "assignments", "submissions", "teacher_reviews", "mistake_records", "verified_progress", "audit_logs", "hifz_logs", "revision_schedules") {}
    }
    override fun clearAllTables() {}
    private val usersMap = MutableStateFlow<Map<String, UserEntity>>(emptyMap())
    private val profilesMap = MutableStateFlow<Map<String, StudentProfileEntity>>(emptyMap())
    private val assignmentsMap = MutableStateFlow<Map<String, AssignmentEntity>>(emptyMap())
    private val submissionsMap = MutableStateFlow<Map<String, SubmissionEntity>>(emptyMap())
    private val reviewsMap = MutableStateFlow<Map<String, TeacherReviewEntity>>(emptyMap())
    private val mistakesMap = MutableStateFlow<Map<String, MistakeRecordEntity>>(emptyMap())
    private val verifiedProgressMap = MutableStateFlow<Map<String, VerifiedProgressEntity>>(emptyMap())
    private val auditLogsMap = MutableStateFlow<Map<String, AuditLogEntity>>(emptyMap())
    private val hifzLogsMap = MutableStateFlow<Map<String, HifzLogEntity>>(emptyMap())
    private val schedulesMap = MutableStateFlow<Map<String, RevisionScheduleEntity>>(emptyMap())

    private val _userDao = object : UserDao {
        override fun getAllUsers(): Flow<List<UserEntity>> = usersMap.map { it.values.toList() }
        override suspend fun getAllUsersList(): List<UserEntity> = usersMap.value.values.toList()
        override suspend fun getUserById(id: String): UserEntity? = usersMap.value[id]
        override suspend fun getUserByEmail(email: String): UserEntity? = usersMap.value.values.find { it.email.equals(email, ignoreCase = true) }
        override fun getUsersByRole(role: String): Flow<List<UserEntity>> = usersMap.map { map -> map.values.filter { it.role == role } }
        override fun getStudentsByTeacher(teacherId: String): Flow<List<UserEntity>> = usersMap.map { map -> map.values.filter { it.role == "STUDENT" && it.teacherId == teacherId } }
        override suspend fun getStudentsByTeacherList(teacherId: String): List<UserEntity> = usersMap.value.values.filter { it.role == "STUDENT" && it.teacherId == teacherId }
        override suspend fun insertUser(user: UserEntity) { usersMap.value = usersMap.value + (user.id to user) }
        override suspend fun insertUsers(users: List<UserEntity>) {
            val curr = usersMap.value.toMutableMap()
            users.forEach { curr[it.id] = it }
            usersMap.value = curr
        }
        override suspend fun updateUser(user: UserEntity) { usersMap.value = usersMap.value + (user.id to user) }
        override suspend fun getUserCount(): Int = usersMap.value.size
    }

    private val _studentProfileDao = object : StudentProfileDao {
        override suspend fun getProfileByUserId(userId: String): StudentProfileEntity? = profilesMap.value[userId]
        override fun getProfileFlowByUserId(userId: String): Flow<StudentProfileEntity?> = profilesMap.map { it[userId] }
        override suspend fun insertProfile(profile: StudentProfileEntity) { profilesMap.value = profilesMap.value + (profile.userId to profile) }
        override suspend fun insertProfiles(profiles: List<StudentProfileEntity>) {
            val curr = profilesMap.value.toMutableMap()
            profiles.forEach { curr[it.userId] = it }
            profilesMap.value = curr
        }
        override suspend fun updateProfile(profile: StudentProfileEntity) { profilesMap.value = profilesMap.value + (profile.userId to profile) }
    }

    private val _assignmentDao = object : AssignmentDao {
        override fun getAllAssignments(): Flow<List<AssignmentEntity>> = assignmentsMap.map { it.values.toList().sortedByDescending { a -> a.createdTimestamp } }
        override suspend fun getAllAssignmentsList(): List<AssignmentEntity> = assignmentsMap.value.values.toList().sortedByDescending { it.createdTimestamp }
        override suspend fun getAssignmentById(id: String): AssignmentEntity? = assignmentsMap.value[id]
        override fun getAssignmentsForStudent(studentId: String): Flow<List<AssignmentEntity>> = assignmentsMap.map { map -> map.values.filter { it.studentId == studentId }.sortedByDescending { it.createdTimestamp } }
        override suspend fun getAssignmentsListForStudent(studentId: String): List<AssignmentEntity> = assignmentsMap.value.values.filter { it.studentId == studentId }.sortedByDescending { it.createdTimestamp }
        override fun getAssignmentsForTeacher(teacherId: String): Flow<List<AssignmentEntity>> = assignmentsMap.map { map -> map.values.filter { it.teacherId == teacherId }.sortedByDescending { it.createdTimestamp } }
        override suspend fun insertAssignment(assignment: AssignmentEntity) { assignmentsMap.value = assignmentsMap.value + (assignment.id to assignment) }
        override suspend fun insertAssignments(assignments: List<AssignmentEntity>) {
            val curr = assignmentsMap.value.toMutableMap()
            assignments.forEach { curr[it.id] = it }
            assignmentsMap.value = curr
        }
        override suspend fun updateAssignment(assignment: AssignmentEntity) { assignmentsMap.value = assignmentsMap.value + (assignment.id to assignment) }
        override suspend fun deleteAssignment(id: String) { assignmentsMap.value = assignmentsMap.value - id }
    }

    private val _submissionDao = object : SubmissionDao {
        override fun getAllSubmissions(): Flow<List<SubmissionEntity>> = submissionsMap.map { it.values.toList().sortedByDescending { s -> s.submissionTimestamp } }
        override suspend fun getSubmissionById(id: String): SubmissionEntity? = submissionsMap.value[id]
        override suspend fun getSubmissionsForAssignment(assignmentId: String): List<SubmissionEntity> = submissionsMap.value.values.filter { it.assignmentId == assignmentId }.sortedBy { it.attemptNumber }
        override fun getSubmissionsForStudent(studentId: String): Flow<List<SubmissionEntity>> = submissionsMap.map { map -> map.values.filter { it.studentId == studentId }.sortedByDescending { it.submissionTimestamp } }
        override suspend fun insertSubmission(submission: SubmissionEntity) { submissionsMap.value = submissionsMap.value + (submission.id to submission) }
        override suspend fun updateSubmission(submission: SubmissionEntity) { submissionsMap.value = submissionsMap.value + (submission.id to submission) }
    }

    private val _teacherReviewDao = object : TeacherReviewDao {
        override suspend fun getReviewBySubmissionId(submissionId: String): TeacherReviewEntity? = reviewsMap.value.values.find { it.submissionId == submissionId }
        override suspend fun getReviewByAssignmentId(assignmentId: String): TeacherReviewEntity? = reviewsMap.value.values.find { it.assignmentId == assignmentId }
        override suspend fun getReviewByLogId(logId: String): TeacherReviewEntity? = reviewsMap.value.values.find { it.logId == logId }
        override fun getReviewsForStudent(studentId: String): Flow<List<TeacherReviewEntity>> = reviewsMap.map { map -> map.values.filter { it.studentId == studentId }.sortedByDescending { it.timestamp } }
        override suspend fun insertReview(review: TeacherReviewEntity) { reviewsMap.value = reviewsMap.value + (review.id to review) }
    }

    private val _mistakeRecordDao = object : MistakeRecordDao {
        override suspend fun getMistakesForAssignment(assignmentId: String): List<MistakeRecordEntity> = mistakesMap.value.values.filter { it.assignmentId == assignmentId }
        override suspend fun getMistakesForLog(logId: String): List<MistakeRecordEntity> = mistakesMap.value.values.filter { it.logId == logId }
        override suspend fun getMistakesForReview(reviewId: String): List<MistakeRecordEntity> = mistakesMap.value.values.filter { it.reviewId == reviewId }
        override suspend fun insertMistake(mistake: MistakeRecordEntity) { mistakesMap.value = mistakesMap.value + (mistake.id to mistake) }
        override suspend fun insertMistakes(mistakes: List<MistakeRecordEntity>) {
            val curr = mistakesMap.value.toMutableMap()
            mistakes.forEach { curr[it.id] = it }
            mistakesMap.value = curr
        }
        override suspend fun deleteMistakesForAssignment(assignmentId: String) { mistakesMap.value = mistakesMap.value.filterValues { it.assignmentId != assignmentId } }
        override suspend fun deleteMistakesForLog(logId: String) { mistakesMap.value = mistakesMap.value.filterValues { it.logId != logId } }
    }

    private val _verifiedProgressDao = object : VerifiedProgressDao {
        override fun getVerifiedProgressForStudent(studentId: String): Flow<List<VerifiedProgressEntity>> = verifiedProgressMap.map { map -> map.values.filter { it.studentId == studentId } }
        override suspend fun getVerifiedProgressListForStudent(studentId: String): List<VerifiedProgressEntity> = verifiedProgressMap.value.values.filter { it.studentId == studentId }
        override suspend fun getVerifiedPortion(studentId: String, surahNumber: Int, startAyah: Int, endAyah: Int): VerifiedProgressEntity? {
            return verifiedProgressMap.value.values.find { it.studentId == studentId && it.surahNumber == surahNumber && it.startAyah <= startAyah && it.endAyah >= endAyah }
        }
        override suspend fun insertVerifiedProgress(progress: VerifiedProgressEntity) { verifiedProgressMap.value = verifiedProgressMap.value + (progress.id to progress) }
        override suspend fun insertVerifiedProgressList(progressList: List<VerifiedProgressEntity>) {
            val curr = verifiedProgressMap.value.toMutableMap()
            progressList.forEach { curr[it.id] = it }
            verifiedProgressMap.value = curr
        }
    }

    private val _auditLogDao = object : AuditLogDao {
        override fun getAllLogs(): Flow<List<AuditLogEntity>> = auditLogsMap.map { it.values.toList().sortedByDescending { log -> log.timestamp } }
        override suspend fun getAllLogsList(): List<AuditLogEntity> = auditLogsMap.value.values.toList().sortedByDescending { it.timestamp }
        override suspend fun insertLog(log: AuditLogEntity) { auditLogsMap.value = auditLogsMap.value + (log.id to log) }
    }

    private val _hifzLogDao = object : HifzLogDao {
        override fun getAllLogs(): Flow<List<HifzLogEntity>> = hifzLogsMap.map { it.values.toList().sortedByDescending { l -> l.date } }
        override suspend fun getAllLogsList(): List<HifzLogEntity> = hifzLogsMap.value.values.toList().sortedByDescending { it.date }
        override suspend fun getLogById(id: String): HifzLogEntity? = hifzLogsMap.value[id]
        override fun getLogsForStudent(studentId: String): Flow<List<HifzLogEntity>> = hifzLogsMap.map { map -> map.values.filter { it.studentId == studentId }.sortedByDescending { it.date } }
        override suspend fun getLogsListForStudent(studentId: String): List<HifzLogEntity> = hifzLogsMap.value.values.filter { it.studentId == studentId }.sortedByDescending { it.date }
        override fun getLogsForTeacher(teacherId: String): Flow<List<HifzLogEntity>> = hifzLogsMap.map { map -> map.values.filter { it.teacherId == teacherId }.sortedByDescending { it.date } }
        override suspend fun insertLog(log: HifzLogEntity) { hifzLogsMap.value = hifzLogsMap.value + (log.id to log) }
        override suspend fun insertLogs(logs: List<HifzLogEntity>) {
            val curr = hifzLogsMap.value.toMutableMap()
            logs.forEach { curr[it.id] = it }
            hifzLogsMap.value = curr
        }
        override suspend fun updateLog(log: HifzLogEntity) { hifzLogsMap.value = hifzLogsMap.value + (log.id to log) }
        override suspend fun deleteLog(id: String) { hifzLogsMap.value = hifzLogsMap.value - id }
    }

    private val _revisionScheduleDao = object : RevisionScheduleDao {
        override fun getAllSchedules(): Flow<List<RevisionScheduleEntity>> = schedulesMap.map { it.values.toList().sortedByDescending { s -> s.scheduleDate } }
        override fun getScheduleForStudent(studentId: String): Flow<RevisionScheduleEntity?> = schedulesMap.map { map -> map.values.filter { it.studentId == studentId }.maxByOrNull { it.scheduleDate } }
        override suspend fun getScheduleForStudentOnce(studentId: String): RevisionScheduleEntity? = schedulesMap.value.values.filter { it.studentId == studentId }.maxByOrNull { it.scheduleDate }
        override suspend fun insertSchedule(schedule: RevisionScheduleEntity) { schedulesMap.value = schedulesMap.value + (schedule.id to schedule) }
        override suspend fun insertSchedules(schedules: List<RevisionScheduleEntity>) {
            val curr = schedulesMap.value.toMutableMap()
            schedules.forEach { curr[it.id] = it }
            schedulesMap.value = curr
        }
        override suspend fun updateSchedule(schedule: RevisionScheduleEntity) { schedulesMap.value = schedulesMap.value + (schedule.id to schedule) }
    }

    private val syncQueueMap = MutableStateFlow<Map<String, com.example.myapplication.data.database.entity.SyncQueueEntity>>(emptyMap())
    private val _syncQueueDao = object : com.example.myapplication.data.database.dao.SyncQueueDao {
        override suspend fun insertSyncItem(item: com.example.myapplication.data.database.entity.SyncQueueEntity) { syncQueueMap.value = syncQueueMap.value + (item.id to item) }
        override suspend fun insertSyncItems(items: List<com.example.myapplication.data.database.entity.SyncQueueEntity>) {
            val curr = syncQueueMap.value.toMutableMap()
            items.forEach { curr[it.id] = it }
            syncQueueMap.value = curr
        }
        override suspend fun getPendingSyncItems(): List<com.example.myapplication.data.database.entity.SyncQueueEntity> = syncQueueMap.value.values.filter { it.status == "PENDING" || it.status == "SYNCING" }
        override fun getAllSyncItems(): Flow<List<com.example.myapplication.data.database.entity.SyncQueueEntity>> = syncQueueMap.map { it.values.toList() }
        override suspend fun getSyncItemsByStatus(status: String): List<com.example.myapplication.data.database.entity.SyncQueueEntity> = syncQueueMap.value.values.filter { it.status == status }
        override suspend fun updateSyncItemStatus(id: String, status: String, retryCount: Int) {
            val item = syncQueueMap.value[id] ?: return
            syncQueueMap.value = syncQueueMap.value + (id to item.copy(status = status, retryCount = retryCount))
        }
        override suspend fun deleteSyncItem(id: String) { syncQueueMap.value = syncQueueMap.value - id }
        override suspend fun getSyncItemCount(): Int = syncQueueMap.value.size
        override suspend fun clearSyncedItems() { syncQueueMap.value = syncQueueMap.value.filterValues { it.status != "SYNCED" } }
    }

    override fun userDao(): UserDao = _userDao
    override fun studentProfileDao(): StudentProfileDao = _studentProfileDao
    override fun assignmentDao(): AssignmentDao = _assignmentDao
    override fun submissionDao(): SubmissionDao = _submissionDao
    override fun teacherReviewDao(): TeacherReviewDao = _teacherReviewDao
    override fun mistakeRecordDao(): MistakeRecordDao = _mistakeRecordDao
    override fun verifiedProgressDao(): VerifiedProgressDao = _verifiedProgressDao
    override fun auditLogDao(): AuditLogDao = _auditLogDao
    override fun hifzLogDao(): HifzLogDao = _hifzLogDao
    override fun revisionScheduleDao(): RevisionScheduleDao = _revisionScheduleDao
    override fun syncQueueDao(): com.example.myapplication.data.database.dao.SyncQueueDao = _syncQueueDao
    override fun close() {}
}

class BackendDatabaseAndAuthTest {

    private lateinit var database: HafziDatabase
    private lateinit var authRepository: AuthRepository
    private lateinit var userRepository: UserRepository
    private lateinit var hifzRepository: HifzRepository

    @Before
    fun setUp() = runTest {
        database = TestInMemoryDatabase()
        authRepository = DatabaseAuthRepository(database)
        userRepository = DatabaseUserRepository(database, authRepository)
        hifzRepository = DatabaseHifzRepository(database, userRepository, authRepository)

        authRepository.seedDefaultDataIfEmpty()
    }

    @After
    fun tearDown() {
        database.close()
    }

    // 1. Password Hashing & Session Persistence
    @Test
    fun testPasswordHashingAndSessionPersistence() = runTest {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword("SecurePassword123!", salt)

        assertTrue(
            "Password verification should succeed for correct password",
            PasswordHasher.verifyPassword("SecurePassword123!", salt, hash)
        )
        assertFalse(
            "Password verification should fail for wrong password",
            PasswordHasher.verifyPassword("WrongPassword", salt, hash)
        )

        // Login with seeded Teacher Manager
        val loginResult = authRepository.login("manager@hifztracker.com", "Manager@123")
        assertTrue("Login with Teacher Manager credentials should succeed", loginResult.isSuccess)

        val currentUser = authRepository.getCurrentUser()
        assertNotNull("Current authenticated user should not be null", currentUser)
        assertEquals(UserRole.TEACHER_MANAGER, currentUser!!.role)

        // Logout
        authRepository.logout()
        assertNull("Current authenticated user should be null after logout", authRepository.getCurrentUser())
    }

    // 2. Role Authorization Enforcement
    @Test
    fun testRoleAuthorizationEnforcement() = runTest {
        val teacher1 = MockData.teacher1
        val teacher2 = MockData.teacher2
        val student1 = MockData.student1

        // Authorized teacher creates assignment
        val assignments = hifzRepository.createAssignments(
            teacherId = teacher1.id,
            studentIds = listOf(student1.id),
            surahNumber = 36,
            surahName = "Yaseen",
            startAyah = 1,
            endAyah = 10,
            logType = LogType.SABAQ,
            performingUser = teacher1
        )
        assertTrue("Created assignment list should not be empty", assignments.isNotEmpty())
        val assignment = assignments.first()

        // Unauthorized teacher (teacher2) tries to create assignment for student1
        var unauthorizedCreateThrown = false
        try {
            hifzRepository.createAssignments(
                teacherId = teacher2.id,
                studentIds = listOf(student1.id),
                surahNumber = 36,
                surahName = "Yaseen",
                startAyah = 11,
                endAyah = 20,
                logType = LogType.SABAQ,
                performingUser = teacher2
            )
        } catch (_: SecurityException) {
            unauthorizedCreateThrown = true
        }
        assertTrue("Unauthorized teacher creating assignment must throw SecurityException", unauthorizedCreateThrown)

        // Student 1 submits assignment
        val submitSuccess = hifzRepository.submitAssignment(
            assignmentId = assignment.id,
            studentId = student1.id,
            audioRecordingPath = "/tmp/student1_yaseen.m4a",
            notes = "Completed recitation",
            performingUser = student1
        )
        assertTrue("Assigned student submitting their own assignment should succeed", submitSuccess)

        // Unauthorized student 2 tries to submit assignment for student 1
        var unauthorizedSubmitThrown = false
        try {
            hifzRepository.submitAssignment(
                assignmentId = assignment.id,
                studentId = student1.id,
                audioRecordingPath = "/tmp/hacked.m4a",
                notes = "Unauthorized",
                performingUser = MockData.student2
            )
        } catch (_: SecurityException) {
            unauthorizedSubmitThrown = true
        }
        assertTrue("Unauthorized student submitting for another student must throw SecurityException", unauthorizedSubmitThrown)

        // Unauthorized teacher2 tries to evaluate assignment for student 1
        var unauthorizedEvalThrown = false
        try {
            hifzRepository.evaluateSubmission(
                assignmentId = assignment.id,
                teacherId = teacher2.id,
                isApproved = true,
                performingUser = teacher2
            )
        } catch (_: SecurityException) {
            unauthorizedEvalThrown = true
        }
        assertTrue("Unauthorized teacher evaluating submission must throw SecurityException", unauthorizedEvalThrown)

        // Authorized teacher1 evaluates assignment
        val approveSuccess = hifzRepository.evaluateSubmission(
            assignmentId = assignment.id,
            teacherId = teacher1.id,
            isApproved = true,
            performingUser = teacher1
        )
        assertTrue("Authorized teacher evaluating submission should succeed", approveSuccess)
    }

    // 3. Multi-student Teacher Roster Management
    @Test
    fun testMultiStudentTeacherRosterManagement() = runTest {
        val teacher1 = MockData.teacher1
        val student1 = MockData.student1
        val student3 = MockData.student3

        val teacher1Students = userRepository.getStudentsByTeacher(teacher1.id).first()
        assertTrue("Teacher 1 should manage multiple students", teacher1Students.size >= 2)

        val assignS1 = hifzRepository.createAssignments(
            teacherId = teacher1.id,
            studentIds = listOf(student1.id),
            surahNumber = 67,
            surahName = "Al-Mulk",
            startAyah = 1,
            endAyah = 10,
            performingUser = teacher1
        ).first()

        val assignS3 = hifzRepository.createAssignments(
            teacherId = teacher1.id,
            studentIds = listOf(student3.id),
            surahNumber = 67,
            surahName = "Al-Mulk",
            startAyah = 1,
            endAyah = 10,
            performingUser = teacher1
        ).first()

        hifzRepository.submitAssignment(assignS1.id, student1.id, "/tmp/s1.m4a", "Notes S1", student1)

        val fetchedS1 = hifzRepository.getAssignmentById(assignS1.id)
        val fetchedS3 = hifzRepository.getAssignmentById(assignS3.id)

        assertEquals(AssignmentStatus.SUBMITTED, fetchedS1!!.status)
        assertEquals(AssignmentStatus.ASSIGNED, fetchedS3!!.status)
    }

    // 4. Independent Student Submission and Review Flows
    @Test
    fun testIndependentStudentSubmissionAndReviewFlows() = runTest {
        val teacher1 = MockData.teacher1
        val student1 = MockData.student1
        val student3 = MockData.student3

        val created = hifzRepository.createAssignments(
            teacherId = teacher1.id,
            studentIds = listOf(student1.id, student3.id),
            surahNumber = 112,
            surahName = "Al-Ikhlas",
            startAyah = 1,
            endAyah = 4,
            performingUser = teacher1
        )
        assertEquals(2, created.size)

        val assign1 = created.find { it.studentId == student1.id }!!
        val assign3 = created.find { it.studentId == student3.id }!!

        hifzRepository.submitAssignment(assign1.id, student1.id, "/tmp/s1_ikhlas.m4a", "Done", student1)
        hifzRepository.evaluateSubmission(assign1.id, teacher1.id, isApproved = true, performingUser = teacher1)

        val updated1 = hifzRepository.getAssignmentById(assign1.id)
        val updated3 = hifzRepository.getAssignmentById(assign3.id)

        assertEquals(AssignmentStatus.APPROVED, updated1!!.status)
        assertEquals(AssignmentStatus.ASSIGNED, updated3!!.status)
    }

    // 5. Verified Progress Updates upon Teacher Approval
    @Test
    fun testVerifiedProgressUpdatesUponTeacherApproval() = runTest {
        val student1 = MockData.student1
        val teacher1 = MockData.teacher1

        val initialVerifiedCount = hifzRepository.getVerifiedMemorizationAyahsCount(student1.id)

        val assignment = hifzRepository.createAssignments(
            teacherId = teacher1.id,
            studentIds = listOf(student1.id),
            surahNumber = 78,
            surahName = "An-Naba'",
            startAyah = 1,
            endAyah = 10,
            performingUser = teacher1
        ).first()

        hifzRepository.submitAssignment(assignment.id, student1.id, "/tmp/naba.m4a", "Recited", student1)

        val verifiedCountBeforeApproval = hifzRepository.getVerifiedMemorizationAyahsCount(student1.id)
        assertEquals("Submission before approval MUST NOT increase verified count", initialVerifiedCount, verifiedCountBeforeApproval)

        hifzRepository.evaluateSubmission(assignment.id, teacher1.id, isApproved = true, performingUser = teacher1)

        val verifiedCountAfterApproval = hifzRepository.getVerifiedMemorizationAyahsCount(student1.id)
        assertEquals("Approval MUST increase verified count by exactly 10 ayahs", initialVerifiedCount + 10, verifiedCountAfterApproval)
    }

    // 6. Revision Request Preserving Attempt History
    @Test
    fun testRevisionRequestPreservingAttemptHistory() = runTest {
        val student1 = MockData.student1
        val teacher1 = MockData.teacher1

        val assignment = hifzRepository.createAssignments(
            teacherId = teacher1.id,
            studentIds = listOf(student1.id),
            surahNumber = 113,
            surahName = "Al-Falaq",
            startAyah = 1,
            endAyah = 5,
            performingUser = teacher1
        ).first()

        // 1st Attempt: Submit & Request Revision
        hifzRepository.submitAssignment(assignment.id, student1.id, "/tmp/attempt1.m4a", "Attempt 1 notes", student1)
        val mistake = MistakeRecord(
            category = MistakeCategory.TAJWEED,
            surahNumber = 113,
            ayahNumber = 3,
            severity = MistakeSeverity.MINOR,
            note = "Fix Ghunna"
        )
        hifzRepository.evaluateSubmission(
            assignmentId = assignment.id,
            teacherId = teacher1.id,
            isApproved = false,
            mistakes = listOf(mistake),
            feedback = "Please practice Ghunna in Ayah 3",
            performingUser = teacher1
        )

        val afterRevision = hifzRepository.getAssignmentById(assignment.id)!!
        assertEquals(AssignmentStatus.REVISION_REQUESTED, afterRevision.status)

        // 2nd Attempt: Resubmit
        hifzRepository.submitAssignment(assignment.id, student1.id, "/tmp/attempt2.m4a", "Attempt 2 corrected", student1)

        val afterResubmit = hifzRepository.getAssignmentById(assignment.id)!!
        assertEquals(AssignmentStatus.SUBMITTED, afterResubmit.status)
        assertTrue("Attempt history should preserve previous attempts", afterResubmit.attemptsHistory.isNotEmpty())

        val prevAttempt = afterResubmit.attemptsHistory.find { it.attemptNumber == 1 } ?: afterResubmit.attemptsHistory.first()
        assertEquals("/tmp/attempt1.m4a", prevAttempt.audioRecordingPath)
        assertEquals("Attempt 1 notes", prevAttempt.studentNotes)
        assertEquals("Please practice Ghunna in Ayah 3", prevAttempt.feedback)
    }

    // 7. Database Persistence Across Simulated Repository Re-initialization
    @Test
    fun testDatabasePersistenceAcrossRepositoryReinitialization() = runTest {
        val student1 = MockData.student1
        val teacher1 = MockData.teacher1

        val assignment = hifzRepository.createAssignments(
            teacherId = teacher1.id,
            studentIds = listOf(student1.id),
            surahNumber = 114,
            surahName = "An-Nas",
            startAyah = 1,
            endAyah = 6,
            performingUser = teacher1
        ).first()

        hifzRepository.submitAssignment(assignment.id, student1.id, "/tmp/nas_persist.m4a", "Persistent submission", student1)
        hifzRepository.evaluateSubmission(assignment.id, teacher1.id, isApproved = true, performingUser = teacher1)

        // Simulate repository re-initialization on the SAME database instance
        val reinitializedUserRepo = DatabaseUserRepository(database, authRepository)
        val reinitializedHifzRepo = DatabaseHifzRepository(database, reinitializedUserRepo, authRepository)

        val persistedAssignment = reinitializedHifzRepo.getAssignmentById(assignment.id)
        assertNotNull("Assignment should persist across repository re-initialization", persistedAssignment)
        assertEquals(AssignmentStatus.APPROVED, persistedAssignment!!.status)
        assertEquals("/tmp/nas_persist.m4a", persistedAssignment.audioRecordingPath)

        val verifiedCount = reinitializedHifzRepo.getVerifiedMemorizationAyahsCount(student1.id)
        assertTrue("Verified count should be persisted across re-initialization", verifiedCount > 0)
    }
}
