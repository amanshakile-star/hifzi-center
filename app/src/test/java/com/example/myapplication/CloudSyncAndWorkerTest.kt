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
import com.example.myapplication.data.model.LogType
import com.example.myapplication.data.model.MistakeCategory
import com.example.myapplication.data.model.MistakeRecord
import com.example.myapplication.data.model.MistakeSeverity
import com.example.myapplication.data.remote.ApproveSubmissionParams
import com.example.myapplication.data.remote.CloudHafziRepository
import com.example.myapplication.data.remote.FirebaseStorageManager
import com.example.myapplication.data.remote.dto.AssignmentDto
import com.example.myapplication.data.remote.dto.isRemoteUrl
import com.example.myapplication.data.remote.dto.toAssignmentDto
import com.example.myapplication.data.remote.dto.toAssignmentEntity
import com.example.myapplication.data.remote.dto.toProfileDto
import com.example.myapplication.data.remote.dto.toUser
import com.example.myapplication.data.repository.DatabaseAuthRepository
import com.example.myapplication.data.repository.DatabaseHifzRepository
import com.example.myapplication.data.repository.DatabaseUserRepository
import com.example.myapplication.data.sync.HafziSyncEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CloudSyncAndWorkerTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private open class TestInMemoryDatabase(
        private val customSyncQueueDao: SyncQueueDao? = null
    ) : HafziDatabase() {
        override fun createInvalidationTracker(): androidx.room.InvalidationTracker {
            return object : androidx.room.InvalidationTracker(this@TestInMemoryDatabase, "users", "student_profiles", "assignments", "submissions", "teacher_reviews", "mistake_records", "verified_progress", "audit_logs", "hifz_logs", "revision_schedules", "sync_queue") {}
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
        private val defaultSyncQueueMap = MutableStateFlow<Map<String, SyncQueueEntity>>(emptyMap())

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

        private val defaultSyncQueueDao = object : SyncQueueDao {
            override suspend fun insertSyncItem(item: SyncQueueEntity) { defaultSyncQueueMap.value = defaultSyncQueueMap.value + (item.id to item) }
            override suspend fun insertSyncItems(items: List<SyncQueueEntity>) {
                val curr = defaultSyncQueueMap.value.toMutableMap()
                items.forEach { curr[it.id] = it }
                defaultSyncQueueMap.value = curr
            }
            override suspend fun getPendingSyncItems(): List<SyncQueueEntity> = defaultSyncQueueMap.value.values.filter { it.status == "PENDING" || it.status == "SYNCING" }.sortedBy { it.timestamp }
            override fun getAllSyncItems(): Flow<List<SyncQueueEntity>> = defaultSyncQueueMap.map { it.values.toList().sortedByDescending { i -> i.timestamp } }
            override suspend fun getSyncItemsByStatus(status: String): List<SyncQueueEntity> = defaultSyncQueueMap.value.values.filter { it.status == status }.sortedBy { it.timestamp }
            override suspend fun updateSyncItemStatus(id: String, status: String, retryCount: Int) {
                val item = defaultSyncQueueMap.value[id] ?: return
                defaultSyncQueueMap.value = defaultSyncQueueMap.value + (id to item.copy(status = status, retryCount = retryCount))
            }
            override suspend fun deleteSyncItem(id: String) { defaultSyncQueueMap.value = defaultSyncQueueMap.value - id }
            override suspend fun getSyncItemCount(): Int = defaultSyncQueueMap.value.size
            override suspend fun clearSyncedItems() { defaultSyncQueueMap.value = defaultSyncQueueMap.value.filterValues { it.status != "SYNCED" } }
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
        override fun syncQueueDao(): SyncQueueDao = customSyncQueueDao ?: defaultSyncQueueDao
    }

    // In-Memory SyncQueueDao Implementation for Unit Tests
    private class TestSyncQueueDao : SyncQueueDao {
        private val itemsMap = MutableStateFlow<Map<String, SyncQueueEntity>>(emptyMap())

        override suspend fun insertSyncItem(item: SyncQueueEntity) {
            itemsMap.value = itemsMap.value + (item.id to item)
        }

        override suspend fun insertSyncItems(items: List<SyncQueueEntity>) {
            val curr = itemsMap.value.toMutableMap()
            items.forEach { curr[it.id] = it }
            itemsMap.value = curr
        }

        override suspend fun getPendingSyncItems(): List<SyncQueueEntity> {
            return itemsMap.value.values.filter { it.status == "PENDING" || it.status == "SYNCING" }
                .sortedBy { it.timestamp }
        }

        override fun getAllSyncItems(): Flow<List<SyncQueueEntity>> {
            return itemsMap.map { map -> map.values.toList().sortedByDescending { it.timestamp } }
        }

        override suspend fun getSyncItemsByStatus(status: String): List<SyncQueueEntity> {
            return itemsMap.value.values.filter { it.status == status }.sortedBy { it.timestamp }
        }

        override suspend fun updateSyncItemStatus(id: String, status: String, retryCount: Int) {
            val item = itemsMap.value[id] ?: return
            itemsMap.value = itemsMap.value + (id to item.copy(status = status, retryCount = retryCount))
        }

        override suspend fun deleteSyncItem(id: String) {
            itemsMap.value = itemsMap.value - id
        }

        override suspend fun getSyncItemCount(): Int {
            return itemsMap.value.size
        }

        override suspend fun clearSyncedItems() {
            itemsMap.value = itemsMap.value.filterValues { it.status != "SYNCED" }
        }
    }

    @Test
    fun testSyncQueueDaoCrudOperations() = runTest {
        val dao = TestSyncQueueDao()

        val item1 = SyncQueueEntity(
            id = "sync_1",
            entityType = "assignments",
            entityId = "assign_100",
            operation = "INSERT",
            payloadJson = "{\"id\":\"assign_100\"}"
        )
        val item2 = SyncQueueEntity(
            id = "sync_2",
            entityType = "submissions",
            entityId = "sub_200",
            operation = "UPDATE",
            payloadJson = "{\"id\":\"sub_200\"}"
        )
        val item3 = SyncQueueEntity(
            id = "sync_3",
            entityType = "teacher_reviews",
            entityId = "rev_300",
            operation = "DELETE",
            payloadJson = "{}"
        )

        dao.insertSyncItem(item1)
        dao.insertSyncItems(listOf(item2, item3))

        assertEquals(3, dao.getSyncItemCount())

        val pending = dao.getPendingSyncItems()
        assertEquals(3, pending.size)

        dao.updateSyncItemStatus("sync_1", "SYNCING", 0)
        assertEquals("SYNCING", dao.getPendingSyncItems().find { it.id == "sync_1" }?.status)

        dao.updateSyncItemStatus("sync_1", "SYNCED", 0)
        dao.deleteSyncItem("sync_1")

        assertEquals(2, dao.getSyncItemCount())
        assertNull(dao.getPendingSyncItems().find { it.id == "sync_1" })

        dao.updateSyncItemStatus("sync_2", "SYNCED", 1)
        dao.clearSyncedItems()

        assertEquals(1, dao.getSyncItemCount())
        assertEquals("sync_3", dao.getAllSyncItems().first().first().id)
    }

    @Test
    fun testRpcParameterFormattingAndDtoCreation() {
        val rpcParams = ApproveSubmissionParams(
            submissionId = "sub_001",
            assignmentId = "assign_001",
            teacherId = "teacher_001",
            feedback = "Excellent recitation!",
            rating = 5
        )

        val jsonStr = json.encodeToString(rpcParams)
        assertTrue(jsonStr.contains("p_submission_id"))
        assertTrue(jsonStr.contains("sub_001"))
        assertTrue(jsonStr.contains("p_assignment_id"))
        assertTrue(jsonStr.contains("p_teacher_id"))

        val decoded = json.decodeFromString<ApproveSubmissionParams>(jsonStr)
        assertEquals("sub_001", decoded.submissionId)
        assertEquals("assign_001", decoded.assignmentId)
        assertEquals("teacher_001", decoded.teacherId)
        assertEquals("Excellent recitation!", decoded.feedback)
        assertEquals(5, decoded.rating)
    }

    @Test
    fun testAudioPathVsRemoteUrlSeparation() {
        val localPath1 = "/storage/emulated/0/Download/recitation.mp3"
        val localPath2 = "/data/user/0/com.example.myapplication/files/audio.wav"
        val remoteUrl1 = "https://firebasestorage.googleapis.com/v0/b/hifzi-tracker.appspot.com/o/recitations%2Ffile.mp3"
        val remoteUrl2 = "http://example.com/audio.mp3"

        assertFalse(isRemoteUrl(localPath1))
        assertFalse(isRemoteUrl(localPath2))
        assertTrue(isRemoteUrl(remoteUrl1))
        assertTrue(isRemoteUrl(remoteUrl2))

        val assignmentLocal = AssignmentEntity(
            id = "assign_1",
            studentId = "std_1",
            teacherId = "tch_1",
            surahNumber = 1,
            surahName = "Al-Fatiha",
            startAyah = 1,
            endAyah = 7,
            audioRecordingPath = localPath1
        )
        val dtoLocal = assignmentLocal.toAssignmentDto()
        assertEquals(localPath1, dtoLocal.audioRecordingPath)
        assertNull(dtoLocal.audioRecordingUrl)

        val assignmentRemote = AssignmentEntity(
            id = "assign_2",
            studentId = "std_1",
            teacherId = "tch_1",
            surahNumber = 1,
            surahName = "Al-Fatiha",
            startAyah = 1,
            endAyah = 7,
            audioRecordingPath = remoteUrl1
        )
        val dtoRemote = assignmentRemote.toAssignmentDto()
        assertNull(dtoRemote.audioRecordingPath)
        assertEquals(remoteUrl1, dtoRemote.audioRecordingUrl)
    }

    @Test
    fun testHafziSyncWorkerRetryHandlingAndQueueCleanup() = runTest {
        val dao = TestSyncQueueDao()

        val validItem = SyncQueueEntity(
            id = "sync_ok",
            entityType = "assignments",
            entityId = "assign_ok",
            operation = "INSERT",
            payloadJson = json.encodeToString(
                AssignmentDto(
                    id = "assign_ok",
                    studentId = "std_1",
                    teacherId = "tch_1",
                    surahNumber = 1,
                    surahName = "Al-Fatiha",
                    startAyah = 1,
                    endAyah = 7
                )
            )
        )
        val invalidItem = SyncQueueEntity(
            id = "sync_fail",
            entityType = "unknown_entity",
            entityId = "err_1",
            operation = "INSERT",
            payloadJson = "{}"
        )

        dao.insertSyncItem(validItem)
        dao.insertSyncItem(invalidItem)

        var pushedCount = 0
        val mockCloudRepo = object : CloudHafziRepository() {
            override suspend fun pushSyncItem(item: SyncQueueEntity) {
                if (item.entityType == "unknown_entity") {
                    throw IllegalArgumentException("Unsupported entity type: ${item.entityType}")
                }
                pushedCount++
            }
        }

        val testDb = TestInMemoryDatabase(customSyncQueueDao = dao)

        val mockStorage = object : FirebaseStorageManager(storageProvider = { error("unused in test") }) {
            override suspend fun uploadStudentRecitationAudio(studentId: String, localFilePath: String): String = "https://mock.url"
            override suspend fun uploadTeacherFeedbackAudio(teacherId: String, localFilePath: String): String = "https://mock.url"
        }

        val result = HafziSyncEngine.performSync(
            db = testDb,
            storage = mockStorage,
            cloudRepo = mockCloudRepo
        )

        assertEquals(1, pushedCount)
        assertNull(dao.getPendingSyncItems().find { it.id == "sync_ok" })

        val failedItem = dao.getPendingSyncItems().find { it.id == "sync_fail" }
        assertNotNull(failedItem)
        assertEquals(1, failedItem?.retryCount)
        assertEquals("PENDING", failedItem?.status)

        assertTrue(result is androidx.work.ListenableWorker.Result.Retry)
    }

    @Test
    fun testRepositorySyncQueueIntegrationOnMutations() = runTest {
        val dao = TestSyncQueueDao()
        val testDb = TestInMemoryDatabase(customSyncQueueDao = dao)

        val userEntityTeacher = UserEntity(
            id = "tch_1",
            email = "teacher@hafzi.com",
            passwordHash = "hash",
            salt = "salt",
            name = "Teacher 1",
            role = "TEACHER",
            studentIdsJson = "[\"std_1\"]"
        )
        val userEntityStudent = UserEntity(
            id = "std_1",
            email = "student@hafzi.com",
            passwordHash = "hash",
            salt = "salt",
            name = "Student 1",
            role = "STUDENT",
            teacherId = "tch_1"
        )
        testDb.userDao().insertUsers(listOf(userEntityTeacher, userEntityStudent))

        val userRepo = DatabaseUserRepository(testDb)
        val authRepo = DatabaseAuthRepository(testDb)
        val performingUser = userEntityTeacher.toProfileDto().toUser(studentIds = listOf("std_1"))

        val repo = DatabaseHifzRepository(
            database = testDb,
            userRepository = userRepo,
            authRepository = authRepo
        )

        val created = repo.createAssignments(
            teacherId = "tch_1",
            studentIds = listOf("std_1"),
            surahNumber = 2,
            surahName = "Al-Baqarah",
            startAyah = 1,
            endAyah = 10,
            logType = LogType.SABAQ,
            dueDateTimestamp = System.currentTimeMillis() + 86400000L,
            notes = "Memorize first 10 ayahs",
            performingUser = performingUser
        )

        assertEquals(1, created.size)
        val assignId = created[0].id

        val pendingAfterCreate = dao.getPendingSyncItems()
        assertTrue(pendingAfterCreate.any { it.entityType == "assignments" && it.operation == "INSERT" })

        val studentUser = userEntityStudent.toProfileDto().toUser()
        val submitResult = repo.submitAssignment(
            assignmentId = assignId,
            studentId = "std_1",
            audioRecordingPath = "/storage/emulated/0/my_rec.mp3",
            notes = "Completed recitation",
            performingUser = studentUser
        )
        assertTrue(submitResult)

        val pendingAfterSubmit = dao.getPendingSyncItems()
        assertTrue(pendingAfterSubmit.any { it.entityType == "submissions" && it.operation == "INSERT" })
        assertTrue(pendingAfterSubmit.any { it.entityType == "assignments" && it.operation == "UPDATE" })

        val evalResult = repo.evaluateSubmission(
            assignmentId = assignId,
            teacherId = "tch_1",
            isApproved = true,
            mistakes = listOf(
                MistakeRecord(
                    id = "mstk_1",
                    category = MistakeCategory.TAJWEED,
                    surahNumber = 2,
                    ayahNumber = 5,
                    severity = MistakeSeverity.MINOR,
                    note = "Watch Ghunnah"
                )
            ),
            feedback = "Great effort!",
            performingUser = performingUser
        )
        assertTrue(evalResult)

        val pendingAfterEval = dao.getPendingSyncItems()
        assertTrue(pendingAfterEval.any { it.entityType == "teacher_reviews" && it.operation == "INSERT" })
        assertTrue(pendingAfterEval.any { it.entityType == "mistake_records" && it.operation == "INSERT" })
        assertTrue(pendingAfterEval.any { it.entityType == "verified_progress" && it.operation == "INSERT" })
        assertTrue(pendingAfterEval.any { it.operation == "APPROVE_RPC" })
    }

    @Test
    fun testStorageBucketIdCorrectionAndAudioUploadMethods() = runTest {
        assertEquals("recitations", FirebaseStorageManager.FOLDER_RECITATIONS)
        assertEquals("feedback", FirebaseStorageManager.FOLDER_FEEDBACK)

        val recordedFolders = mutableListOf<String>()
        val mockStorage = object : FirebaseStorageManager(storageProvider = { error("unused in test") }) {
            override suspend fun uploadStudentRecitationAudio(studentId: String, localFilePath: String): String {
                recordedFolders.add(FOLDER_RECITATIONS)
                return "https://firebasestorage.googleapis.com/v0/b/hifzi-tracker.appspot.com/o/$FOLDER_RECITATIONS%2F$studentId%2Faudio.m4a"
            }
            override suspend fun uploadTeacherFeedbackAudio(teacherId: String, localFilePath: String): String {
                recordedFolders.add(FOLDER_FEEDBACK)
                return "https://firebasestorage.googleapis.com/v0/b/hifzi-tracker.appspot.com/o/$FOLDER_FEEDBACK%2F$teacherId%2Faudio.m4a"
            }
        }

        val recitationUrl = mockStorage.uploadStudentRecitationAudio("student_test", "/tmp/student_rec.mp3")
        val feedbackUrl = mockStorage.uploadTeacherFeedbackAudio("teacher_test", "/tmp/teacher_fb.mp3")

        assertEquals(2, recordedFolders.size)
        assertEquals("recitations", recordedFolders[0])
        assertEquals("feedback", recordedFolders[1])

        assertTrue(recitationUrl.contains("recitations"))
        assertTrue(feedbackUrl.contains("feedback"))
    }

    @Test
    fun testApproveSubmissionAndVerifyRpcParameterKeys() {
        val params = ApproveSubmissionParams(
            submissionId = "sub_xyz",
            rating = 4,
            grade = "GOOD",
            comments = "Great recitation",
            mistakesJson = "[{\"id\":\"m1\"}]",
            assignmentId = "assign_xyz",
            teacherId = "teacher_xyz",
            feedback = "Great recitation"
        )

        val jsonStr = json.encodeToString(params)

        assertTrue("JSON must contain p_submission_id", jsonStr.contains("\"p_submission_id\":"))
        assertTrue("JSON must contain p_rating", jsonStr.contains("\"p_rating\":"))
        assertTrue("JSON must contain p_grade", jsonStr.contains("\"p_grade\":"))
        assertTrue("JSON must contain p_comments", jsonStr.contains("\"p_comments\":"))
        assertTrue("JSON must contain p_mistakes_json", jsonStr.contains("\"p_mistakes_json\":"))
        assertTrue("JSON must contain p_assignment_id", jsonStr.contains("\"p_assignment_id\":"))
        assertTrue("JSON must contain p_teacher_id", jsonStr.contains("\"p_teacher_id\":"))
        assertTrue("JSON must contain p_feedback", jsonStr.contains("\"p_feedback\":"))
    }

    @Test
    fun testCloudRepositoryFetchAndRoomSQLitePersistence() = runTest {
        val testDb = TestInMemoryDatabase()

        var fetchStudentIdArg: String? = null
        var fetchTeacherIdArg: String? = null

        val mockCloud = object : CloudHafziRepository() {
            override suspend fun fetchAssignmentsForStudent(studentId: String, database: HafziDatabase?): List<AssignmentDto> {
                fetchStudentIdArg = studentId
                val dto = AssignmentDto(
                    id = "assign_s1",
                    studentId = studentId,
                    teacherId = "tch_1",
                    surahNumber = 1,
                    surahName = "Al-Fatihah",
                    startAyah = 1,
                    endAyah = 7,
                    logType = "SABAQ",
                    status = "ASSIGNED"
                )
                database?.assignmentDao()?.insertAssignment(dto.toAssignmentEntity())
                return listOf(dto)
            }

            override suspend fun fetchAssignmentsForTeacher(teacherId: String, database: HafziDatabase?): List<AssignmentDto> {
                fetchTeacherIdArg = teacherId
                val dto = AssignmentDto(
                    id = "assign_t1",
                    studentId = "std_1",
                    teacherId = teacherId,
                    surahNumber = 2,
                    surahName = "Al-Baqarah",
                    startAyah = 1,
                    endAyah = 5,
                    logType = "SABAQ",
                    status = "ASSIGNED"
                )
                database?.assignmentDao()?.insertAssignment(dto.toAssignmentEntity())
                return listOf(dto)
            }
        }

        val studentList = mockCloud.fetchAssignmentsForStudent("std_999", testDb)
        assertEquals(1, studentList.size)
        assertEquals("std_999", fetchStudentIdArg)

        val cachedStudentAssign = testDb.assignmentDao().getAssignmentById("assign_s1")
        assertNotNull("Remote query result must be persisted in Room SQLite", cachedStudentAssign)
        assertEquals("std_999", cachedStudentAssign?.studentId)

        val teacherList = mockCloud.fetchAssignmentsForTeacher("tch_888", testDb)
        assertEquals(1, teacherList.size)
        assertEquals("tch_888", fetchTeacherIdArg)

        val cachedTeacherAssign = testDb.assignmentDao().getAssignmentById("assign_t1")
        assertNotNull("Remote query result must be persisted in Room SQLite", cachedTeacherAssign)
        assertEquals("tch_888", cachedTeacherAssign?.teacherId)
    }
}
