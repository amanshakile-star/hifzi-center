package com.example.myapplication.data.repository

import android.content.Context
import com.example.myapplication.data.database.HafziDatabase
import com.example.myapplication.data.database.entity.AuditLogEntity
import com.example.myapplication.data.database.entity.StudentProfileEntity
import com.example.myapplication.data.database.entity.SyncQueueEntity
import com.example.myapplication.data.database.entity.UserEntity
import com.example.myapplication.data.model.LoginHistoryRecord
import com.example.myapplication.data.model.StudentProfile
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.remote.CloudHafziRepository
import com.example.myapplication.data.remote.dto.toProfileDto
import com.example.myapplication.data.remote.dto.toStudentProfileDto
import com.example.myapplication.data.source.MockData
import com.example.myapplication.data.sync.HafziSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class DatabaseUserRepository @JvmOverloads constructor(
    private val database: HafziDatabase,
    private val authRepository: AuthRepository? = null,
    private val cloudHafziRepository: CloudHafziRepository = CloudHafziRepository(),
    private val context: Context? = null,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : UserRepository {

    private val userDao = database.userDao()
    private val studentProfileDao = database.studentProfileDao()
    private val auditLogDao = database.auditLogDao()
    private val syncQueueDao = database.syncQueueDao()

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _loginHistory = MutableStateFlow<List<LoginHistoryRecord>>(MockData.loginHistoryList)

    override val users: StateFlow<List<User>> = userDao.getAllUsers().map { list ->
        list.map { mapEntityToUser(it) }
    }.stateIn(scope, SharingStarted.Eagerly, MockData.usersList)

    fun refreshUserProfile(userId: String) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                cloudHafziRepository.fetchProfile(userId, database)
                cloudHafziRepository.fetchStudentProfile(userId, database)
            }
        }
    }

    override fun getUsers(): Flow<List<User>> {
        return userDao.getAllUsers().map { list ->
            list.map { mapEntityToUser(it) }
        }
    }

    override fun getUserById(id: String): User? {
        refreshUserProfile(id)
        return runBlocking(Dispatchers.IO) {
            val entity = userDao.getUserById(id)
            if (entity != null) mapEntityToUser(entity) else null
        }
    }

    override fun getUsersByRole(role: UserRole): Flow<List<User>> {
        return userDao.getUsersByRole(role.name).map { list ->
            list.map { mapEntityToUser(it) }
        }
    }

    override fun getStudentsByTeacher(teacherId: String): Flow<List<User>> {
        return userDao.getAllUsers().map { list ->
            list.map { mapEntityToUser(it) }.filter { student ->
                student.role == UserRole.STUDENT && (
                        student.assignedTeacherId == teacherId ||
                                (getUserById(teacherId)?.studentIds?.contains(student.id) == true)
                        )
            }
        }
    }

    override fun updateUser(user: User, performingUser: User?): Boolean {
        val actor = performingUser ?: authRepository?.currentUser
            ?: throw SecurityException("Authentication required")

        val isAuthorized = actor.isAdmin || actor.id == user.id ||
                (actor.isTeacher && (user.assignedTeacherId == actor.id || actor.studentIds.contains(user.id)))
        if (!isAuthorized) {
            throw SecurityException("Unauthorized: User ${actor.id} cannot update user ${user.id}")
        }

        return runBlocking(Dispatchers.IO) {
            val existing = userDao.getUserById(user.id) ?: return@runBlocking false

            val updatedEntity = UserEntity(
                id = user.id,
                email = user.email,
                passwordHash = existing.passwordHash,
                salt = existing.salt,
                name = user.name,
                role = user.role.name,
                teacherId = user.assignedTeacherId,
                status = existing.status,
                phoneNumber = user.phoneNumber,
                avatarUrl = user.avatarUrl,
                studentIdsJson = "[${user.studentIds.joinToString(",") { "\"$it\"" }}]",
                requiresPasswordChange = user.requiresPasswordChange
            )
            userDao.updateUser(updatedEntity)

            if (user.isStudent && user.studentProfile != null) {
                val prof = user.studentProfile
                studentProfileDao.insertProfile(
                    StudentProfileEntity(
                        userId = user.id,
                        assignedTeacherId = user.assignedTeacherId,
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

            // Cloud Sync Integration: Enqueue sync item & trigger HafziSyncWorker
            syncQueueDao.insertSyncItem(
                SyncQueueEntity(
                    entityType = "profile",
                    entityId = updatedEntity.id,
                    operation = "UPDATE",
                    payloadJson = json.encodeToString(updatedEntity.toProfileDto())
                )
            )

            if (user.isStudent) {
                val profEntity = studentProfileDao.getProfileByUserId(user.id)
                if (profEntity != null) {
                    syncQueueDao.insertSyncItem(
                        SyncQueueEntity(
                            entityType = "student_profile",
                            entityId = user.id,
                            operation = "UPDATE",
                            payloadJson = json.encodeToString(profEntity.toStudentProfileDto())
                        )
                    )
                }
            }

            context?.let { HafziSyncWorker.syncNow(it) }

            auditLogDao.insertLog(
                AuditLogEntity(
                    id = "audit_update_user_${System.currentTimeMillis()}",
                    actorUserId = actor.id,
                    action = "UPDATE_USER",
                    targetUserId = user.id,
                    details = "Updated user profile for ${user.name} by actor ${actor.id}",
                    timestamp = System.currentTimeMillis()
                )
            )
            true
        }
    }

    override fun assignStudentToTeacher(studentId: String, teacherId: String?, performingUser: User?): Boolean {
        val actor = performingUser ?: authRepository?.currentUser
            ?: throw SecurityException("Authentication required")

        return runBlocking(Dispatchers.IO) {
            val studentEntity = userDao.getUserById(studentId) ?: return@runBlocking false
            if (studentEntity.role != "STUDENT") return@runBlocking false

            val oldTeacherId = studentEntity.teacherId
            val isAuthorized = actor.isTeacherManager || (actor.isTeacher && (actor.id == teacherId || actor.id == oldTeacherId || actor.studentIds.contains(studentId)))
            if (!isAuthorized) {
                throw SecurityException("Unauthorized: Only TEACHER_MANAGER or assigned TEACHER can perform student assignment")
            }

            // Update student
            val updatedStudentEntity = studentEntity.copy(teacherId = teacherId)
            userDao.updateUser(updatedStudentEntity)

            // Update profile
            val prof = studentProfileDao.getProfileByUserId(studentId)
            if (prof != null) {
                studentProfileDao.updateProfile(prof.copy(assignedTeacherId = teacherId))
            }

            // Update old teacher studentIds
            if (oldTeacherId != null) {
                val oldTeacherEntity = userDao.getUserById(oldTeacherId)
                if (oldTeacherEntity != null) {
                    val currentIds = parseStudentIds(oldTeacherEntity.studentIdsJson).filter { it != studentId }
                    userDao.updateUser(oldTeacherEntity.copy(studentIdsJson = formatStudentIds(currentIds)))
                }
            }

            // Update new teacher studentIds
            if (teacherId != null) {
                val newTeacherEntity = userDao.getUserById(teacherId)
                if (newTeacherEntity != null) {
                    val currentIds = parseStudentIds(newTeacherEntity.studentIdsJson)
                    if (!currentIds.contains(studentId)) {
                        val updatedIds = currentIds + studentId
                        userDao.updateUser(newTeacherEntity.copy(studentIdsJson = formatStudentIds(updatedIds)))
                    }
                }
            }

            // Cloud Sync Integration: Enqueue sync item & trigger HafziSyncWorker
            val finalStudentEntity = userDao.getUserById(studentId)
            if (finalStudentEntity != null) {
                syncQueueDao.insertSyncItem(
                    SyncQueueEntity(
                        entityType = "profile",
                        entityId = studentId,
                        operation = "UPDATE",
                        payloadJson = json.encodeToString(finalStudentEntity.toProfileDto())
                    )
                )
            }
            val updatedProf = studentProfileDao.getProfileByUserId(studentId)
            if (updatedProf != null) {
                syncQueueDao.insertSyncItem(
                    SyncQueueEntity(
                        entityType = "student_profile",
                        entityId = studentId,
                        operation = "UPDATE",
                        payloadJson = json.encodeToString(updatedProf.toStudentProfileDto())
                    )
                )
            }

            context?.let { HafziSyncWorker.syncNow(it) }

            auditLogDao.insertLog(
                AuditLogEntity(
                    id = "audit_assign_${System.currentTimeMillis()}",
                    actorUserId = actor.id,
                    action = "ASSIGN_STUDENT_TEACHER",
                    targetUserId = studentId,
                    details = "Assigned student $studentId to teacher $teacherId (previous: $oldTeacherId) by actor ${actor.id}",
                    timestamp = System.currentTimeMillis()
                )
            )

            true
        }
    }

    override fun updateStudentStatus(studentId: String, newStatus: String, performingUser: User?): Boolean {
        val actor = performingUser ?: authRepository?.currentUser
            ?: throw SecurityException("Authentication required")

        if (!actor.isTeacherManager) {
            throw SecurityException("Unauthorized: Only TEACHER_MANAGER can update student status")
        }

        return runBlocking(Dispatchers.IO) {
            val entity = userDao.getUserById(studentId) ?: return@runBlocking false
            val updated = entity.copy(status = newStatus)
            userDao.updateUser(updated)

            syncQueueDao.insertSyncItem(
                SyncQueueEntity(
                    entityType = "profile",
                    entityId = studentId,
                    operation = "UPDATE",
                    payloadJson = json.encodeToString(updated.toProfileDto())
                )
            )

            context?.let { HafziSyncWorker.syncNow(it) }

            auditLogDao.insertLog(
                AuditLogEntity(
                    id = "audit_status_${System.currentTimeMillis()}",
                    actorUserId = actor.id,
                    action = "UPDATE_STUDENT_STATUS",
                    targetUserId = studentId,
                    details = "Set student $studentId status to $newStatus by ${actor.name}",
                    timestamp = System.currentTimeMillis()
                )
            )
            true
        }
    }

    override fun promoteToTeacher(userId: String, performingUser: User?): Boolean {
        val actor = performingUser ?: authRepository?.currentUser
            ?: throw SecurityException("Authentication required")

        if (!actor.isTeacherManager) {
            throw SecurityException("Unauthorized: Only TEACHER_MANAGER can promote users to TEACHER")
        }

        return runBlocking(Dispatchers.IO) {
            val entity = userDao.getUserById(userId) ?: return@runBlocking false
            val updated = entity.copy(
                role = UserRole.TEACHER.name,
                status = "ACTIVE",
                teacherId = null
            )
            userDao.updateUser(updated)

            syncQueueDao.insertSyncItem(
                SyncQueueEntity(
                    entityType = "profile",
                    entityId = userId,
                    operation = "UPDATE",
                    payloadJson = json.encodeToString(updated.toProfileDto())
                )
            )

            context?.let { HafziSyncWorker.syncNow(it) }

            auditLogDao.insertLog(
                AuditLogEntity(
                    id = "audit_promote_${System.currentTimeMillis()}",
                    actorUserId = actor.id,
                    action = "PROMOTE_TO_TEACHER",
                    targetUserId = userId,
                    details = "Promoted user $userId to ACTIVE TEACHER by ${actor.name}",
                    timestamp = System.currentTimeMillis()
                )
            )
            true
        }
    }

    override fun updateUserRole(userId: String, newRole: UserRole, performingUser: User?): Boolean {
        val actor = performingUser ?: authRepository?.currentUser
            ?: throw SecurityException("Authentication required")

        if (!actor.isTeacherManager) {
            throw SecurityException("Unauthorized: Only TEACHER_MANAGER can update user roles")
        }

        return runBlocking(Dispatchers.IO) {
            val entity = userDao.getUserById(userId) ?: return@runBlocking false
            val updated = entity.copy(role = newRole.name)
            userDao.updateUser(updated)

            // Cloud Sync Integration: Enqueue sync item & trigger HafziSyncWorker
            syncQueueDao.insertSyncItem(
                SyncQueueEntity(
                    entityType = "profile",
                    entityId = userId,
                    operation = "UPDATE",
                    payloadJson = json.encodeToString(updated.toProfileDto())
                )
            )

            context?.let { HafziSyncWorker.syncNow(it) }

            auditLogDao.insertLog(
                AuditLogEntity(
                    id = "audit_role_${System.currentTimeMillis()}",
                    actorUserId = actor.id,
                    action = "UPDATE_ROLE",
                    targetUserId = userId,
                    details = "Updated role of user $userId to ${newRole.name} by ${actor.id}",
                    timestamp = System.currentTimeMillis()
                )
            )
            true
        }
    }

    override fun registerUserByAdmin(user: User, password: String, performingUser: User?): Result<User> {
        val actor = performingUser ?: authRepository?.currentUser
            ?: throw SecurityException("Authentication required")

        if (!actor.isAdmin && !actor.isTeacher) {
            throw SecurityException("Unauthorized: Only admin or teacher can register new users")
        }

        return runBlocking(Dispatchers.IO) {
            val existing = userDao.getUserByEmail(user.email)
            if (existing != null) {
                return@runBlocking Result.failure(IllegalArgumentException("User with email ${user.email} already exists"))
            }

            val salt = com.example.myapplication.auth.PasswordHasher.generateSalt()
            val hash = com.example.myapplication.auth.PasswordHasher.hashPassword(password, salt)

            val entity = UserEntity(
                id = user.id,
                email = user.email,
                passwordHash = hash,
                salt = salt,
                name = user.name,
                role = user.role.name,
                teacherId = user.assignedTeacherId,
                status = "ACTIVE",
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
                        assignedTeacherId = user.assignedTeacherId,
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

            // Cloud Sync Integration: Enqueue sync item & trigger HafziSyncWorker
            syncQueueDao.insertSyncItem(
                SyncQueueEntity(
                    entityType = "profile",
                    entityId = entity.id,
                    operation = "INSERT",
                    payloadJson = json.encodeToString(entity.toProfileDto())
                )
            )

            if (user.isStudent && user.studentProfile != null) {
                val profEntity = studentProfileDao.getProfileByUserId(user.id)
                if (profEntity != null) {
                    syncQueueDao.insertSyncItem(
                        SyncQueueEntity(
                            entityType = "student_profile",
                            entityId = user.id,
                            operation = "INSERT",
                            payloadJson = json.encodeToString(profEntity.toStudentProfileDto())
                        )
                    )
                }
            }

            context?.let { HafziSyncWorker.syncNow(it) }

            auditLogDao.insertLog(
                AuditLogEntity(
                    id = "audit_reg_admin_${System.currentTimeMillis()}",
                    actorUserId = actor.id,
                    action = "REGISTER_USER_ADMIN",
                    targetUserId = user.id,
                    details = "Admin/Teacher ${actor.id} registered user ${user.name} (${user.role.name})",
                    timestamp = System.currentTimeMillis()
                )
            )

            Result.success(user)
        }
    }

    override suspend fun refreshUsers(): List<User> = withContext(Dispatchers.IO) {
        val entities = userDao.getAllUsersList()
        entities.map { mapEntityToUser(it) }
    }

    override fun registerStudentByManager(
        name: String,
        email: String,
        password: String,
        phoneNumber: String,
        currentJuz: Int,
        targetSabaq: String,
        targetSabqi: String,
        targetManzil: String,
        assignedGroup: String,
        teacherId: String?,
        performingUser: User?
    ): Result<User> = runBlocking(Dispatchers.IO) {
        val actor = performingUser ?: authRepository?.currentUser
            ?: return@runBlocking Result.failure(SecurityException("Authentication required"))

        if (!actor.isAdmin && !actor.isTeacherManager) {
            return@runBlocking Result.failure(SecurityException("Unauthorized: Only TEACHER_MANAGER can register students"))
        }

        val existing = userDao.getUserByEmail(email)
        if (existing != null) {
            return@runBlocking Result.failure(IllegalArgumentException("Student with email $email already exists"))
        }

        // Automatic load-balancing across active teachers if teacherId is null or blank
        val resolvedTeacherId = if (!teacherId.isNullOrBlank()) {
            teacherId
        } else {
            val allTeachers = userDao.getStudentsByTeacherList("") // or teachers
            val teachers = userDao.getAllUsersList().filter { it.role == "TEACHER" && it.status == "ACTIVE" }
            if (teachers.isNotEmpty()) {
                teachers.minByOrNull { t ->
                    userDao.getStudentsByTeacherList(t.id).size
                }?.id
            } else null
        }

        val studentId = "student_${java.util.UUID.randomUUID().toString().take(8)}"
        val salt = com.example.myapplication.auth.PasswordHasher.generateSalt()
        val hash = com.example.myapplication.auth.PasswordHasher.hashPassword(password, salt)

        val entity = UserEntity(
            id = studentId,
            email = email.trim(),
            passwordHash = hash,
            salt = salt,
            name = name.trim(),
            role = UserRole.STUDENT.name,
            teacherId = resolvedTeacherId,
            status = "ACTIVE",
            phoneNumber = phoneNumber.trim(),
            avatarUrl = "",
            studentIdsJson = "[]",
            requiresPasswordChange = false
        )
        userDao.insertUser(entity)

        studentProfileDao.insertProfile(
            StudentProfileEntity(
                userId = studentId,
                assignedTeacherId = resolvedTeacherId,
                targetSabaq = targetSabaq,
                targetSabqi = targetSabqi,
                targetManzil = targetManzil,
                currentJuz = currentJuz,
                currentSurahNumber = 1,
                currentAyahNumber = 1,
                assignedGroup = assignedGroup,
                totalAyahsMemorized = 0,
                totalSurahsCompleted = 0
            )
        )

        auditLogDao.insertLog(
            AuditLogEntity(
                id = "audit_reg_mgr_${System.currentTimeMillis()}",
                actorUserId = actor.id,
                action = "REGISTER_STUDENT_BY_MANAGER",
                targetUserId = studentId,
                details = "Manager ${actor.name} registered and activated student ${name.trim()} (Teacher: $resolvedTeacherId)",
                timestamp = System.currentTimeMillis()
            )
        )

        val newUser = User(
            id = studentId,
            name = name.trim(),
            email = email.trim(),
            role = UserRole.STUDENT,
            status = "ACTIVE",
            phoneNumber = phoneNumber.trim(),
            assignedTeacherId = resolvedTeacherId,
            studentProfile = StudentProfile(
                currentJuz = currentJuz,
                dailySabaqTarget = targetSabaq,
                dailySabqiTarget = targetSabqi,
                dailyManzilTarget = targetManzil,
                assignedGroup = assignedGroup
            )
        )
        Result.success(newUser)
    }

    override fun getLoginHistory(): Flow<List<LoginHistoryRecord>> = _loginHistory

    override fun addLoginHistory(record: LoginHistoryRecord) {
        val current = _loginHistory.value.toMutableList()
        current.add(0, record)
        _loginHistory.value = current
    }

    override fun login(email: String): User? {
        return runBlocking(Dispatchers.IO) {
            val foundEntity = userDao.getUserByEmail(email)
            val user = if (foundEntity != null) {
                mapEntityToUser(foundEntity)
            } else {
                users.value.firstOrNull()
            }

            if (user != null) {
                addLoginHistory(
                    LoginHistoryRecord(
                        userId = user.id,
                        userName = user.name,
                        role = user.role,
                        loginTimestamp = System.currentTimeMillis()
                    )
                )
            }
            user
        }
    }

    private fun parseStudentIds(json: String): List<String> {
        return try {
            json.replace("[", "")
                .replace("]", "")
                .replace("\"", "")
                .split(",")
                .filter { it.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun formatStudentIds(ids: List<String>): String {
        return "[${ids.joinToString(",") { "\"$it\"" }}]"
    }

    private fun mapEntityToUser(entity: UserEntity): User {
        val role = try {
            UserRole.valueOf(entity.role)
        } catch (_: Exception) {
            UserRole.STUDENT
        }

        val profileEntity = if (role == UserRole.STUDENT) {
            runBlocking(Dispatchers.IO) { studentProfileDao.getProfileByUserId(entity.id) }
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

        val studentIds = parseStudentIds(entity.studentIdsJson)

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
