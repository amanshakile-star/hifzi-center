package com.example.myapplication

import com.example.myapplication.data.database.HafziDatabase
import com.example.myapplication.data.database.dao.AssignmentDao
import com.example.myapplication.data.database.dao.AuditLogDao
import com.example.myapplication.data.database.dao.HifzLogDao
import com.example.myapplication.data.database.dao.MistakeRecordDao
import com.example.myapplication.data.database.dao.RevisionScheduleDao
import com.example.myapplication.data.database.dao.StudentProfileDao
import com.example.myapplication.data.database.dao.SubmissionDao
import com.example.myapplication.data.database.dao.SyncQueueDao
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
import com.example.myapplication.data.database.entity.SyncQueueEntity
import com.example.myapplication.data.database.entity.TeacherReviewEntity
import com.example.myapplication.data.database.entity.UserEntity
import com.example.myapplication.data.database.entity.VerifiedProgressEntity
import com.example.myapplication.data.model.MistakeCategory
import com.example.myapplication.data.model.MistakeRecord
import com.example.myapplication.data.model.MistakeSeverity
import com.example.myapplication.data.remote.ApproveSubmissionParams
import com.example.myapplication.data.remote.CloudHafziRepository
import com.example.myapplication.data.remote.FirebaseStorageManager
import com.example.myapplication.data.remote.dto.AssignmentDto
import com.example.myapplication.data.remote.dto.ProfileDto
import com.example.myapplication.data.remote.dto.StudentProfileDto
import com.example.myapplication.data.remote.dto.SubmissionDto
import com.example.myapplication.data.repository.DatabaseHifzRepository
import com.example.myapplication.data.repository.DatabaseUserRepository
import com.example.myapplication.data.source.MockData
import com.example.myapplication.data.sync.HafziSyncEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PhasesBcdWorkflowTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private open class TestInMemoryDatabase : HafziDatabase() {
        override fun createInvalidationTracker(): androidx.room.InvalidationTracker {
            @Suppress("DEPRECATION")
            return object : androidx.room.InvalidationTracker(
                this@TestInMemoryDatabase,
                "users", "student_profiles", "assignments", "submissions",
                "teacher_reviews", "mistake_records", "verified_progress",
                "audit_logs", "hifz_logs", "revision_schedules", "sync_queue"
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
        val syncQueueMap = MutableStateFlow<Map<String, SyncQueueEntity>>(emptyMap())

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
            override fun getAllAssignments(): Flow<List<AssignmentEntity>> = assignmentsMap.map { it.values.toList() }
            override suspend fun getAllAssignmentsList(): List<AssignmentEntity> = assignmentsMap.value.values.toList()
            override fun getAssignmentsForStudent(studentId: String): Flow<List<AssignmentEntity>> = assignmentsMap.map { map -> map.values.filter { it.studentId == studentId } }
            override suspend fun getAssignmentsListForStudent(studentId: String): List<AssignmentEntity> = assignmentsMap.value.values.filter { it.studentId == studentId }
            override fun getAssignmentsForTeacher(teacherId: String): Flow<List<AssignmentEntity>> = assignmentsMap.map { map -> map.values.filter { it.teacherId == teacherId } }
            override suspend fun getAssignmentById(id: String): AssignmentEntity? = assignmentsMap.value[id]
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
            override fun getAllSubmissions(): Flow<List<SubmissionEntity>> = submissionsMap.map { it.values.toList() }
            override fun getSubmissionsForStudent(studentId: String): Flow<List<SubmissionEntity>> = submissionsMap.map { map -> map.values.filter { it.studentId == studentId } }
            override suspend fun getSubmissionsForAssignment(assignmentId: String): List<SubmissionEntity> = submissionsMap.value.values.filter { it.assignmentId == assignmentId }
            override suspend fun getSubmissionById(id: String): SubmissionEntity? = submissionsMap.value[id]
            override suspend fun insertSubmission(submission: SubmissionEntity) { submissionsMap.value = submissionsMap.value + (submission.id to submission) }
            override suspend fun updateSubmission(submission: SubmissionEntity) { submissionsMap.value = submissionsMap.value + (submission.id to submission) }
        }

        private val _teacherReviewDao = object : TeacherReviewDao {
            override suspend fun getReviewBySubmissionId(submissionId: String): TeacherReviewEntity? = reviewsMap.value.values.find { it.submissionId == submissionId }
            override suspend fun getReviewByAssignmentId(assignmentId: String): TeacherReviewEntity? = reviewsMap.value.values.find { it.assignmentId == assignmentId }
            override suspend fun getReviewByLogId(logId: String): TeacherReviewEntity? = reviewsMap.value.values.find { it.logId == logId }
            override fun getReviewsForStudent(studentId: String): Flow<List<TeacherReviewEntity>> = reviewsMap.map { map -> map.values.filter { it.studentId == studentId } }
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
            override suspend fun deleteMistakesForAssignment(assignmentId: String) {
                val curr = mistakesMap.value.filterValues { it.assignmentId != assignmentId }
                mistakesMap.value = curr
            }
            override suspend fun deleteMistakesForLog(logId: String) {
                val curr = mistakesMap.value.filterValues { it.logId != logId }
                mistakesMap.value = curr
            }
        }

        private val _verifiedProgressDao = object : VerifiedProgressDao {
            override fun getVerifiedProgressForStudent(studentId: String): Flow<List<VerifiedProgressEntity>> = verifiedProgressMap.map { map -> map.values.filter { it.studentId == studentId } }
            override suspend fun getVerifiedProgressListForStudent(studentId: String): List<VerifiedProgressEntity> = verifiedProgressMap.value.values.filter { it.studentId == studentId }
            override suspend fun getVerifiedPortion(studentId: String, surahNumber: Int, startAyah: Int, endAyah: Int): VerifiedProgressEntity? = verifiedProgressMap.value.values.find { it.studentId == studentId && it.surahNumber == surahNumber && it.startAyah <= startAyah && it.endAyah >= endAyah }
            override suspend fun insertVerifiedProgress(progress: VerifiedProgressEntity) { verifiedProgressMap.value = verifiedProgressMap.value + (progress.id to progress) }
            override suspend fun insertVerifiedProgressList(progressList: List<VerifiedProgressEntity>) {
                val curr = verifiedProgressMap.value.toMutableMap()
                progressList.forEach { curr[it.id] = it }
                verifiedProgressMap.value = curr
            }
        }

        private val _auditLogDao = object : AuditLogDao {
            override fun getAllLogs(): Flow<List<AuditLogEntity>> = auditLogsMap.map { it.values.toList() }
            override suspend fun getAllLogsList(): List<AuditLogEntity> = auditLogsMap.value.values.toList()
            override suspend fun insertLog(log: AuditLogEntity) { auditLogsMap.value = auditLogsMap.value + (log.id to log) }
        }

        private val _hifzLogDao = object : HifzLogDao {
            override fun getAllLogs(): Flow<List<HifzLogEntity>> = hifzLogsMap.map { it.values.toList() }
            override suspend fun getAllLogsList(): List<HifzLogEntity> = hifzLogsMap.value.values.toList()
            override fun getLogsForStudent(studentId: String): Flow<List<HifzLogEntity>> = hifzLogsMap.map { map -> map.values.filter { it.studentId == studentId } }
            override suspend fun getLogsListForStudent(studentId: String): List<HifzLogEntity> = hifzLogsMap.map { map -> map.values.filter { it.studentId == studentId } }.first()
            override fun getLogsForTeacher(teacherId: String): Flow<List<HifzLogEntity>> = hifzLogsMap.map { map -> map.values.filter { it.teacherId == teacherId } }
            override suspend fun getLogById(id: String): HifzLogEntity? = hifzLogsMap.value[id]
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
            override fun getAllSchedules(): Flow<List<RevisionScheduleEntity>> = schedulesMap.map { it.values.toList() }
            override fun getScheduleForStudent(studentId: String): Flow<RevisionScheduleEntity?> = schedulesMap.map { map -> map.values.find { it.studentId == studentId } }
            override suspend fun getScheduleForStudentOnce(studentId: String): RevisionScheduleEntity? = schedulesMap.value.values.find { it.studentId == studentId }
            override suspend fun insertSchedule(schedule: RevisionScheduleEntity) { schedulesMap.value = schedulesMap.value + (schedule.id to schedule) }
            override suspend fun insertSchedules(schedules: List<RevisionScheduleEntity>) {
                val curr = schedulesMap.value.toMutableMap()
                schedules.forEach { curr[it.id] = it }
                schedulesMap.value = curr
            }
            override suspend fun updateSchedule(schedule: RevisionScheduleEntity) { schedulesMap.value = schedulesMap.value + (schedule.id to schedule) }
        }

        private val _syncQueueDao = object : SyncQueueDao {
            override suspend fun getPendingSyncItems(): List<SyncQueueEntity> = syncQueueMap.value.values.filter { it.status == "PENDING" || it.status == "SYNCING" }
            override fun getAllSyncItems(): Flow<List<SyncQueueEntity>> = syncQueueMap.map { it.values.toList() }
            override suspend fun getSyncItemsByStatus(status: String): List<SyncQueueEntity> = syncQueueMap.value.values.filter { it.status == status }
            override suspend fun insertSyncItem(item: SyncQueueEntity) { syncQueueMap.value = syncQueueMap.value + (item.id to item) }
            override suspend fun insertSyncItems(items: List<SyncQueueEntity>) {
                val curr = syncQueueMap.value.toMutableMap()
                items.forEach { curr[it.id] = it }
                syncQueueMap.value = curr
            }
            override suspend fun updateSyncItemStatus(id: String, status: String, retryCount: Int) {
                syncQueueMap.value[id]?.let {
                    syncQueueMap.value = syncQueueMap.value + (id to it.copy(status = status, retryCount = retryCount))
                }
            }
            override suspend fun deleteSyncItem(id: String) { syncQueueMap.value = syncQueueMap.value - id }
            override suspend fun getSyncItemCount(): Int = syncQueueMap.value.size
            override suspend fun clearSyncedItems() {
                val curr = syncQueueMap.value.filterValues { it.status != "SYNCED" }
                syncQueueMap.value = curr
            }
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
        override fun syncQueueDao(): SyncQueueDao = _syncQueueDao
    }

    private class TestCloudHafziRepository : CloudHafziRepository() {
        var pushedAssignments = mutableListOf<AssignmentDto>()
        var pushedSubmissions = mutableListOf<SubmissionDto>()
        var approvedRpcCalls = mutableListOf<ApproveSubmissionParams>()

        var mockProfile: ProfileDto? = null
        var mockStudentProfile: StudentProfileDto? = null
        var mockAssignments = mutableListOf<AssignmentDto>()

        override suspend fun fetchProfile(userId: String, database: HafziDatabase?): ProfileDto? {
            val prof = mockProfile
            if (prof != null && database != null) {
                database.userDao().insertUser(
                    UserEntity(
                        id = prof.id,
                        email = prof.email,
                        passwordHash = "hash",
                        salt = "salt",
                        name = prof.name,
                        role = prof.role,
                        teacherId = prof.assignedTeacherId,
                        phoneNumber = prof.phoneNumber ?: ""
                    )
                )
            }
            return prof
        }

        override suspend fun fetchStudentProfile(userId: String, database: HafziDatabase?): StudentProfileDto? {
            val prof = mockStudentProfile
            if (prof != null && database != null) {
                database.studentProfileDao().insertProfile(
                    StudentProfileEntity(
                        userId = prof.userId,
                        assignedTeacherId = prof.assignedTeacherId,
                        targetSabaq = prof.targetSabaq,
                        targetSabqi = prof.targetSabqi,
                        targetManzil = prof.targetManzil,
                        currentJuz = prof.currentJuz,
                        currentSurahNumber = prof.currentSurahNumber,
                        currentAyahNumber = prof.currentAyahNumber,
                        assignedGroup = prof.assignedGroup,
                        totalAyahsMemorized = prof.totalAyahsMemorized,
                        totalSurahsCompleted = prof.totalSurahsCompleted
                    )
                )
            }
            return prof
        }

        override suspend fun fetchAssignmentsForStudent(studentId: String, database: HafziDatabase?): List<AssignmentDto> {
            val list = mockAssignments.filter { it.studentId == studentId }
            if (list.isNotEmpty() && database != null) {
                database.assignmentDao().insertAssignments(
                    list.map {
                        AssignmentEntity(
                            id = it.id,
                            studentId = it.studentId,
                            teacherId = it.teacherId,
                            surahNumber = it.surahNumber,
                            surahName = it.surahName,
                            startAyah = it.startAyah,
                            endAyah = it.endAyah,
                            logType = it.logType,
                            createdTimestamp = it.createdTimestamp,
                            dueDateTimestamp = it.dueDateTimestamp,
                            status = it.status,
                            notes = it.notes ?: ""
                        )
                    }
                )
            }
            return list
        }

        override suspend fun fetchAssignmentsForTeacher(teacherId: String, database: HafziDatabase?): List<AssignmentDto> {
            val list = mockAssignments.filter { it.teacherId == teacherId }
            if (list.isNotEmpty() && database != null) {
                database.assignmentDao().insertAssignments(
                    list.map {
                        AssignmentEntity(
                            id = it.id,
                            studentId = it.studentId,
                            teacherId = it.teacherId,
                            surahNumber = it.surahNumber,
                            surahName = it.surahName,
                            startAyah = it.startAyah,
                            endAyah = it.endAyah,
                            logType = it.logType,
                            createdTimestamp = it.createdTimestamp,
                            dueDateTimestamp = it.dueDateTimestamp,
                            status = it.status,
                            notes = it.notes ?: ""
                        )
                    }
                )
            }
            return list
        }

        override suspend fun pushAssignment(dto: AssignmentDto) {
            pushedAssignments.add(dto)
        }

        override suspend fun pushSubmission(dto: SubmissionDto) {
            pushedSubmissions.add(dto)
        }

        override suspend fun approveSubmissionAndVerify(
            submissionId: String,
            rating: Int,
            grade: String,
            comments: String?,
            mistakesJson: String?,
            assignmentId: String?,
            teacherId: String?,
            feedback: String?
        ) {
            approvedRpcCalls.add(
                ApproveSubmissionParams(
                    submissionId = submissionId,
                    rating = rating,
                    grade = grade,
                    comments = comments ?: feedback,
                    mistakesJson = mistakesJson ?: "[]",
                    assignmentId = assignmentId,
                    teacherId = teacherId,
                    feedback = feedback
                )
            )
        }
    }

    private class TestStorageManager : FirebaseStorageManager(storageProvider = { error("unused in test") }) {
        var uploadedFiles = mutableMapOf<String, String>()

        override suspend fun uploadStudentRecitationAudio(studentId: String, localFilePath: String): String {
            val remoteUrl = "https://firebasestorage.googleapis.com/v0/b/hifzi-tracker.appspot.com/o/recitations%2F$studentId%2Faudio_uploaded.mp3"
            uploadedFiles[localFilePath] = remoteUrl
            return remoteUrl
        }

        override suspend fun uploadTeacherFeedbackAudio(teacherId: String, localFilePath: String): String {
            val remoteUrl = "https://firebasestorage.googleapis.com/v0/b/hifzi-tracker.appspot.com/o/feedback%2F$teacherId%2Faudio_uploaded.mp3"
            uploadedFiles[localFilePath] = remoteUrl
            return remoteUrl
        }
    }

    @Test
    fun testProfileAndStudentProfileReadsAndRoomCaching() = runTest {
        val db = TestInMemoryDatabase()
        val mockCloud = TestCloudHafziRepository()

        mockCloud.mockProfile = ProfileDto(
            id = "user_student_100",
            email = "student100@hafzi.org",
            name = "Student 100",
            role = "STUDENT"
        )
        mockCloud.mockStudentProfile = StudentProfileDto(
            userId = "user_student_100",
            targetSabaq = "2 Pages",
            targetSabqi = "1 Juz",
            targetManzil = "2 Juz"
        )

        // Directly execute fetch & cache
        mockCloud.fetchProfile("user_student_100", db)
        mockCloud.fetchStudentProfile("user_student_100", db)

        val userRepo = DatabaseUserRepository(
            database = db,
            cloudHafziRepository = mockCloud
        )

        // Read user profile
        val user = userRepo.getUserById("user_student_100")
        assertNotNull(user)
        assertEquals("Student 100", user?.name)

        // Check local Room cache
        val cachedUser = db.userDao().getUserById("user_student_100")
        assertNotNull(cachedUser)
        assertEquals("student100@hafzi.org", cachedUser?.email)

        val cachedProfile = db.studentProfileDao().getProfileByUserId("user_student_100")
        assertNotNull(cachedProfile)
        assertEquals("2 Pages", cachedProfile?.targetSabaq)
    }

    @Test
    fun testAssignmentReadsAndRoomCaching() = runTest {
        val db = TestInMemoryDatabase()
        val mockCloud = TestCloudHafziRepository()

        mockCloud.mockAssignments.add(
            AssignmentDto(
                id = "assign_test_101",
                studentId = "std_200",
                teacherId = "tch_100",
                surahNumber = 2,
                surahName = "Al-Baqarah",
                startAyah = 1,
                endAyah = 5,
                logType = "SABAQ",
                status = "ASSIGNED"
            )
        )

        val hifzRepo = DatabaseHifzRepository(
            database = db,
            cloudHafziRepository = mockCloud
        )

        val assignmentsFlow = hifzRepo.getAssignmentsForStudent("std_200")
        val assignments = assignmentsFlow.first()

        assertEquals(1, assignments.size)
        assertEquals("Al-Baqarah", assignments[0].surahName)

        // Check Room local SQLite cache
        val cachedAssign = db.assignmentDao().getAssignmentById("assign_test_101")
        assertNotNull(cachedAssign)
        assertEquals("std_200", cachedAssign?.studentId)
    }

    @Test
    fun testStudentSubmissionLocalWriteAndOfflineQueueSync() = runTest {
        val db = TestInMemoryDatabase()
        val mockCloud = TestCloudHafziRepository()
        val mockStorage = TestStorageManager()

        // Seed users
        db.userDao().insertUser(
            UserEntity(id = "std_500", email = "std500@hafzi.org", passwordHash = "hash", salt = "salt", name = "Student 500", role = "STUDENT", teacherId = "tch_500")
        )
        db.userDao().insertUser(
            UserEntity(id = "tch_500", email = "tch500@hafzi.org", passwordHash = "hash", salt = "salt", name = "Teacher 500", role = "TEACHER", studentIdsJson = "[\"std_500\"]")
        )

        // Seed initial assignment
        val initialAssign = AssignmentEntity(
            id = "assign_sub_500",
            studentId = "std_500",
            teacherId = "tch_500",
            surahNumber = 1,
            surahName = "Al-Fatihah",
            startAyah = 1,
            endAyah = 7,
            logType = "SABAQ",
            createdTimestamp = System.currentTimeMillis(),
            status = "ASSIGNED",
            notes = "Read with Tajweed"
        )
        db.assignmentDao().insertAssignment(initialAssign)

        val userRepo = DatabaseUserRepository(database = db, cloudHafziRepository = mockCloud)
        val hifzRepo = DatabaseHifzRepository(
            database = db,
            userRepository = userRepo,
            cloudHafziRepository = mockCloud
        )

        val studentUser = MockData.student1.copy(id = "std_500")

        // Student submits locally
        val submitted = hifzRepo.submitAssignment(
            assignmentId = "assign_sub_500",
            studentId = "std_500",
            audioRecordingPath = "/local/path/recitation.mp3",
            notes = "Completed recitation",
            performingUser = studentUser
        )

        assertTrue(submitted)

        // Verify local Room SQLite write
        val updatedAssign = db.assignmentDao().getAssignmentById("assign_sub_500")
        assertNotNull(updatedAssign)
        assertEquals("SUBMITTED", updatedAssign?.status)

        val submissions = db.submissionDao().getSubmissionsForAssignment("assign_sub_500")
        assertEquals(1, submissions.size)
        assertEquals("/local/path/recitation.mp3", submissions[0].audioPath)

        // Verify pending sync items in SyncQueueDao
        val pendingSync = db.syncQueueDao().getPendingSyncItems()
        assertTrue(pendingSync.isNotEmpty())

        // Execute background sync processing
        HafziSyncEngine.performSync(db, mockStorage, mockCloud)

        // Verify storage upload to recitation folder
        assertTrue(mockStorage.uploadedFiles.containsKey("/local/path/recitation.mp3"))

        // Verify DTO pushed to Cloud repository
        assertEquals(1, mockCloud.pushedSubmissions.size)
        val pushedSub = mockCloud.pushedSubmissions[0]
        assertTrue(pushedSub.audioRecordingUrl?.contains("recitations") == true)

        // Strictly verify direct client write to verified_progress did NOT occur
        val progress = db.verifiedProgressDao().getVerifiedProgressListForStudent("std_500")
        assertTrue(progress.isEmpty())
    }

    @Test
    fun testTeacherReviewApprovalRoutesThroughRpcProcedure() = runTest {
        val db = TestInMemoryDatabase()
        val mockCloud = TestCloudHafziRepository()

        // Seed users
        db.userDao().insertUser(
            UserEntity(id = "std_700", email = "std700@hafzi.org", passwordHash = "hash", salt = "salt", name = "Student 700", role = "STUDENT", teacherId = "tch_700")
        )
        db.userDao().insertUser(
            UserEntity(id = "tch_700", email = "tch700@hafzi.org", passwordHash = "hash", salt = "salt", name = "Teacher 700", role = "TEACHER", studentIdsJson = "[\"std_700\"]")
        )

        // Seed assignment and submission
        val assign = AssignmentEntity(
            id = "assign_rev_700",
            studentId = "std_700",
            teacherId = "tch_700",
            surahNumber = 112,
            surahName = "Al-Ikhlas",
            startAyah = 1,
            endAyah = 4,
            logType = "SABAQ",
            createdTimestamp = System.currentTimeMillis(),
            status = "SUBMITTED",
            notes = ""
        )
        db.assignmentDao().insertAssignment(assign)

        val sub = SubmissionEntity(
            id = "sub_700",
            assignmentId = "assign_rev_700",
            studentId = "std_700",
            teacherId = "tch_700",
            surahNumber = 112,
            surahName = "Al-Ikhlas",
            startAyah = 1,
            endAyah = 4,
            logType = "SABAQ",
            submissionTimestamp = System.currentTimeMillis(),
            status = "SUBMITTED"
        )
        db.submissionDao().insertSubmission(sub)

        val userRepo = DatabaseUserRepository(database = db, cloudHafziRepository = mockCloud)
        val hifzRepo = DatabaseHifzRepository(
            database = db,
            userRepository = userRepo,
            cloudHafziRepository = mockCloud
        )

        val teacherUser = MockData.teacher1.copy(id = "tch_700", role = com.example.myapplication.data.model.UserRole.TEACHER)

        // Teacher approves submission
        val evaluated = hifzRepo.evaluateSubmission(
            assignmentId = "assign_rev_700",
            teacherId = "tch_700",
            isApproved = true,
            mistakes = emptyList(),
            feedback = "Excellent recitation!",
            performingUser = teacherUser
        )

        assertTrue(evaluated)

        // Verify local status updated
        val updatedAssign = db.assignmentDao().getAssignmentById("assign_rev_700")
        assertEquals("APPROVED", updatedAssign?.status)

        // Verify local verified_progress updated
        val localProgress = db.verifiedProgressDao().getVerifiedProgressListForStudent("std_700")
        assertEquals(1, localProgress.size)
        assertEquals(112, localProgress[0].surahNumber)

        // Verify RPC procedure approve_submission_and_verify was enqueued in sync queue
        val pendingSync = db.syncQueueDao().getPendingSyncItems()
        val rpcSyncItem = pendingSync.find { it.operation == "APPROVE_RPC" }
        assertNotNull(rpcSyncItem)

        // Process sync item
        if (rpcSyncItem != null) {
            mockCloud.pushSyncItem(rpcSyncItem)
        }

        // Verify CloudHafziRepository invoked approve_submission_and_verify RPC
        assertEquals(1, mockCloud.approvedRpcCalls.size)
        val rpcParams = mockCloud.approvedRpcCalls[0]
        assertEquals("sub_700", rpcParams.submissionId)
        assertEquals("Excellent recitation!", rpcParams.comments)
    }

    @Test
    fun testTeacherRevisionRequestLeavesVerifiedProgressUntouched() = runTest {
        val db = TestInMemoryDatabase()
        val mockCloud = TestCloudHafziRepository()

        // Seed users
        db.userDao().insertUser(
            UserEntity(id = "std_800", email = "std800@hafzi.org", passwordHash = "hash", salt = "salt", name = "Student 800", role = "STUDENT", teacherId = "tch_800")
        )
        db.userDao().insertUser(
            UserEntity(id = "tch_800", email = "tch800@hafzi.org", passwordHash = "hash", salt = "salt", name = "Teacher 800", role = "TEACHER", studentIdsJson = "[\"std_800\"]")
        )

        val assign = AssignmentEntity(
            id = "assign_rev_800",
            studentId = "std_800",
            teacherId = "tch_800",
            surahNumber = 113,
            surahName = "Al-Falaq",
            startAyah = 1,
            endAyah = 5,
            logType = "SABAQ",
            createdTimestamp = System.currentTimeMillis(),
            status = "SUBMITTED",
            notes = ""
        )
        db.assignmentDao().insertAssignment(assign)

        val sub = SubmissionEntity(
            id = "sub_800",
            assignmentId = "assign_rev_800",
            studentId = "std_800",
            teacherId = "tch_800",
            surahNumber = 113,
            surahName = "Al-Falaq",
            startAyah = 1,
            endAyah = 5,
            logType = "SABAQ",
            submissionTimestamp = System.currentTimeMillis(),
            status = "SUBMITTED"
        )
        db.submissionDao().insertSubmission(sub)

        val userRepo = DatabaseUserRepository(database = db, cloudHafziRepository = mockCloud)
        val hifzRepo = DatabaseHifzRepository(
            database = db,
            userRepository = userRepo,
            cloudHafziRepository = mockCloud
        )

        val teacherUser = MockData.teacher1.copy(id = "tch_800", role = com.example.myapplication.data.model.UserRole.TEACHER)

        val mistake = MistakeRecord(
            id = "mstk_800",
            category = MistakeCategory.OMISSION,
            surahNumber = 113,
            ayahNumber = 3,
            severity = MistakeSeverity.MAJOR,
            note = "Missed word in Ayah 3"
        )

        // Teacher requests revision (isApproved = false)
        val evaluated = hifzRepo.evaluateSubmission(
            assignmentId = "assign_rev_800",
            teacherId = "tch_800",
            isApproved = false,
            mistakes = listOf(mistake),
            feedback = "Please repeat Ayah 3 and submit again.",
            performingUser = teacherUser
        )

        assertTrue(evaluated)

        // Verify status is REVISION_REQUESTED
        val updatedAssign = db.assignmentDao().getAssignmentById("assign_rev_800")
        assertEquals("REVISION_REQUESTED", updatedAssign?.status)

        // Verify verified_progress remains UNTOUCHED
        val progress = db.verifiedProgressDao().getVerifiedProgressListForStudent("std_800")
        assertTrue(progress.isEmpty())

        // Verify RPC approve_submission_and_verify was NOT enqueued
        val pendingSync = db.syncQueueDao().getPendingSyncItems()
        val rpcSyncItem = pendingSync.find { it.operation == "APPROVE_RPC" }
        assertNull(rpcSyncItem)
        assertEquals(0, mockCloud.approvedRpcCalls.size)
    }
}
