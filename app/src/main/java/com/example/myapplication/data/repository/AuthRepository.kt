package com.example.myapplication.data.repository

import com.example.myapplication.auth.PasswordHasher
import com.example.myapplication.auth.SessionManager
import com.example.myapplication.data.database.HafziDatabase
import com.example.myapplication.data.database.entity.AssignmentEntity
import com.example.myapplication.data.database.entity.AuditLogEntity
import com.example.myapplication.data.database.entity.HifzLogEntity
import com.example.myapplication.data.database.entity.MistakeRecordEntity
import com.example.myapplication.data.database.entity.RevisionScheduleEntity
import com.example.myapplication.data.database.entity.StudentProfileEntity
import com.example.myapplication.data.database.entity.UserEntity
import com.example.myapplication.data.model.StudentProfile
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.source.MockData
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class AuthSessionState {
    data class CloudAuthenticated(val firebaseUser: FirebaseUser, val token: String) : AuthSessionState()
    data class OfflineCached(val cachedUser: User) : AuthSessionState()
    object Unauthenticated : AuthSessionState()
}

interface AuthRepository {
    val currentAuthenticatedUser: StateFlow<User?>
    val sessionState: StateFlow<AuthSessionState> get() = MutableStateFlow<AuthSessionState>(AuthSessionState.Unauthenticated).asStateFlow()
    suspend fun login(email: String, password: String? = null): Result<User>
    suspend fun signInWithGoogleIdToken(idToken: String): Result<User> =
        Result.failure(UnsupportedOperationException("Google Sign-In is only available with Firebase Authentication"))
    fun hasPasswordProvider(): Boolean = true
    suspend fun logout()
    fun getCurrentUser(): User?
    suspend fun registerUser(user: User, password: String): Result<User>
    suspend fun changePassword(userId: String, newPassword: String): Result<Boolean>
    suspend fun reauthenticateAndChangePassword(currentPassword: String, newPassword: String): Result<Boolean> =
        changePassword(getCurrentUser()?.id ?: "", newPassword)
    suspend fun updateCurrentUserProfile(name: String, phoneNumber: String): Result<User> {
        val current = getCurrentUser() ?: return Result.failure(IllegalStateException("Not authenticated"))
        return Result.success(current.copy(name = name.trim(), phoneNumber = phoneNumber.trim()))
    }
    suspend fun sendPasswordResetEmail(email: String): Result<Boolean> = Result.success(true)
    suspend fun getFirebaseIdToken(forceRefresh: Boolean = false): String? = null
    suspend fun seedDefaultDataIfEmpty()
    suspend fun restoreSession(): Result<User?> = Result.success(getCurrentUser())
}

val AuthRepository.currentUser: User? get() = getCurrentUser()

class DatabaseAuthRepository(
    private val database: HafziDatabase,
    private val sessionManager: SessionManager? = null,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : AuthRepository {

    private val userDao = database.userDao()
    private val studentProfileDao = database.studentProfileDao()
    private val auditLogDao = database.auditLogDao()

    private val _currentAuthenticatedUser = MutableStateFlow<User?>(MockData.teacherManager)
    override val currentAuthenticatedUser: StateFlow<User?> = _currentAuthenticatedUser.asStateFlow()

    private val _sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Unauthenticated)
    override val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    init {
        scope.launch {
            seedDefaultDataIfEmpty()
            // Restore from saved session if available
            val savedUserId = sessionManager?.loggedInUserId?.firstOrNull()
            val user = if (!savedUserId.isNullOrBlank()) {
                mapEntityToUser(userDao.getUserById(savedUserId))
            } else {
                mapEntityToUser(userDao.getUserById(MockData.teacherManager.id))
            }
            if (user != null) {
                _currentAuthenticatedUser.value = user
                _sessionState.value = AuthSessionState.OfflineCached(user)
            }
        }
    }

    override suspend fun seedDefaultDataIfEmpty() = withContext(Dispatchers.IO) {
        if (userDao.getUserCount() == 0) {
            val usersToSeed = MockData.usersList
            val salt = PasswordHasher.generateSalt()

            val entities = usersToSeed.map { user ->
                val pwd = when (user.role) {
                    UserRole.TEACHER_MANAGER -> "Manager@123"
                    UserRole.TEACHER -> "Teacher@123"
                    UserRole.STUDENT -> "Student@123"
                }
                val passHash = PasswordHasher.hashPassword(pwd, salt)
                UserEntity(
                    id = user.id,
                    firebaseUid = user.firebaseUid,
                    email = user.email,
                    passwordHash = passHash,
                    salt = salt,
                    name = user.name,
                    role = user.role.name,
                    teacherId = user.assignedTeacherId,
                    status = "ACTIVE",
                    phoneNumber = user.phoneNumber,
                    avatarUrl = user.avatarUrl,
                    studentIdsJson = "[${user.studentIds.joinToString(",") { "\"$it\"" }}]",
                    requiresPasswordChange = false
                )
            }
            userDao.insertUsers(entities)

            // Seed profiles for students
            usersToSeed.filter { it.isStudent && it.studentProfile != null }.forEach { student ->
                val prof = student.studentProfile!!
                studentProfileDao.insertProfile(
                    StudentProfileEntity(
                        userId = student.id,
                        assignedTeacherId = student.assignedTeacherId,
                        targetSabaq = prof.dailySabaqTarget,
                        targetSabqi = prof.dailySabqiTarget,
                        targetManzil = prof.dailyManzilTarget,
                        currentJuz = prof.currentJuz,
                        currentSurahNumber = prof.currentSurahNumber,
                        currentAyahNumber = prof.currentAyahNumber,
                        assignedGroup = prof.assignedGroup,
                        totalAyahsMemorized = prof.totalAyahsMemorized,
                        totalSurahsCompleted = prof.totalSurahsCompleted,
                        hifzStartDate = prof.hifzStartDate,
                        targetCompletionDate = prof.targetCompletionDate
                    )
                )
            }

            // Seed Initial Assignments
            val assignEntities = MockData.teacherAssignmentsList.map { assign ->
                AssignmentEntity(
                    id = assign.id,
                    studentId = assign.studentId,
                    teacherId = assign.teacherId,
                    surahNumber = assign.surahNumber,
                    surahName = assign.surahName,
                    startAyah = assign.startAyah,
                    endAyah = assign.endAyah,
                    logType = assign.logType.name,
                    createdTimestamp = assign.createdTimestamp,
                    dueDateTimestamp = assign.dueDateTimestamp,
                    status = assign.status.name,
                    notes = assign.notes,
                    submissionTimestamp = assign.submissionTimestamp,
                    audioRecordingPath = assign.audioRecordingPath,
                    studentNotes = assign.studentNotes,
                    reviewedTimestamp = assign.reviewedTimestamp,
                    teacherReviewNotes = assign.teacherReviewNotes
                )
            }
            database.assignmentDao().insertAssignments(assignEntities)

            // Seed Initial Logs
            val hifzLogEntities = MockData.hifzLogsList.map { log ->
                HifzLogEntity(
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
            }
            database.hifzLogDao().insertLogs(hifzLogEntities)

            // Seed Initial Schedules
            val scheduleEntities = MockData.revisionSchedulesList.map { sched ->
                RevisionScheduleEntity(
                    id = sched.id,
                    studentId = sched.studentId,
                    studentName = sched.studentName,
                    scheduleDate = sched.scheduleDate,
                    sabaqSurahNumber = sched.sabaqTarget.surahNumber,
                    sabaqSurahName = sched.sabaqTarget.surahName,
                    sabaqStartAyah = sched.sabaqTarget.startAyah,
                    sabaqEndAyah = sched.sabaqTarget.endAyah,
                    sabaqJuz = sched.sabaqTarget.juzNumber,
                    sabqiSurahNumber = sched.sabqiTarget.surahNumber,
                    sabqiSurahName = sched.sabqiTarget.surahName,
                    sabqiStartAyah = sched.sabqiTarget.startAyah,
                    sabqiEndAyah = sched.sabqiTarget.endAyah,
                    sabqiJuz = sched.sabqiTarget.juzNumber,
                    manzilSurahNumber = sched.manzilTarget.surahNumber,
                    manzilSurahName = sched.manzilTarget.surahName,
                    manzilStartAyah = sched.manzilTarget.startAyah,
                    manzilEndAyah = sched.manzilTarget.endAyah,
                    manzilJuz = sched.manzilTarget.juzNumber,
                    isCompleted = sched.isCompleted,
                    notes = sched.notes
                )
            }
            database.revisionScheduleDao().insertSchedules(scheduleEntities)

            // Seed Audit Log for Seeding
            auditLogDao.insertLog(
                AuditLogEntity(
                    id = "audit_seed_001",
                    actorUserId = MockData.teacherManager.id,
                    action = "DATABASE_SEED",
                    details = "Seeded default Hafzi Center database entities",
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun login(email: String, password: String?): Result<User> = withContext(Dispatchers.IO) {
        val userEntity = userDao.getUserByEmail(email)
            ?: return@withContext Result.failure(IllegalArgumentException("User not found with email $email"))

        if (!password.isNullOrBlank()) {
            val isValid = PasswordHasher.verifyPassword(password, userEntity.salt, userEntity.passwordHash)
            if (!isValid) {
                return@withContext Result.failure(SecurityException("Invalid password"))
            }
        }

        val user = mapEntityToUser(userEntity)!!
        _currentAuthenticatedUser.value = user
        _sessionState.value = AuthSessionState.OfflineCached(user)
        sessionManager?.saveSession(user.id)

        auditLogDao.insertLog(
            AuditLogEntity(
                id = "audit_login_${System.currentTimeMillis()}",
                actorUserId = user.id,
                action = "LOGIN_SUCCESS",
                targetUserId = user.id,
                details = "User ${user.email} logged in successfully",
                timestamp = System.currentTimeMillis()
            )
        )

        Result.success(user)
    }

    override suspend fun logout(): Unit = withContext(Dispatchers.IO) {
        val currentUser = _currentAuthenticatedUser.value
        if (currentUser != null) {
            auditLogDao.insertLog(
                AuditLogEntity(
                    id = "audit_logout_${System.currentTimeMillis()}",
                    actorUserId = currentUser.id,
                    action = "LOGOUT",
                    targetUserId = currentUser.id,
                    details = "User ${currentUser.email} logged out",
                    timestamp = System.currentTimeMillis()
                )
            )
        }
        _currentAuthenticatedUser.value = null
        _sessionState.value = AuthSessionState.Unauthenticated
        sessionManager?.clearSession()
        Unit
    }

    override fun getCurrentUser(): User? {
        return _currentAuthenticatedUser.value
    }

    override suspend fun changePassword(userId: String, newPassword: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val entity = userDao.getUserById(userId)
            ?: return@withContext Result.failure(IllegalArgumentException("User $userId not found"))

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(newPassword, salt)
        val updated = entity.copy(
            passwordHash = hash,
            salt = salt,
            requiresPasswordChange = false
        )
        userDao.updateUser(updated)

        val mapped = mapEntityToUser(updated)
        if (_currentAuthenticatedUser.value?.id == userId && mapped != null) {
            _currentAuthenticatedUser.value = mapped
            _sessionState.value = AuthSessionState.OfflineCached(mapped)
        }

        auditLogDao.insertLog(
            AuditLogEntity(
                id = "audit_pwd_change_${System.currentTimeMillis()}",
                actorUserId = userId,
                action = "CHANGE_PASSWORD",
                targetUserId = userId,
                details = "User $userId updated password and cleared password change flag",
                timestamp = System.currentTimeMillis()
            )
        )

        Result.success(true)
    }

    override suspend fun registerUser(user: User, password: String): Result<User> = withContext(Dispatchers.IO) {
        val existing = userDao.getUserByEmail(user.email)
        if (existing != null) {
            return@withContext Result.failure(IllegalArgumentException("User with email ${user.email} already exists"))
        }

        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)

        // Automatic teacher assignment for newly registered students if unassigned
        var assignedTeacherId = user.assignedTeacherId
        val initialStatus = if (user.isStudent) "PENDING" else user.status
        if (user.isStudent && assignedTeacherId == null) {
            val allUsers = userDao.getAllUsersList()
            val activeTeachers = allUsers.filter { it.role == UserRole.TEACHER.name && it.status.equals("ACTIVE", ignoreCase = true) }
            val allStudents = allUsers.filter { it.role == UserRole.STUDENT.name }
            val bestTeacher = activeTeachers.minByOrNull { teacher ->
                allStudents.count { it.teacherId == teacher.id }
            }
            assignedTeacherId = bestTeacher?.id
        }

        val entity = UserEntity(
            id = user.id,
            email = user.email,
            passwordHash = hash,
            salt = salt,
            name = user.name,
            role = user.role.name,
            teacherId = assignedTeacherId,
            status = initialStatus,
            phoneNumber = user.phoneNumber,
            avatarUrl = user.avatarUrl,
            studentIdsJson = "[${user.studentIds.joinToString(",") { "\"$it\"" }}]",
            requiresPasswordChange = user.requiresPasswordChange
        )

        userDao.insertUser(entity)

        if (user.isStudent && user.studentProfile != null) {
            val prof = user.studentProfile
            studentProfileDao.insertProfile(
                StudentProfileEntity(
                    userId = user.id,
                    assignedTeacherId = assignedTeacherId,
                    targetSabaq = prof.dailySabaqTarget,
                    targetSabqi = prof.dailySabqiTarget,
                    targetManzil = prof.dailyManzilTarget,
                    currentJuz = prof.currentJuz,
                    currentSurahNumber = prof.currentSurahNumber,
                    currentAyahNumber = prof.currentAyahNumber,
                    assignedGroup = prof.assignedGroup,
                    totalAyahsMemorized = prof.totalAyahsMemorized,
                    totalSurahsCompleted = prof.totalSurahsCompleted
                )
            )
        }

        auditLogDao.insertLog(
            AuditLogEntity(
                id = "audit_reg_${System.currentTimeMillis()}",
                actorUserId = user.id,
                action = "REGISTER_USER",
                targetUserId = user.id,
                details = "Registered user ${user.name} with role ${user.role.name}",
                timestamp = System.currentTimeMillis()
            )
        )

        Result.success(user)
    }

    private suspend fun mapEntityToUser(entity: UserEntity?): User? {
        if (entity == null) return null
        val role = try {
            UserRole.valueOf(entity.role)
        } catch (_: Exception) {
            UserRole.STUDENT
        }

        val profileEntity = if (role == UserRole.STUDENT) {
            studentProfileDao.getProfileByUserId(entity.id)
        } else null

        val studentProfile = profileEntity?.let {
            StudentProfile(
                currentJuz = it.currentJuz,
                currentSurahNumber = it.currentSurahNumber,
                currentAyahNumber = it.currentAyahNumber,
                assignedGroup = it.assignedGroup,
                dailySabaqTarget = it.targetSabaq,
                dailySabqiTarget = it.targetSabqi,
                dailyManzilTarget = it.targetManzil,
                totalAyahsMemorized = it.totalAyahsMemorized,
                totalSurahsCompleted = it.totalSurahsCompleted,
                hifzStartDate = it.hifzStartDate,
                targetCompletionDate = it.targetCompletionDate
            )
        }

        val studentIds = try {
            entity.studentIdsJson
                .replace("[", "")
                .replace("]", "")
                .replace("\"", "")
                .split(",")
                .filter { it.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }

        return User(
            id = entity.id,
            name = entity.name,
            email = entity.email,
            role = role,
            phoneNumber = entity.phoneNumber,
            avatarUrl = entity.avatarUrl,
            assignedTeacherId = entity.teacherId,
            studentIds = studentIds,
            studentProfile = studentProfile,
            requiresPasswordChange = entity.requiresPasswordChange,
            status = entity.status
        )
    }
}