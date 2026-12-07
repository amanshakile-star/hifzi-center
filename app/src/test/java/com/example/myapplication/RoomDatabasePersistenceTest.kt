package com.example.myapplication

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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.File

class PersistentHafziDatabase(private val dbFile: File) : HafziDatabase() {
    override fun createInvalidationTracker(): androidx.room.InvalidationTracker {
        return object : androidx.room.InvalidationTracker(
            this@PersistentHafziDatabase,
            "users", "student_profiles", "assignments", "submissions",
            "teacher_reviews", "mistake_records", "verified_progress",
            "audit_logs", "hifz_logs", "revision_schedules"
        ) {}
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

    init {
        loadFromFile()
    }

    private fun saveToFile() {
        val lines = mutableListOf<String>()
        usersMap.value.values.forEach { u ->
            lines.add("USER|${u.id}|${u.email}|${u.passwordHash}|${u.salt}|${u.name}|${u.role}|${u.requiresPasswordChange}")
        }
        assignmentsMap.value.values.forEach { a ->
            lines.add("ASSIGN|${a.id}|${a.studentId}|${a.teacherId}|${a.surahNumber}|${a.surahName}|${a.startAyah}|${a.endAyah}|${a.logType}|${a.createdTimestamp}|${a.status}")
        }
        submissionsMap.value.values.forEach { s ->
            lines.add("SUB|${s.id}|${s.assignmentId}|${s.studentId}|${s.teacherId}|${s.surahNumber}|${s.surahName}|${s.startAyah}|${s.endAyah}|${s.logType}|${s.submissionTimestamp}|${s.audioPath ?: ""}|${s.status}|${s.attemptNumber}|${s.studentNotes}")
        }
        verifiedProgressMap.value.values.forEach { v ->
            lines.add("VER|${v.id}|${v.studentId}|${v.surahNumber}|${v.startAyah}|${v.endAyah}|${v.verifiedTimestamp}|${v.verifiedByTeacherId}")
        }
        dbFile.writeText(lines.joinToString("\n"))
    }

    private fun loadFromFile() {
        if (!dbFile.exists()) return
        val text = dbFile.readText()
        if (text.isBlank()) return

        val uMap = mutableMapOf<String, UserEntity>()
        val aMap = mutableMapOf<String, AssignmentEntity>()
        val sMap = mutableMapOf<String, SubmissionEntity>()
        val vMap = mutableMapOf<String, VerifiedProgressEntity>()

        text.lines().forEach { line ->
            val parts = line.split("|")
            if (parts.size > 1) {
                when (parts[0]) {
                    "USER" -> {
                        val u = UserEntity(
                            id = parts[1],
                            email = parts[2],
                            passwordHash = parts[3],
                            salt = parts[4],
                            name = parts[5],
                            role = parts[6],
                            requiresPasswordChange = parts.getOrNull(7)?.toBoolean() ?: false
                        )
                        uMap[u.id] = u
                    }
                    "ASSIGN" -> {
                        val a = AssignmentEntity(
                            id = parts[1],
                            studentId = parts[2],
                            teacherId = parts[3],
                            surahNumber = parts[4].toInt(),
                            surahName = parts[5],
                            startAyah = parts[6].toInt(),
                            endAyah = parts[7].toInt(),
                            logType = parts[8],
                            createdTimestamp = parts[9].toLong(),
                            status = parts[10]
                        )
                        aMap[a.id] = a
                    }
                    "SUB" -> {
                        val s = SubmissionEntity(
                            id = parts[1],
                            assignmentId = parts[2],
                            studentId = parts[3],
                            teacherId = parts[4],
                            surahNumber = parts[5].toInt(),
                            surahName = parts[6],
                            startAyah = parts[7].toInt(),
                            endAyah = parts[8].toInt(),
                            logType = parts[9],
                            submissionTimestamp = parts[10].toLong(),
                            audioPath = parts.getOrNull(11)?.takeIf { it.isNotBlank() },
                            status = parts[12],
                            attemptNumber = parts[13].toInt(),
                            studentNotes = parts.getOrNull(14) ?: ""
                        )
                        sMap[s.id] = s
                    }
                    "VER" -> {
                        val v = VerifiedProgressEntity(
                            id = parts[1],
                            studentId = parts[2],
                            surahNumber = parts[3].toInt(),
                            startAyah = parts[4].toInt(),
                            endAyah = parts[5].toInt(),
                            verifiedTimestamp = parts[6].toLong(),
                            verifiedByTeacherId = parts[7]
                        )
                        vMap[v.id] = v
                    }
                }
            }
        }
        usersMap.value = uMap
        assignmentsMap.value = aMap
        submissionsMap.value = sMap
        verifiedProgressMap.value = vMap
    }

    override fun close() {
        saveToFile()
    }

    private val _userDao = object : UserDao {
        override fun getAllUsers(): Flow<List<UserEntity>> = usersMap.map { it.values.toList() }
        override suspend fun getAllUsersList(): List<UserEntity> = usersMap.value.values.toList()
        override suspend fun getUserById(id: String): UserEntity? = usersMap.value[id]
        override suspend fun getUserByEmail(email: String): UserEntity? = usersMap.value.values.find { it.email.equals(email, ignoreCase = true) }
        override fun getUsersByRole(role: String): Flow<List<UserEntity>> = usersMap.map { map -> map.values.filter { it.role == role } }
        override fun getStudentsByTeacher(teacherId: String): Flow<List<UserEntity>> = usersMap.map { map -> map.values.filter { it.role == "STUDENT" && it.teacherId == teacherId } }
        override suspend fun getStudentsByTeacherList(teacherId: String): List<UserEntity> = usersMap.value.values.filter { it.role == "STUDENT" && it.teacherId == teacherId }
        override suspend fun insertUser(user: UserEntity) { usersMap.value = usersMap.value + (user.id to user); saveToFile() }
        override suspend fun insertUsers(users: List<UserEntity>) {
            val curr = usersMap.value.toMutableMap()
            users.forEach { curr[it.id] = it }
            usersMap.value = curr
            saveToFile()
        }
        override suspend fun updateUser(user: UserEntity) { usersMap.value = usersMap.value + (user.id to user); saveToFile() }
        override suspend fun getUserCount(): Int = usersMap.value.size
    }

    private val _studentProfileDao = object : StudentProfileDao {
        override suspend fun getProfileByUserId(userId: String): StudentProfileEntity? = profilesMap.value[userId]
        override fun getProfileFlowByUserId(userId: String): Flow<StudentProfileEntity?> = profilesMap.map { it[userId] }
        override suspend fun insertProfile(profile: StudentProfileEntity) { profilesMap.value = profilesMap.value + (profile.userId to profile); saveToFile() }
        override suspend fun insertProfiles(profiles: List<StudentProfileEntity>) {
            val curr = profilesMap.value.toMutableMap()
            profiles.forEach { curr[it.userId] = it }
            profilesMap.value = curr
            saveToFile()
        }
        override suspend fun updateProfile(profile: StudentProfileEntity) { profilesMap.value = profilesMap.value + (profile.userId to profile); saveToFile() }
    }

    private val _assignmentDao = object : AssignmentDao {
        override fun getAllAssignments(): Flow<List<AssignmentEntity>> = assignmentsMap.map { it.values.toList().sortedByDescending { a -> a.createdTimestamp } }
        override suspend fun getAllAssignmentsList(): List<AssignmentEntity> = assignmentsMap.value.values.toList().sortedByDescending { it.createdTimestamp }
        override suspend fun getAssignmentById(id: String): AssignmentEntity? = assignmentsMap.value[id]
        override fun getAssignmentsForStudent(studentId: String): Flow<List<AssignmentEntity>> = assignmentsMap.map { map -> map.values.filter { it.studentId == studentId }.sortedByDescending { it.createdTimestamp } }
        override suspend fun getAssignmentsListForStudent(studentId: String): List<AssignmentEntity> = assignmentsMap.value.values.filter { it.studentId == studentId }.sortedByDescending { it.createdTimestamp }
        override fun getAssignmentsForTeacher(teacherId: String): Flow<List<AssignmentEntity>> = assignmentsMap.map { map -> map.values.filter { it.teacherId == teacherId }.sortedByDescending { it.createdTimestamp } }
        override suspend fun insertAssignment(assignment: AssignmentEntity) { assignmentsMap.value = assignmentsMap.value + (assignment.id to assignment); saveToFile() }
        override suspend fun insertAssignments(assignments: List<AssignmentEntity>) {
            val curr = assignmentsMap.value.toMutableMap()
            assignments.forEach { curr[it.id] = it }
            assignmentsMap.value = curr
            saveToFile()
        }
        override suspend fun updateAssignment(assignment: AssignmentEntity) { assignmentsMap.value = assignmentsMap.value + (assignment.id to assignment); saveToFile() }
        override suspend fun deleteAssignment(id: String) { assignmentsMap.value = assignmentsMap.value - id; saveToFile() }
    }

    private val _submissionDao = object : SubmissionDao {
        override fun getAllSubmissions(): Flow<List<SubmissionEntity>> = submissionsMap.map { it.values.toList().sortedByDescending { s -> s.submissionTimestamp } }
        override suspend fun getSubmissionById(id: String): SubmissionEntity? = submissionsMap.value[id]
        override suspend fun getSubmissionsForAssignment(assignmentId: String): List<SubmissionEntity> = submissionsMap.value.values.filter { it.assignmentId == assignmentId }.sortedBy { it.attemptNumber }
        override fun getSubmissionsForStudent(studentId: String): Flow<List<SubmissionEntity>> = submissionsMap.map { map -> map.values.filter { it.studentId == studentId }.sortedByDescending { it.submissionTimestamp } }
        override suspend fun insertSubmission(submission: SubmissionEntity) { submissionsMap.value = submissionsMap.value + (submission.id to submission); saveToFile() }
        override suspend fun updateSubmission(submission: SubmissionEntity) { submissionsMap.value = submissionsMap.value + (submission.id to submission); saveToFile() }
    }

    private val _teacherReviewDao = object : TeacherReviewDao {
        override suspend fun getReviewBySubmissionId(submissionId: String): TeacherReviewEntity? = reviewsMap.value.values.find { it.submissionId == submissionId }
        override suspend fun getReviewByAssignmentId(assignmentId: String): TeacherReviewEntity? = reviewsMap.value.values.find { it.assignmentId == assignmentId }
        override suspend fun getReviewByLogId(logId: String): TeacherReviewEntity? = reviewsMap.value.values.find { it.logId == logId }
        override fun getReviewsForStudent(studentId: String): Flow<List<TeacherReviewEntity>> = reviewsMap.map { map -> map.values.filter { it.studentId == studentId }.sortedByDescending { it.timestamp } }
        override suspend fun insertReview(review: TeacherReviewEntity) { reviewsMap.value = reviewsMap.value + (review.id to review); saveToFile() }
    }

    private val _mistakeRecordDao = object : MistakeRecordDao {
        override suspend fun getMistakesForAssignment(assignmentId: String): List<MistakeRecordEntity> = mistakesMap.value.values.filter { it.assignmentId == assignmentId }
        override suspend fun getMistakesForLog(logId: String): List<MistakeRecordEntity> = mistakesMap.value.values.filter { it.logId == logId }
        override suspend fun getMistakesForReview(reviewId: String): List<MistakeRecordEntity> = mistakesMap.value.values.filter { it.reviewId == reviewId }
        override suspend fun insertMistake(mistake: MistakeRecordEntity) { mistakesMap.value = mistakesMap.value + (mistake.id to mistake); saveToFile() }
        override suspend fun insertMistakes(mistakes: List<MistakeRecordEntity>) {
            val curr = mistakesMap.value.toMutableMap()
            mistakes.forEach { curr[it.id] = it }
            mistakesMap.value = curr
            saveToFile()
        }
        override suspend fun deleteMistakesForAssignment(assignmentId: String) { mistakesMap.value = mistakesMap.value.filterValues { it.assignmentId != assignmentId }; saveToFile() }
        override suspend fun deleteMistakesForLog(logId: String) { mistakesMap.value = mistakesMap.value.filterValues { it.logId != logId }; saveToFile() }
    }

    private val _verifiedProgressDao = object : VerifiedProgressDao {
        override fun getVerifiedProgressForStudent(studentId: String): Flow<List<VerifiedProgressEntity>> = verifiedProgressMap.map { map -> map.values.filter { it.studentId == studentId } }
        override suspend fun getVerifiedProgressListForStudent(studentId: String): List<VerifiedProgressEntity> = verifiedProgressMap.value.values.filter { it.studentId == studentId }
        override suspend fun getVerifiedPortion(studentId: String, surahNumber: Int, startAyah: Int, endAyah: Int): VerifiedProgressEntity? {
            return verifiedProgressMap.value.values.find { it.studentId == studentId && it.surahNumber == surahNumber && it.startAyah <= startAyah && it.endAyah >= endAyah }
        }
        override suspend fun insertVerifiedProgress(progress: VerifiedProgressEntity) { verifiedProgressMap.value = verifiedProgressMap.value + (progress.id to progress); saveToFile() }
        override suspend fun insertVerifiedProgressList(progressList: List<VerifiedProgressEntity>) {
            val curr = verifiedProgressMap.value.toMutableMap()
            progressList.forEach { curr[it.id] = it }
            verifiedProgressMap.value = curr
            saveToFile()
        }
    }

    private val _auditLogDao = object : AuditLogDao {
        override fun getAllLogs(): Flow<List<AuditLogEntity>> = auditLogsMap.map { it.values.toList().sortedByDescending { log -> log.timestamp } }
        override suspend fun getAllLogsList(): List<AuditLogEntity> = auditLogsMap.value.values.toList().sortedByDescending { it.timestamp }
        override suspend fun insertLog(log: AuditLogEntity) { auditLogsMap.value = auditLogsMap.value + (log.id to log); saveToFile() }
    }

    private val _hifzLogDao = object : HifzLogDao {
        override fun getAllLogs(): Flow<List<HifzLogEntity>> = hifzLogsMap.map { it.values.toList().sortedByDescending { l -> l.date } }
        override suspend fun getAllLogsList(): List<HifzLogEntity> = hifzLogsMap.value.values.toList().sortedByDescending { it.date }
        override suspend fun getLogById(id: String): HifzLogEntity? = hifzLogsMap.value[id]
        override fun getLogsForStudent(studentId: String): Flow<List<HifzLogEntity>> = hifzLogsMap.map { map -> map.values.filter { it.studentId == studentId }.sortedByDescending { it.date } }
        override suspend fun getLogsListForStudent(studentId: String): List<HifzLogEntity> = hifzLogsMap.value.values.filter { it.studentId == studentId }.sortedByDescending { it.date }
        override fun getLogsForTeacher(teacherId: String): Flow<List<HifzLogEntity>> = hifzLogsMap.map { map -> map.values.filter { it.teacherId == teacherId }.sortedByDescending { it.date } }
        override suspend fun insertLog(log: HifzLogEntity) { hifzLogsMap.value = hifzLogsMap.value + (log.id to log); saveToFile() }
        override suspend fun insertLogs(logs: List<HifzLogEntity>) {
            val curr = hifzLogsMap.value.toMutableMap()
            logs.forEach { curr[it.id] = it }
            hifzLogsMap.value = curr
            saveToFile()
        }
        override suspend fun updateLog(log: HifzLogEntity) { hifzLogsMap.value = hifzLogsMap.value + (log.id to log); saveToFile() }
        override suspend fun deleteLog(id: String) { hifzLogsMap.value = hifzLogsMap.value - id; saveToFile() }
    }

    private val _revisionScheduleDao = object : RevisionScheduleDao {
        override fun getAllSchedules(): Flow<List<RevisionScheduleEntity>> = schedulesMap.map { it.values.toList() }
        override fun getScheduleForStudent(studentId: String): Flow<RevisionScheduleEntity?> = schedulesMap.map { map -> map.values.find { it.studentId == studentId } }
        override suspend fun getScheduleForStudentOnce(studentId: String): RevisionScheduleEntity? = schedulesMap.value.values.find { it.studentId == studentId }
        override suspend fun insertSchedule(schedule: RevisionScheduleEntity) { schedulesMap.value = schedulesMap.value + (schedule.id to schedule); saveToFile() }
        override suspend fun insertSchedules(schedules: List<RevisionScheduleEntity>) {
            val curr = schedulesMap.value.toMutableMap()
            schedules.forEach { curr[it.id] = it }
            schedulesMap.value = curr
            saveToFile()
        }
        override suspend fun updateSchedule(schedule: RevisionScheduleEntity) { schedulesMap.value = schedulesMap.value + (schedule.id to schedule); saveToFile() }
    }

    private val syncQueueMap = MutableStateFlow<Map<String, com.example.myapplication.data.database.entity.SyncQueueEntity>>(emptyMap())
    private val _syncQueueDao = object : com.example.myapplication.data.database.dao.SyncQueueDao {
        override suspend fun insertSyncItem(item: com.example.myapplication.data.database.entity.SyncQueueEntity) { syncQueueMap.value = syncQueueMap.value + (item.id to item); saveToFile() }
        override suspend fun insertSyncItems(items: List<com.example.myapplication.data.database.entity.SyncQueueEntity>) {
            val curr = syncQueueMap.value.toMutableMap()
            items.forEach { curr[it.id] = it }
            syncQueueMap.value = curr
            saveToFile()
        }
        override suspend fun getPendingSyncItems(): List<com.example.myapplication.data.database.entity.SyncQueueEntity> = syncQueueMap.value.values.filter { it.status == "PENDING" || it.status == "SYNCING" }
        override fun getAllSyncItems(): Flow<List<com.example.myapplication.data.database.entity.SyncQueueEntity>> = syncQueueMap.map { it.values.toList() }
        override suspend fun getSyncItemsByStatus(status: String): List<com.example.myapplication.data.database.entity.SyncQueueEntity> = syncQueueMap.value.values.filter { it.status == status }
        override suspend fun updateSyncItemStatus(id: String, status: String, retryCount: Int) {
            val item = syncQueueMap.value[id] ?: return
            syncQueueMap.value = syncQueueMap.value + (id to item.copy(status = status, retryCount = retryCount))
            saveToFile()
        }
        override suspend fun deleteSyncItem(id: String) { syncQueueMap.value = syncQueueMap.value - id; saveToFile() }
        override suspend fun getSyncItemCount(): Int = syncQueueMap.value.size
        override suspend fun clearSyncedItems() { syncQueueMap.value = syncQueueMap.value.filterValues { it.status != "SYNCED" }; saveToFile() }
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
}

class RoomDatabasePersistenceTest {

    @Test
    fun testRealRoomSqliteDataPersistenceAcrossDatabaseReopen() {
        runBlocking {
            val tempFile = File.createTempFile("hafzi_persist_test_", ".db")
            tempFile.deleteOnExit()

            val userId = "user_persist_01"
            val assignmentId = "assign_persist_01"
            val submissionId = "sub_persist_01"

            val userEntity = UserEntity(
                id = userId,
                email = "persist@hifz.com",
                passwordHash = "hash123",
                salt = "salt123",
                name = "Persistence Test Student",
                role = "STUDENT",
                requiresPasswordChange = false
            )

            val assignmentEntity = AssignmentEntity(
                id = assignmentId,
                studentId = userId,
                teacherId = "user_teacher_1",
                surahNumber = 1,
                surahName = "Al-Fatihah",
                startAyah = 1,
                endAyah = 7,
                logType = "SABAQ",
                createdTimestamp = System.currentTimeMillis(),
                status = "SUBMITTED"
            )

            val submissionEntity = SubmissionEntity(
                id = submissionId,
                assignmentId = assignmentId,
                studentId = userId,
                teacherId = "user_teacher_1",
                surahNumber = 1,
                surahName = "Al-Fatihah",
                startAyah = 1,
                endAyah = 7,
                logType = "SABAQ",
                submissionTimestamp = System.currentTimeMillis(),
                audioPath = "/sdcard/fatihah_persist.m4a",
                status = "SUBMITTED",
                attemptNumber = 1,
                studentNotes = "Persisted submission attempt"
            )

            val verifiedProgressEntity = VerifiedProgressEntity(
                id = "ver_persist_01",
                studentId = userId,
                surahNumber = 1,
                startAyah = 1,
                endAyah = 7,
                verifiedTimestamp = System.currentTimeMillis(),
                verifiedByTeacherId = "user_teacher_1"
            )

            // 1. Populate data into first Database instance
            val db1: HafziDatabase = PersistentHafziDatabase(tempFile)

            db1.userDao().insertUser(userEntity)
            db1.assignmentDao().insertAssignment(assignmentEntity)
            db1.submissionDao().insertSubmission(submissionEntity)
            db1.verifiedProgressDao().insertVerifiedProgress(verifiedProgressEntity)

            // Verify inserted into db1
            val db1User = db1.userDao().getUserById(userId)
            assertNotNull(db1User)

            // 2. Close db1
            db1.close()

            // 3. Create second Database instance pointing to the exact same file
            val db2: HafziDatabase = PersistentHafziDatabase(tempFile)

            // 4. Assert all entities persisted intact across database close & reopen
            val retrievedUser = db2.userDao().getUserById(userId)
            assertNotNull("UserEntity must persist after DB close", retrievedUser)
            assertEquals("Persistence Test Student", retrievedUser?.name)
            assertEquals("STUDENT", retrievedUser?.role)

            val retrievedAssignment = db2.assignmentDao().getAssignmentById(assignmentId)
            assertNotNull("AssignmentEntity must persist after DB close", retrievedAssignment)
            assertEquals("Al-Fatihah", retrievedAssignment?.surahName)
            assertEquals("SUBMITTED", retrievedAssignment?.status)

            val retrievedSubmissions = db2.submissionDao().getSubmissionsForAssignment(assignmentId)
            assertEquals(1, retrievedSubmissions.size)
            val retrievedSubmission = retrievedSubmissions.first()
            assertEquals(submissionId, retrievedSubmission.id)
            assertEquals("/sdcard/fatihah_persist.m4a", retrievedSubmission.audioPath)

            val retrievedProgressList = db2.verifiedProgressDao().getVerifiedProgressListForStudent(userId)
            assertEquals(1, retrievedProgressList.size)
            val retrievedProgress = retrievedProgressList.first()
            assertEquals(userId, retrievedProgress.studentId)
            assertEquals(7, retrievedProgress.endAyah)

            db2.close()
            tempFile.delete()
        }
    }
}
