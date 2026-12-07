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
import com.example.myapplication.data.model.StudentProfile
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.repository.AuthRepository
import com.example.myapplication.data.repository.DatabaseAuthRepository
import com.example.myapplication.data.repository.DatabaseHifzRepository
import com.example.myapplication.data.repository.DatabaseUserRepository
import com.example.myapplication.data.repository.HifzRepository
import com.example.myapplication.data.repository.LocalQuranRepository
import com.example.myapplication.data.repository.QuranRepository
import com.example.myapplication.data.repository.UserRepository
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
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

/**
 * End-to-End User Workflow Verification Tests covering Scenarios 1 through 12.
 */
class UserWorkflowVerificationTest {

    class InMemHafziDb : HafziDatabase() {
        override fun createInvalidationTracker(): androidx.room.InvalidationTracker {
            return object : androidx.room.InvalidationTracker(
                this@InMemHafziDb,
                "users", "student_profiles", "assignments", "submissions",
                "teacher_reviews", "mistake_records", "verified_progress",
                "audit_logs", "hifz_logs", "revision_schedules"
            ) {}
        }
        override fun clearAllTables() {}

        val usersMap = MutableStateFlow<Map<String, UserEntity>>(emptyMap())
        val profilesMap = MutableStateFlow<Map<String, StudentProfileEntity>>(emptyMap())
        val assignmentsMap = MutableStateFlow<Map<String, AssignmentEntity>>(emptyMap())
        val submissionsMap = MutableStateFlow<Map<String, SubmissionEntity>>(emptyMap())
        val reviewsMap = MutableStateFlow<Map<String, TeacherReviewEntity>>(emptyMap())
        val mistakesMap = MutableStateFlow<Map<String, MistakeRecordEntity>>(emptyMap())
        val verifiedProgressMap = MutableStateFlow<Map<String, VerifiedProgressEntity>>(emptyMap())
        val auditLogsMap = MutableStateFlow<Map<String, AuditLogEntity>>(emptyMap())
        val hifzLogsMap = MutableStateFlow<Map<String, HifzLogEntity>>(emptyMap())
        val schedulesMap = MutableStateFlow<Map<String, RevisionScheduleEntity>>(emptyMap())

        private val _userDao = object : UserDao {
            override fun getAllUsers(): Flow<List<UserEntity>> = usersMap.map { it.values.toList() }
            override suspend fun getAllUsersList(): List<UserEntity> = usersMap.value.values.toList()
            override suspend fun getUserById(id: String): UserEntity? = usersMap.value[id]
            override suspend fun getUserByEmail(email: String): UserEntity? =
                usersMap.value.values.find { it.email.equals(email, ignoreCase = true) }
            override fun getUsersByRole(role: String): Flow<List<UserEntity>> =
                usersMap.map { map -> map.values.filter { it.role == role } }
            override fun getStudentsByTeacher(teacherId: String): Flow<List<UserEntity>> =
                usersMap.map { map -> map.values.filter { it.role == "STUDENT" && it.teacherId == teacherId } }
            override suspend fun getStudentsByTeacherList(teacherId: String): List<UserEntity> =
                usersMap.value.values.filter { it.role == "STUDENT" && it.teacherId == teacherId }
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
            override fun getAllAssignments(): Flow<List<AssignmentEntity>> =
                assignmentsMap.map { it.values.toList().sortedByDescending { a -> a.createdTimestamp } }
            override suspend fun getAllAssignmentsList(): List<AssignmentEntity> =
                assignmentsMap.value.values.toList().sortedByDescending { it.createdTimestamp }
            override suspend fun getAssignmentById(id: String): AssignmentEntity? = assignmentsMap.value[id]
            override fun getAssignmentsForStudent(studentId: String): Flow<List<AssignmentEntity>> =
                assignmentsMap.map { map -> map.values.filter { it.studentId == studentId }.sortedByDescending { it.createdTimestamp } }
            override suspend fun getAssignmentsListForStudent(studentId: String): List<AssignmentEntity> =
                assignmentsMap.value.values.filter { it.studentId == studentId }.sortedByDescending { it.createdTimestamp }
            override fun getAssignmentsForTeacher(teacherId: String): Flow<List<AssignmentEntity>> =
                assignmentsMap.map { map -> map.values.filter { it.teacherId == teacherId }.sortedByDescending { it.createdTimestamp } }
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
            override fun getAllSubmissions(): Flow<List<SubmissionEntity>> =
                submissionsMap.map { it.values.toList().sortedByDescending { s -> s.submissionTimestamp } }
            override suspend fun getSubmissionById(id: String): SubmissionEntity? = submissionsMap.value[id]
            override suspend fun getSubmissionsForAssignment(assignmentId: String): List<SubmissionEntity> =
                submissionsMap.value.values.filter { it.assignmentId == assignmentId }.sortedBy { it.attemptNumber }
            override fun getSubmissionsForStudent(studentId: String): Flow<List<SubmissionEntity>> =
                submissionsMap.map { map -> map.values.filter { it.studentId == studentId }.sortedByDescending { it.submissionTimestamp } }
            override suspend fun insertSubmission(submission: SubmissionEntity) { submissionsMap.value = submissionsMap.value + (submission.id to submission) }
            override suspend fun updateSubmission(submission: SubmissionEntity) { submissionsMap.value = submissionsMap.value + (submission.id to submission) }
        }

        private val _teacherReviewDao = object : TeacherReviewDao {
            override suspend fun getReviewBySubmissionId(submissionId: String): TeacherReviewEntity? =
                reviewsMap.value.values.find { it.submissionId == submissionId }
            override suspend fun getReviewByAssignmentId(assignmentId: String): TeacherReviewEntity? =
                reviewsMap.value.values.find { it.assignmentId == assignmentId }
            override suspend fun getReviewByLogId(logId: String): TeacherReviewEntity? =
                reviewsMap.value.values.find { it.logId == logId }
            override fun getReviewsForStudent(studentId: String): Flow<List<TeacherReviewEntity>> =
                reviewsMap.map { map -> map.values.filter { it.studentId == studentId }.sortedByDescending { it.timestamp } }
            override suspend fun insertReview(review: TeacherReviewEntity) { reviewsMap.value = reviewsMap.value + (review.id to review) }
        }

        private val _mistakeRecordDao = object : MistakeRecordDao {
            override suspend fun getMistakesForAssignment(assignmentId: String): List<MistakeRecordEntity> =
                mistakesMap.value.values.filter { it.assignmentId == assignmentId }
            override suspend fun getMistakesForLog(logId: String): List<MistakeRecordEntity> =
                mistakesMap.value.values.filter { it.logId == logId }
            override suspend fun getMistakesForReview(reviewId: String): List<MistakeRecordEntity> =
                mistakesMap.value.values.filter { it.reviewId == reviewId }
            override suspend fun insertMistake(mistake: MistakeRecordEntity) { mistakesMap.value = mistakesMap.value + (mistake.id to mistake) }
            override suspend fun insertMistakes(mistakes: List<MistakeRecordEntity>) {
                val curr = mistakesMap.value.toMutableMap()
                mistakes.forEach { curr[it.id] = it }
                mistakesMap.value = curr
            }
            override suspend fun deleteMistakesForAssignment(assignmentId: String) {
                mistakesMap.value = mistakesMap.value.filterValues { it.assignmentId != assignmentId }
            }
            override suspend fun deleteMistakesForLog(logId: String) {
                mistakesMap.value = mistakesMap.value.filterValues { it.logId != logId }
            }
        }

        private val _verifiedProgressDao = object : VerifiedProgressDao {
            override fun getVerifiedProgressForStudent(studentId: String): Flow<List<VerifiedProgressEntity>> =
                verifiedProgressMap.map { map -> map.values.filter { it.studentId == studentId } }
            override suspend fun getVerifiedProgressListForStudent(studentId: String): List<VerifiedProgressEntity> =
                verifiedProgressMap.value.values.filter { it.studentId == studentId }
            override suspend fun getVerifiedPortion(studentId: String, surahNumber: Int, startAyah: Int, endAyah: Int): VerifiedProgressEntity? {
                return verifiedProgressMap.value.values.find {
                    it.studentId == studentId && it.surahNumber == surahNumber && it.startAyah <= startAyah && it.endAyah >= endAyah
                }
            }
            override suspend fun insertVerifiedProgress(progress: VerifiedProgressEntity) {
                verifiedProgressMap.value = verifiedProgressMap.value + (progress.id to progress)
            }
            override suspend fun insertVerifiedProgressList(progressList: List<VerifiedProgressEntity>) {
                val curr = verifiedProgressMap.value.toMutableMap()
                progressList.forEach { curr[it.id] = it }
                verifiedProgressMap.value = curr
            }
        }

        private val _auditLogDao = object : AuditLogDao {
            override fun getAllLogs(): Flow<List<AuditLogEntity>> =
                auditLogsMap.map { it.values.toList().sortedByDescending { log -> log.timestamp } }
            override suspend fun getAllLogsList(): List<AuditLogEntity> =
                auditLogsMap.value.values.toList().sortedByDescending { it.timestamp }
            override suspend fun insertLog(log: AuditLogEntity) {
                auditLogsMap.value = auditLogsMap.value + (log.id to log)
            }
        }

        private val _hifzLogDao = object : HifzLogDao {
            override fun getAllLogs(): Flow<List<HifzLogEntity>> =
                hifzLogsMap.map { it.values.toList().sortedByDescending { l -> l.date } }
            override suspend fun getAllLogsList(): List<HifzLogEntity> =
                hifzLogsMap.value.values.toList().sortedByDescending { it.date }
            override suspend fun getLogById(id: String): HifzLogEntity? = hifzLogsMap.value[id]
            override fun getLogsForStudent(studentId: String): Flow<List<HifzLogEntity>> =
                hifzLogsMap.map { map -> map.values.filter { it.studentId == studentId }.sortedByDescending { it.date } }
            override suspend fun getLogsListForStudent(studentId: String): List<HifzLogEntity> =
                hifzLogsMap.value.values.filter { it.studentId == studentId }.sortedByDescending { it.date }
            override fun getLogsForTeacher(teacherId: String): Flow<List<HifzLogEntity>> =
                hifzLogsMap.map { map -> map.values.filter { it.teacherId == teacherId }.sortedByDescending { it.date } }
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
            override fun getAllSchedules(): Flow<List<RevisionScheduleEntity>> =
                schedulesMap.map { it.values.toList().sortedByDescending { s -> s.scheduleDate } }
            override fun getScheduleForStudent(studentId: String): Flow<RevisionScheduleEntity?> =
                schedulesMap.map { map -> map.values.filter { it.studentId == studentId }.maxByOrNull { it.scheduleDate } }
            override suspend fun getScheduleForStudentOnce(studentId: String): RevisionScheduleEntity? =
                schedulesMap.value.values.filter { it.studentId == studentId }.maxByOrNull { it.scheduleDate }
            override suspend fun insertSchedule(schedule: RevisionScheduleEntity) {
                schedulesMap.value = schedulesMap.value + (schedule.id to schedule)
            }
            override suspend fun insertSchedules(schedules: List<RevisionScheduleEntity>) {
                val curr = schedulesMap.value.toMutableMap()
                schedules.forEach { curr[it.id] = it }
                schedulesMap.value = curr
            }
            override suspend fun updateSchedule(schedule: RevisionScheduleEntity) {
                schedulesMap.value = schedulesMap.value + (schedule.id to schedule)
            }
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

    private lateinit var database: InMemHafziDb
    private lateinit var authRepository: AuthRepository
    private lateinit var userRepository: UserRepository
    private lateinit var hifzRepository: HifzRepository
    private lateinit var quranRepository: QuranRepository

    @Before
    fun setUp() = runTest {
        database = InMemHafziDb()
        authRepository = DatabaseAuthRepository(database)
        userRepository = DatabaseUserRepository(database, authRepository)
        hifzRepository = DatabaseHifzRepository(database, userRepository, authRepository)
        quranRepository = LocalQuranRepository()

        authRepository.seedDefaultDataIfEmpty()
    }

    @After
    fun tearDown() {
        database.close()
    }

    // --- SCENARIO 1 & 2: Database Initialization & Super Admin Provisioning (Safely Without Secrets) ---
    @Test
    fun testScenario1And2_DatabaseInitializationAndTeacherManagerProvisioning() = runTest {
        // Provision Teacher Manager account
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword("Manager@123", salt)
        val managerEntity = UserEntity(
            id = "user_mgr_1",
            email = "manager@hifztracker.com",
            passwordHash = hash,
            salt = salt,
            name = "Ustadh Bilal Hussein",
            role = UserRole.TEACHER_MANAGER.name,
            teacherId = null,
            status = "ACTIVE"
        )
        database.userDao().insertUser(managerEntity)

        // Verify Teacher Manager entity
        val fetched = database.userDao().getUserByEmail("manager@hifztracker.com")
        assertNotNull("Teacher Manager entity must exist in database", fetched)
        assertEquals(UserRole.TEACHER_MANAGER.name, fetched!!.role)

        // Verify security: Plaintext secrets must NOT be exposed in passwordHash or salt
        assertFalse("Password hash must not store plaintext password", fetched.passwordHash.contains("Manager@123"))
        assertTrue("Salt must be non-empty", fetched.salt.isNotBlank())
        assertTrue("Password hash must be non-empty", fetched.passwordHash.isNotBlank())

        // Verify authentication via PasswordHasher
        val passwordMatches = PasswordHasher.verifyPassword("Manager@123", fetched.salt, fetched.passwordHash)
        assertTrue("Manager password verification must succeed for correct password", passwordMatches)

        // Verify AuthRepository login
        val loginResult = authRepository.login("manager@hifztracker.com", "Manager@123")
        assertTrue("Login with Manager credentials must succeed", loginResult.isSuccess)

        val currentUser = authRepository.getCurrentUser()
        assertNotNull("Authenticated user should not be null", currentUser)
        assertEquals(UserRole.TEACHER_MANAGER, currentUser!!.role)
        assertTrue("Manager isTeacherManager should be true", currentUser.isTeacherManager)
    }

    // --- SCENARIO 3: Create Teacher and 2 Distinct Student Accounts ---
    @Test
    fun testScenario3_CreateTeacherAndStudentAccounts() = runTest {
        val teacherUser = User(
            id = "user_teacher_a",
            name = "Teacher A",
            email = "teacher_a@hifz.com",
            role = UserRole.TEACHER,
            studentIds = listOf("user_student_a", "user_student_b")
        )

        val studentAUser = User(
            id = "user_student_a",
            name = "Student A",
            email = "student_a@hifz.com",
            role = UserRole.STUDENT,
            assignedTeacherId = "user_teacher_a",
            studentProfile = StudentProfile(currentJuz = 1, currentSurahNumber = 1, currentAyahNumber = 1)
        )

        val studentBUser = User(
            id = "user_student_b",
            name = "Student B",
            email = "student_b@hifz.com",
            role = UserRole.STUDENT,
            assignedTeacherId = "user_teacher_a",
            studentProfile = StudentProfile(currentJuz = 30, currentSurahNumber = 112, currentAyahNumber = 1)
        )

        authRepository.registerUser(teacherUser, "TeacherPass123!")
        authRepository.registerUser(studentAUser, "StudentAPass123!")
        authRepository.registerUser(studentBUser, "StudentBPass123!")

        userRepository.updateUser(teacherUser)

        val fetchedTeacher = userRepository.getUserById("user_teacher_a")
        assertNotNull("Teacher A must exist in repository", fetchedTeacher)
        assertEquals(UserRole.TEACHER, fetchedTeacher!!.role)

        val teacherStudents = userRepository.getStudentsByTeacher("user_teacher_a").first()
        assertEquals(2, teacherStudents.size)
        assertTrue(teacherStudents.any { it.id == "user_student_a" })
        assertTrue(teacherStudents.any { it.id == "user_student_b" })
    }

    // --- SCENARIO 4: Assigning Different Quran Portions Under Same Teacher ---
    @Test
    fun testScenario4_AssignDifferentQuranPortionsUnderSameTeacher() = runTest {
        // Setup users
        val teacher = User(id = "user_teacher_a", name = "Teacher A", email = "teacher_a@hifz.com", role = UserRole.TEACHER, studentIds = listOf("user_student_a", "user_student_b"))
        val studentA = User(id = "user_student_a", name = "Student A", email = "student_a@hifz.com", role = UserRole.STUDENT, assignedTeacherId = "user_teacher_a")
        val studentB = User(id = "user_student_b", name = "Student B", email = "student_b@hifz.com", role = UserRole.STUDENT, assignedTeacherId = "user_teacher_a")

        authRepository.registerUser(teacher, "Pass123!")
        authRepository.registerUser(studentA, "Pass123!")
        authRepository.registerUser(studentB, "Pass123!")
        userRepository.updateUser(teacher)

        // Assign Surah 1:1-7 to Student A
        val assignA = hifzRepository.createAssignments(
            teacherId = teacher.id,
            studentIds = listOf(studentA.id),
            surahNumber = 1,
            surahName = "Al-Fatihah",
            startAyah = 1,
            endAyah = 7,
            logType = LogType.SABAQ,
            performingUser = teacher
        ).first()

        // Assign Surah 112:1-4 to Student B
        val assignB = hifzRepository.createAssignments(
            teacherId = teacher.id,
            studentIds = listOf(studentB.id),
            surahNumber = 112,
            surahName = "Al-Ikhlas",
            startAyah = 1,
            endAyah = 4,
            logType = LogType.SABAQ,
            performingUser = teacher
        ).first()

        assertEquals("user_student_a", assignA.studentId)
        assertEquals(1, assignA.surahNumber)
        assertEquals(1, assignA.startAyah)
        assertEquals(7, assignA.endAyah)
        assertEquals(AssignmentStatus.ASSIGNED, assignA.status)

        assertEquals("user_student_b", assignB.studentId)
        assertEquals(112, assignB.surahNumber)
        assertEquals(1, assignB.startAyah)
        assertEquals(4, assignB.endAyah)
        assertEquals(AssignmentStatus.ASSIGNED, assignB.status)
    }

    // --- SCENARIO 5: Validating Student Assignment Isolation ---
    @Test
    fun testScenario5_ValidateStudentAssignmentIsolation() = runTest {
        val teacher = User(id = "user_teacher_a", name = "Teacher A", email = "teacher_a@hifz.com", role = UserRole.TEACHER, studentIds = listOf("user_student_a", "user_student_b"))
        val studentA = User(id = "user_student_a", name = "Student A", email = "student_a@hifz.com", role = UserRole.STUDENT, assignedTeacherId = "user_teacher_a")
        val studentB = User(id = "user_student_b", name = "Student B", email = "student_b@hifz.com", role = UserRole.STUDENT, assignedTeacherId = "user_teacher_a")

        authRepository.registerUser(teacher, "Pass123!")
        authRepository.registerUser(studentA, "Pass123!")
        authRepository.registerUser(studentB, "Pass123!")
        userRepository.updateUser(teacher)

        hifzRepository.createAssignments(teacher.id, listOf(studentA.id), 1, "Al-Fatihah", 1, 7, LogType.SABAQ, performingUser = teacher)
        hifzRepository.createAssignments(teacher.id, listOf(studentB.id), 112, "Al-Ikhlas", 1, 4, LogType.SABAQ, performingUser = teacher)

        val studentAAssignments = hifzRepository.getAssignmentsForStudent(studentA.id).first()
        val studentBAssignments = hifzRepository.getAssignmentsForStudent(studentB.id).first()

        assertEquals(1, studentAAssignments.size)
        assertEquals(1, studentAAssignments.first().surahNumber)
        assertFalse(studentAAssignments.any { it.studentId == studentB.id })

        assertEquals(1, studentBAssignments.size)
        assertEquals(112, studentBAssignments.first().surahNumber)
        assertFalse(studentBAssignments.any { it.studentId == studentA.id })
    }

    // --- SCENARIO 6: Viewing/Selecting Ayahs Does NOT Alter Verified Progress ---
    @Test
    fun testScenario6_ReadingPracticeDoesNotAlterVerifiedProgress() = runTest {
        val studentId = "user_student_a"

        // Verify initial verified progress count is 0
        val initialVerifiedCount = database.verifiedProgressDao().getVerifiedProgressListForStudent(studentId).size
        assertEquals(0, initialVerifiedCount)

        // Simulate student reading practice: viewing & selecting Ayahs 1..7 of Surah 1
        val surah1Ayahs = quranRepository.getAyahsForSurah(1).first()
        assertTrue("Surah 1 ayahs should be returned", surah1Ayahs.isNotEmpty())

        val selectedAyah = surah1Ayahs.find { it.numberInSurah == 3 }
        assertNotNull("Ayah 3 of Surah 1 should exist", selectedAyah)

        // Re-verify verified progress count remains 0
        val postReadingVerifiedCount = database.verifiedProgressDao().getVerifiedProgressListForStudent(studentId).size
        assertEquals("Reading practice must NEVER create verified progress entries", 0, postReadingVerifiedCount)

        val verifiedAyahsCount = hifzRepository.getVerifiedMemorizationAyahsCount(studentId)
        assertEquals("Verified memorization Ayahs count must remain 0", 0, verifiedAyahsCount)
    }

    // --- SCENARIO 7: Student A Submitting Memorization Claim ---
    @Test
    fun testScenario7_StudentASubmitMemorizationClaim() = runTest {
        val teacher = User(id = "user_teacher_a", name = "Teacher A", email = "teacher_a@hifz.com", role = UserRole.TEACHER, studentIds = listOf("user_student_a"))
        val studentA = User(id = "user_student_a", name = "Student A", email = "student_a@hifz.com", role = UserRole.STUDENT, assignedTeacherId = "user_teacher_a")

        authRepository.registerUser(teacher, "Pass123!")
        authRepository.registerUser(studentA, "Pass123!")
        userRepository.updateUser(teacher)

        val assignmentA = hifzRepository.createAssignments(
            teacherId = teacher.id,
            studentIds = listOf(studentA.id),
            surahNumber = 1,
            surahName = "Al-Fatihah",
            startAyah = 1,
            endAyah = 7,
            logType = LogType.SABAQ,
            performingUser = teacher
        ).first()

        val submitSuccess = hifzRepository.submitAssignment(
            assignmentId = assignmentA.id,
            studentId = studentA.id,
            audioRecordingPath = "/sdcard/recordings/fatihah_student_a.m4a",
            notes = "Recited Surah Al-Fatihah 1-7 with Tajweed",
            performingUser = studentA
        )

        assertTrue("Student submission must succeed", submitSuccess)

        val updatedAssign = hifzRepository.getAssignmentById(assignmentA.id)
        assertNotNull(updatedAssign)
        assertEquals(AssignmentStatus.SUBMITTED, updatedAssign!!.status)
        assertEquals("/sdcard/recordings/fatihah_student_a.m4a", updatedAssign.audioRecordingPath)
        assertEquals("Recited Surah Al-Fatihah 1-7 with Tajweed", updatedAssign.studentNotes)
    }

    // --- SCENARIO 8 & 9: Teacher Evaluating and Approving Student A -> Exact Range Verified ---
    @Test
    fun testScenario8And9_TeacherEvaluatesAndApprovesStudentA() = runTest {
        val teacher = User(id = "user_teacher_a", name = "Teacher A", email = "teacher_a@hifz.com", role = UserRole.TEACHER, studentIds = listOf("user_student_a"))
        val studentA = User(id = "user_student_a", name = "Student A", email = "student_a@hifz.com", role = UserRole.STUDENT, assignedTeacherId = "user_teacher_a")

        authRepository.registerUser(teacher, "Pass123!")
        authRepository.registerUser(studentA, "Pass123!")
        userRepository.updateUser(teacher)

        val assignmentA = hifzRepository.createAssignments(teacher.id, listOf(studentA.id), 1, "Al-Fatihah", 1, 7, LogType.SABAQ, performingUser = teacher).first()
        hifzRepository.submitAssignment(assignmentA.id, studentA.id, "/sdcard/fatihah.m4a", "Ready for evaluation", studentA)

        // Teacher evaluates and approves Student A's submission
        val evalSuccess = hifzRepository.evaluateSubmission(
            assignmentId = assignmentA.id,
            teacherId = teacher.id,
            isApproved = true,
            mistakes = emptyList(),
            feedback = "Excellent recitation with clear Tajweed.",
            performingUser = teacher
        )

        assertTrue("Teacher evaluation and approval must succeed", evalSuccess)

        // Verify assignment status updated to APPROVED
        val approvedAssign = hifzRepository.getAssignmentById(assignmentA.id)
        assertNotNull(approvedAssign)
        assertEquals(AssignmentStatus.APPROVED, approvedAssign!!.status)
        assertEquals("Excellent recitation with clear Tajweed.", approvedAssign.teacherReviewNotes)

        // Verify exact Surah 1:1-7 range in VerifiedProgressEntity
        val verifiedProgressList = database.verifiedProgressDao().getVerifiedProgressListForStudent(studentA.id)
        assertEquals(1, verifiedProgressList.size)

        val verifiedProgress = verifiedProgressList.first()
        assertEquals(studentA.id, verifiedProgress.studentId)
        assertEquals(1, verifiedProgress.surahNumber)
        assertEquals(1, verifiedProgress.startAyah)
        assertEquals(7, verifiedProgress.endAyah)
        assertEquals(teacher.id, verifiedProgress.verifiedByTeacherId)

        // Verify count of verified ayahs is 7
        val verifiedCount = hifzRepository.getVerifiedMemorizationAyahsCount(studentA.id)
        assertEquals(7, verifiedCount)

        // Verify portion unlock check
        val isUnlocked = hifzRepository.isLessonUnlocked(studentA.id, 1, 1, 7)
        assertTrue("Portion Surah 1:1-7 must be unlocked after teacher approval", isUnlocked)
    }

    // --- SCENARIO 10: Student B Submitting Claim, Teacher Requesting Revision -> REVISION_REQUESTED & Range UNVERIFIED ---
    @Test
    fun testScenario10_StudentBSubmitAndTeacherRequestRevision() = runTest {
        val teacher = User(id = "user_teacher_a", name = "Teacher A", email = "teacher_a@hifz.com", role = UserRole.TEACHER, studentIds = listOf("user_student_b"))
        val studentB = User(id = "user_student_b", name = "Student B", email = "student_b@hifz.com", role = UserRole.STUDENT, assignedTeacherId = "user_teacher_a")

        authRepository.registerUser(teacher, "Pass123!")
        authRepository.registerUser(studentB, "Pass123!")
        userRepository.updateUser(teacher)

        val assignmentB = hifzRepository.createAssignments(teacher.id, listOf(studentB.id), 112, "Al-Ikhlas", 1, 4, LogType.SABAQ, performingUser = teacher).first()

        // Student B submits claim
        hifzRepository.submitAssignment(assignmentB.id, studentB.id, "/sdcard/ikhlas.m4a", "Claiming Surah Al-Ikhlas", studentB)

        // Teacher requests revision with feedback
        val evalSuccess = hifzRepository.evaluateSubmission(
            assignmentId = assignmentB.id,
            teacherId = teacher.id,
            isApproved = false,
            mistakes = emptyList(),
            feedback = "Please revise Qalqalah on Ayah 2 and retry.",
            performingUser = teacher
        )

        assertTrue(evalSuccess)

        // Verify status is REVISION_REQUESTED
        val updatedAssignB = hifzRepository.getAssignmentById(assignmentB.id)
        assertNotNull(updatedAssignB)
        assertEquals(AssignmentStatus.REVISION_REQUESTED, updatedAssignB!!.status)
        assertEquals("Please revise Qalqalah on Ayah 2 and retry.", updatedAssignB.teacherReviewNotes)

        // Verify NO VerifiedProgressEntity created for Student B
        val verifiedProgressListB = database.verifiedProgressDao().getVerifiedProgressListForStudent(studentB.id)
        assertTrue("Verified progress list for Student B must remain empty", verifiedProgressListB.isEmpty())

        val verifiedCountB = hifzRepository.getVerifiedMemorizationAyahsCount(studentB.id)
        assertEquals("Verified count for Student B must remain 0", 0, verifiedCountB)

        val isUnlockedB = hifzRepository.isLessonUnlocked(studentB.id, 112, 1, 4)
        assertFalse("Surah 112:1-4 must remain UNVERIFIED and locked", isUnlockedB)
    }

    // --- SCENARIO 11: Simulating App Closure and Database Re-initialization ---
    @Test
    fun testScenario11_SimulateAppClosureAndDatabaseReinitialization() = runTest {
        // Setup initial state with Student A approved and Student B needing revision
        val teacher = User(id = "user_teacher_a", name = "Teacher A", email = "teacher_a@hifz.com", role = UserRole.TEACHER, studentIds = listOf("user_student_a", "user_student_b"))
        val studentA = User(id = "user_student_a", name = "Student A", email = "student_a@hifz.com", role = UserRole.STUDENT, assignedTeacherId = "user_teacher_a")
        val studentB = User(id = "user_student_b", name = "Student B", email = "student_b@hifz.com", role = UserRole.STUDENT, assignedTeacherId = "user_teacher_a")

        authRepository.registerUser(teacher, "Pass123!")
        authRepository.registerUser(studentA, "Pass123!")
        authRepository.registerUser(studentB, "Pass123!")
        userRepository.updateUser(teacher)

        val assignA = hifzRepository.createAssignments(teacher.id, listOf(studentA.id), 1, "Al-Fatihah", 1, 7, LogType.SABAQ, performingUser = teacher).first()
        hifzRepository.submitAssignment(assignA.id, studentA.id, "/sdcard/fatihah.m4a", "Student A notes", studentA)
        hifzRepository.evaluateSubmission(assignA.id, teacher.id, true, emptyList(), "Great job Student A", teacher)

        val assignB = hifzRepository.createAssignments(teacher.id, listOf(studentB.id), 112, "Al-Ikhlas", 1, 4, LogType.SABAQ, performingUser = teacher).first()
        hifzRepository.submitAssignment(assignB.id, studentB.id, "/sdcard/ikhlas.m4a", "Student B notes", studentB)
        hifzRepository.evaluateSubmission(assignB.id, teacher.id, false, emptyList(), "Revise Ayah 2", teacher)

        // SIMULATE APP CLOSURE AND DATABASE RE-INITIALIZATION
        val reinitializedUserRepo = DatabaseUserRepository(database, authRepository)
        val reinitializedHifzRepo = DatabaseHifzRepository(database, reinitializedUserRepo, authRepository)

        // Verify Student A's persisted data
        val persistedAssignA = reinitializedHifzRepo.getAssignmentById(assignA.id)
        assertNotNull("Student A assignment must persist across re-initialization", persistedAssignA)
        assertEquals(AssignmentStatus.APPROVED, persistedAssignA!!.status)
        assertEquals("Great job Student A", persistedAssignA.teacherReviewNotes)

        val persistedVerifiedA = database.verifiedProgressDao().getVerifiedProgressListForStudent(studentA.id)
        assertEquals(1, persistedVerifiedA.size)
        assertEquals(7, reinitializedHifzRepo.getVerifiedMemorizationAyahsCount(studentA.id))

        // Verify Student B's persisted data
        val persistedAssignB = reinitializedHifzRepo.getAssignmentById(assignB.id)
        assertNotNull("Student B assignment must persist across re-initialization", persistedAssignB)
        assertEquals(AssignmentStatus.REVISION_REQUESTED, persistedAssignB!!.status)
        assertEquals("Revise Ayah 2", persistedAssignB.teacherReviewNotes)

        val persistedVerifiedB = database.verifiedProgressDao().getVerifiedProgressListForStudent(studentB.id)
        assertTrue(persistedVerifiedB.isEmpty())
        assertEquals(0, reinitializedHifzRepo.getVerifiedMemorizationAyahsCount(studentB.id))
    }

    // --- SCENARIO 12: Security & Authorization Checks ---
    @Test
    fun testScenario12_SecurityAndAuthorizationChecks() = runTest {
        val teacherA = User(id = "user_teacher_a", name = "Teacher A", email = "teacher_a@hifz.com", role = UserRole.TEACHER, studentIds = listOf("user_student_a", "user_student_b"))
        val teacherB = User(id = "user_teacher_b", name = "Teacher B", email = "teacher_b@hifz.com", role = UserRole.TEACHER, studentIds = emptyList())
        val studentA = User(id = "user_student_a", name = "Student A", email = "student_a@hifz.com", role = UserRole.STUDENT, assignedTeacherId = "user_teacher_a")
        val studentB = User(id = "user_student_b", name = "Student B", email = "student_b@hifz.com", role = UserRole.STUDENT, assignedTeacherId = "user_teacher_a")

        authRepository.registerUser(teacherA, "Pass123!")
        authRepository.registerUser(teacherB, "Pass123!")
        authRepository.registerUser(studentA, "Pass123!")
        authRepository.registerUser(studentB, "Pass123!")
        userRepository.updateUser(teacherA)

        val assignA = hifzRepository.createAssignments(teacherA.id, listOf(studentA.id), 1, "Al-Fatihah", 1, 7, LogType.SABAQ, performingUser = teacherA).first()

        // 1. Student B attempting to submit Student A's assignment MUST throw SecurityException
        var secExThrownOnSubmit = false
        try {
            hifzRepository.submitAssignment(
                assignmentId = assignA.id,
                studentId = studentA.id,
                audioRecordingPath = "/sdcard/hack.m4a",
                notes = "Unauthorized submit",
                performingUser = studentB
            )
        } catch (_: SecurityException) {
            secExThrownOnSubmit = true
        }
        assertTrue("Student B submitting Student A's assignment must throw SecurityException", secExThrownOnSubmit)

        // 2. Student A attempting to evaluate submission MUST throw SecurityException
        var secExThrownOnEval = false
        try {
            hifzRepository.evaluateSubmission(
                assignmentId = assignA.id,
                teacherId = teacherA.id,
                isApproved = true,
                mistakes = emptyList(),
                feedback = "Self approval attempt",
                performingUser = studentA
            )
        } catch (_: SecurityException) {
            secExThrownOnEval = true
        }
        assertTrue("Student evaluating assignment must throw SecurityException", secExThrownOnEval)

        // 3. Unassigned Teacher B attempting to create assignment for Student A MUST throw SecurityException
        var secExThrownOnUnassignedTeacherCreate = false
        try {
            hifzRepository.createAssignments(
                teacherId = teacherB.id,
                studentIds = listOf(studentA.id),
                surahNumber = 114,
                surahName = "An-Nas",
                startAyah = 1,
                endAyah = 6,
                logType = LogType.SABAQ,
                performingUser = teacherB
            )
        } catch (_: SecurityException) {
            secExThrownOnUnassignedTeacherCreate = true
        }
        assertTrue("Unassigned teacher creating assignment for Student A must throw SecurityException", secExThrownOnUnassignedTeacherCreate)

        // 4. Unassigned Teacher B attempting to evaluate Student A's assignment MUST throw SecurityException
        var secExThrownOnUnassignedTeacherEval = false
        try {
            hifzRepository.evaluateSubmission(
                assignmentId = assignA.id,
                teacherId = teacherB.id,
                isApproved = true,
                mistakes = emptyList(),
                feedback = "Unassigned teacher eval",
                performingUser = teacherB
            )
        } catch (_: SecurityException) {
            secExThrownOnUnassignedTeacherEval = true
        }
        assertTrue("Unassigned teacher evaluating Student A's assignment must throw SecurityException", secExThrownOnUnassignedTeacherEval)

        // 5. Verify Student B querying assignments for Student A via student-specific query returns only Student B's assignments
        val studentBAssignments = hifzRepository.getAssignmentsForStudent(studentB.id).first()
        assertFalse("Student B query must not return Student A's assignments", studentBAssignments.any { it.id == assignA.id })
    }

    // --- FULL END-TO-END WORKFLOW (SCENARIOS 1 THROUGH 12 INTEGRATED PIPELINE) ---
    @Test
    fun testFullEndToEndWorkflow_Scenarios1Through12() = runTest {
        // [Scenario 1 & 2] Database setup & Teacher Manager
        val manager = database.userDao().getUserByEmail("manager@hifztracker.com")
        assertNotNull(manager)
        assertTrue(PasswordHasher.verifyPassword("Manager@123", manager!!.salt, manager.passwordHash))

        // [Scenario 3] Provision Teacher A, Student A, Student B
        val teacher = User("user_t1", "Teacher A", "teacher_a@hifz.com", UserRole.TEACHER, studentIds = listOf("user_s1", "user_s2"))
        val studentA = User("user_s1", "Student A", "student_a@hifz.com", UserRole.STUDENT, assignedTeacherId = "user_t1")
        val studentB = User("user_s2", "Student B", "student_b@hifz.com", UserRole.STUDENT, assignedTeacherId = "user_t1")
        authRepository.registerUser(teacher, "Pass123!")
        authRepository.registerUser(studentA, "Pass123!")
        authRepository.registerUser(studentB, "Pass123!")
        userRepository.updateUser(teacher)

        // [Scenario 4] Assign portions
        val assignA = hifzRepository.createAssignments("user_t1", listOf("user_s1"), 1, "Al-Fatihah", 1, 7, LogType.SABAQ, performingUser = teacher).first()
        val assignB = hifzRepository.createAssignments("user_t1", listOf("user_s2"), 112, "Al-Ikhlas", 1, 4, LogType.SABAQ, performingUser = teacher).first()

        // [Scenario 5] Validate assignment isolation
        val listA = hifzRepository.getAssignmentsForStudent("user_s1").first()
        val listB = hifzRepository.getAssignmentsForStudent("user_s2").first()
        assertEquals(1, listA.size)
        assertEquals(1, listB.size)
        assertEquals(assignA.id, listA.first().id)
        assertEquals(assignB.id, listB.first().id)

        // [Scenario 6] Student reading practice -> 0 verified count
        val ayahs = quranRepository.getAyahsForSurah(1).first()
        assertNotNull(ayahs)
        assertEquals(0, hifzRepository.getVerifiedMemorizationAyahsCount("user_s1"))

        // [Scenario 7] Student A submits claim
        val subA = hifzRepository.submitAssignment(assignA.id, "user_s1", "/rec/a.m4a", "Done Fatihah", studentA)
        assertTrue(subA)
        assertEquals(AssignmentStatus.SUBMITTED, hifzRepository.getAssignmentById(assignA.id)!!.status)

        // [Scenario 8 & 9] Teacher approves Student A -> Exact range verified (1:1-7)
        val evalA = hifzRepository.evaluateSubmission(assignA.id, "user_t1", true, emptyList(), "Approved", teacher)
        assertTrue(evalA)
        assertEquals(AssignmentStatus.APPROVED, hifzRepository.getAssignmentById(assignA.id)!!.status)
        assertEquals(7, hifzRepository.getVerifiedMemorizationAyahsCount("user_s1"))
        val verifiedA = database.verifiedProgressDao().getVerifiedProgressListForStudent("user_s1").first()
        assertEquals(1, verifiedA.surahNumber)
        assertEquals(1, verifiedA.startAyah)
        assertEquals(7, verifiedA.endAyah)

        // [Scenario 10] Student B submits claim -> Teacher requests revision
        hifzRepository.submitAssignment(assignB.id, "user_s2", "/rec/b.m4a", "Done Ikhlas", studentB)
        val evalB = hifzRepository.evaluateSubmission(assignB.id, "user_t1", false, emptyList(), "Needs revision on Ayah 2", teacher)
        assertTrue(evalB)
        assertEquals(AssignmentStatus.REVISION_REQUESTED, hifzRepository.getAssignmentById(assignB.id)!!.status)
        assertEquals(0, hifzRepository.getVerifiedMemorizationAyahsCount("user_s2"))

        // [Scenario 11] Database persistence across re-initialization
        val reinitRepo = DatabaseHifzRepository(database, userRepository, authRepository)
        assertEquals(7, reinitRepo.getVerifiedMemorizationAyahsCount("user_s1"))
        assertEquals(0, reinitRepo.getVerifiedMemorizationAyahsCount("user_s2"))
        assertEquals(AssignmentStatus.APPROVED, reinitRepo.getAssignmentById(assignA.id)!!.status)
        assertEquals(AssignmentStatus.REVISION_REQUESTED, reinitRepo.getAssignmentById(assignB.id)!!.status)

        // [Scenario 12] Security checks
        var secEx = false
        try {
            hifzRepository.submitAssignment(assignA.id, "user_s1", "/rec/hack.m4a", "Hack", studentB)
        } catch (_: SecurityException) {
            secEx = true
        }
        assertTrue(secEx)
    }

    @Test
    fun testStudentApprovalWorkflow() = runTest {
        val manager = User(id = "mgr_1", name = "Manager", email = "m@h.com", role = UserRole.TEACHER_MANAGER, status = "ACTIVE")
        val student = User(id = "std_new", name = "New Student", email = "new@h.com", role = UserRole.STUDENT, status = "PENDING")

        // 1. Initial registration state is PENDING
        assertTrue(student.isPending)
        assertFalse(student.isActive)
        assertFalse(student.isRejected)

        // Register student into repository
        authRepository.registerUser(student, "Pass1234")
        val savedStudent = userRepository.getUserById("std_new")
        assertNotNull(savedStudent)
        assertEquals("PENDING", savedStudent!!.status)
        assertTrue(savedStudent.isPending)

        // 2. Manager approves student -> Status becomes ACTIVE
        val approved = userRepository.updateStudentStatus("std_new", "ACTIVE", performingUser = manager)
        assertTrue(approved)
        val activeStudent = userRepository.getUserById("std_new")
        assertEquals("ACTIVE", activeStudent!!.status)
        assertTrue(activeStudent.isActive)

        // 3. Manager rejects another student -> Status becomes REJECTED
        val student2 = User(id = "std_rej", name = "Reject Me", email = "rej@h.com", role = UserRole.STUDENT, status = "PENDING")
        authRepository.registerUser(student2, "Pass1234")
        val rejected = userRepository.updateStudentStatus("std_rej", "REJECTED", performingUser = manager)
        assertTrue(rejected)
        val rejStudent = userRepository.getUserById("std_rej")
        assertEquals("REJECTED", rejStudent!!.status)
        assertTrue(rejStudent.isRejected)
        assertFalse(rejStudent.isActive)
    }

    @Test
    fun testTeacherPromotionWorkflow() = runTest {
        val manager = User(id = "mgr_1", name = "Manager", email = "m@h.com", role = UserRole.TEACHER_MANAGER, status = "ACTIVE")
        val candidate = User(id = "cand_1", name = "Candidate", email = "cand@h.com", role = UserRole.STUDENT, status = "ACTIVE")

        authRepository.registerUser(candidate, "Pass1234")

        // Promote candidate to TEACHER
        val promoted = userRepository.promoteToTeacher("cand_1", performingUser = manager)
        assertTrue(promoted)

        val updatedTeacher = userRepository.getUserById("cand_1")
        assertNotNull(updatedTeacher)
        assertEquals(UserRole.TEACHER, updatedTeacher!!.role)
        assertEquals("ACTIVE", updatedTeacher.status)
        assertTrue(updatedTeacher.isTeacher)
        assertTrue(updatedTeacher.isActive)
    }

    @Test
    fun testAutomaticStudentAssignmentLoadBalancing() = runTest {
        // Teacher 1 with 2 students
        val teacher1 = UserEntity(id = "t1", name = "Teacher 1", email = "t1@h.com", role = "TEACHER", status = "ACTIVE")
        // Teacher 2 with 0 students
        val teacher2 = UserEntity(id = "t2", name = "Teacher 2", email = "t2@h.com", role = "TEACHER", status = "ACTIVE")

        val s1 = UserEntity(id = "s1", name = "S1", email = "s1@h.com", role = "STUDENT", status = "ACTIVE", teacherId = "t1")
        val s2 = UserEntity(id = "s2", name = "S2", email = "s2@h.com", role = "STUDENT", status = "ACTIVE", teacherId = "t1")

        database.userDao().insertUsers(listOf(teacher1, teacher2, s1, s2))

        // New student registers with null assignedTeacherId -> Load balancing should pick Teacher 2
        val newStudent = User(id = "s_auto", name = "Auto Student", email = "auto@h.com", role = UserRole.STUDENT)
        val res = authRepository.registerUser(newStudent, "Pass1234")
        assertTrue(res.isSuccess)

        val registered = userRepository.getUserById("s_auto")
        assertNotNull(registered)
        assertEquals("t2", registered!!.assignedTeacherId) // Picked teacher with fewer students
    }

    @Test
    fun testManualReassignment() = runTest {
        val manager = User(id = "mgr_1", name = "Manager", email = "m@h.com", role = UserRole.TEACHER_MANAGER, status = "ACTIVE")
        val teacher1 = UserEntity(id = "t1", name = "Teacher 1", email = "t1@h.com", role = "TEACHER", status = "ACTIVE")
        val teacher2 = UserEntity(id = "t2", name = "Teacher 2", email = "t2@h.com", role = "TEACHER", status = "ACTIVE")
        val student = UserEntity(id = "std_reassign", name = "Reassign Me", email = "re@h.com", role = "STUDENT", status = "ACTIVE", teacherId = "t1")

        database.userDao().insertUsers(listOf(teacher1, teacher2, student))

        // Reassign student from t1 to t2
        val ok = userRepository.assignStudentToTeacher("std_reassign", "t2", performingUser = manager)
        assertTrue(ok)

        val reassignedStudent = userRepository.getUserById("std_reassign")
        assertEquals("t2", reassignedStudent!!.assignedTeacherId)
    }
}
