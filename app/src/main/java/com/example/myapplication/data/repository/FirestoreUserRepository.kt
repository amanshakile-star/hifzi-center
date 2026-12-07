package com.example.myapplication.data.repository

import android.util.Log
import com.example.myapplication.data.model.LoginHistoryRecord
import com.example.myapplication.data.model.StudentProfile
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.source.MockData
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions

class FirestoreUserRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val authRepository: AuthRepository? = null
) : UserRepository {

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("FirestoreUserRepository", "Unhandled coroutine exception in scope", throwable)
    }
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    private val profilesCollection = firestore.collection("profiles")
    private val studentProfilesCollection = firestore.collection("student_profiles")
    private val auditLogsCollection = firestore.collection("audit_logs")

    private val _usersStateFlow = MutableStateFlow<List<User>>(emptyList())
    override val users: StateFlow<List<User>> = _usersStateFlow.asStateFlow()

    private val activeListeners = mutableListOf<ListenerRegistration>()

    init {
        try {
            FirebaseAuth.getInstance().addAuthStateListener { auth ->
                if (auth.currentUser != null) {
                    scope.launch {
                        refreshUsers()
                        startListening()
                    }
                } else {
                    clearListeners()
                    _usersStateFlow.value = emptyList()
                }
            }
            if (FirebaseAuth.getInstance().currentUser != null) {
                scope.launch {
                    refreshUsers()
                    startListening()
                }
            }
        } catch (e: Exception) {
            Log.w("FirestoreUserRepository", "FirebaseAuth listener registration skipped: ${e.message}")
        }
    }

    @Synchronized
    private fun clearListeners() {
        activeListeners.forEach { runCatching { it.remove() } }
        activeListeners.clear()
    }

    @Synchronized
    private fun startListening() {
        clearListeners()
        val auth = try { FirebaseAuth.getInstance() } catch (_: Exception) { null }
        val currentUser = auth?.currentUser ?: run {
            Log.d("FirestoreUserRepository", "Not starting snapshot listener: unauthenticated")
            return
        }
        val uid = currentUser.uid

        scope.launch {
            val ownDoc = runCatching { profilesCollection.document(uid).get().await() }.getOrNull()
            val role = ownDoc?.getString("role") ?: "STUDENT"

            when (role) {
                UserRole.TEACHER_MANAGER.name -> {
                    activeListeners += profilesCollection.addSnapshotListener { _, err ->
                        if (err != null) {
                            Log.w("FirestoreUserRepository", "Manager profiles listener: ${err.message}")
                            return@addSnapshotListener
                        }
                        scope.launch { refreshUsers() }
                    }
                    activeListeners += studentProfilesCollection.addSnapshotListener { _, err ->
                        if (err != null) {
                            Log.w("FirestoreUserRepository", "Manager student_profiles listener: ${err.message}")
                            return@addSnapshotListener
                        }
                        scope.launch { refreshUsers() }
                    }
                }
                UserRole.TEACHER.name -> {
                    activeListeners += profilesCollection.document(uid).addSnapshotListener { _, err ->
                        if (err == null) scope.launch { refreshUsers() }
                    }
                    activeListeners += profilesCollection.whereEqualTo("assigned_teacher_id", uid)
                        .addSnapshotListener { _, err ->
                            if (err != null) {
                                Log.w("FirestoreUserRepository", "Teacher assigned students listener: ${err.message}")
                                return@addSnapshotListener
                            }
                            scope.launch { refreshUsers() }
                        }
                    activeListeners += studentProfilesCollection.whereEqualTo("assigned_teacher_id", uid)
                        .addSnapshotListener { _, err ->
                            if (err != null) {
                                Log.w("FirestoreUserRepository", "Teacher student_profiles listener: ${err.message}")
                                return@addSnapshotListener
                            }
                            scope.launch { refreshUsers() }
                        }
                }
                else -> {
                    activeListeners += profilesCollection.document(uid).addSnapshotListener { _, err ->
                        if (err == null) scope.launch { refreshUsers() }
                    }
                    activeListeners += studentProfilesCollection.document(uid).addSnapshotListener { _, err ->
                        if (err == null) scope.launch { refreshUsers() }
                    }
                }
            }
        }
    }

    override suspend fun refreshUsers(): List<User> = withContext(Dispatchers.IO) {
        val auth = try { FirebaseAuth.getInstance() } catch (_: Exception) { null }
        val currentUser = auth?.currentUser
        if (currentUser == null) {
            _usersStateFlow.value = emptyList()
            return@withContext emptyList()
        }
        val uid = currentUser.uid
        try {
            val ownProfileDoc = profilesCollection.document(uid).get().await()
            val role = ownProfileDoc.getString("role") ?: UserRole.STUDENT.name

            val userList: List<User> = when (role) {
                UserRole.TEACHER_MANAGER.name -> {
                    val profilesSnapshot = profilesCollection.get().await()
                    val studentProfilesSnapshot = runCatching { studentProfilesCollection.get().await() }.getOrNull()
                    val studentDocsMap = studentProfilesSnapshot?.documents?.associateBy { it.id } ?: emptyMap()
                    profilesSnapshot.documents.map { doc ->
                        mapDocToUser(doc, studentDocsMap[doc.id])
                    }
                }
                UserRole.TEACHER.name -> {
                    val assignedStudentsSnap = runCatching {
                        profilesCollection.whereEqualTo("assigned_teacher_id", uid).get().await()
                    }.getOrNull()
                    val assignedStudentProfsSnap = runCatching {
                        studentProfilesCollection.whereEqualTo("assigned_teacher_id", uid).get().await()
                    }.getOrNull()
                    val studentDocsMap = assignedStudentProfsSnap?.documents?.associateBy { it.id } ?: emptyMap()

                    val combinedDocs = linkedMapOf<String, DocumentSnapshot>()
                    if (ownProfileDoc.exists()) combinedDocs[ownProfileDoc.id] = ownProfileDoc
                    assignedStudentsSnap?.documents?.forEach { combinedDocs[it.id] = it }

                    combinedDocs.values.map { doc ->
                        val sDoc = studentDocsMap[doc.id] ?: if (doc.getString("role") == UserRole.STUDENT.name) {
                            runCatching { studentProfilesCollection.document(doc.id).get().await() }.getOrNull()
                        } else null
                        mapDocToUser(doc, sDoc)
                    }
                }
                else -> {
                    val ownStudentDoc = runCatching { studentProfilesCollection.document(uid).get().await() }.getOrNull()
                    val list = mutableListOf<User>()
                    if (ownProfileDoc.exists()) {
                        val me = mapDocToUser(ownProfileDoc, ownStudentDoc)
                        list.add(me)
                        val teacherId = me.assignedTeacherId
                        if (!teacherId.isNullOrBlank()) {
                            runCatching {
                                val tDoc = profilesCollection.document(teacherId).get().await()
                                if (tDoc.exists()) list.add(mapDocToUser(tDoc))
                            }
                        }
                    }
                    list
                }
            }

            _usersStateFlow.value = userList
            userList
        } catch (ex: Exception) {
            Log.e("FirestoreUserRepository", "refreshUsers failed: ${ex.message}", ex)
            _usersStateFlow.value
        }
    }

    override fun getUsers(): Flow<List<User>> = _usersStateFlow

    override fun getUserById(id: String): User? = runBlocking(Dispatchers.IO) {
        try {
            val doc = profilesCollection.document(id).get().await()
            if (!doc.exists()) return@runBlocking null
            val studentDoc = if (doc.getString("role") == UserRole.STUDENT.name) {
                studentProfilesCollection.document(id).get().await()
            } else null
            mapDocToUser(doc, studentDoc)
        } catch (ex: Exception) {
            null
        }
    }

    override fun getUsersByRole(role: UserRole): Flow<List<User>> = callbackFlow {
        val query = profilesCollection.whereEqualTo("role", role.name)
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.map { mapDocToUser(it) }
                trySend(list)
            }
        }
        awaitClose { listener.remove() }
    }.flowOn(Dispatchers.IO)

    override fun getStudentsByTeacher(teacherId: String): Flow<List<User>> = callbackFlow {
        val query = profilesCollection
            .whereEqualTo("role", UserRole.STUDENT.name)
            .whereEqualTo("assigned_teacher_id", teacherId)
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.map { mapDocToUser(it) }
                trySend(list)
            }
        }
        awaitClose { listener.remove() }
    }.flowOn(Dispatchers.IO)

    override fun updateUser(user: User, performingUser: User?): Boolean = runBlocking(Dispatchers.IO) {
        val actor = performingUser ?: authRepository?.currentUser
            ?: throw SecurityException("Authentication required")

        val isAuthorized = actor.isTeacherManager || actor.id == user.id ||
                (actor.isTeacher && user.assignedTeacherId == actor.id)
        if (!isAuthorized) {
            throw SecurityException("Unauthorized: User ${actor.id} cannot update user ${user.id}")
        }

        try {
            val updates = mutableMapOf<String, Any>(
                "name" to user.name,
                "phone_number" to user.phoneNumber,
                "avatar_url" to user.avatarUrl,
                "updated_at" to FieldValue.serverTimestamp()
            )

            // Privileged fields can only be updated by TEACHER_MANAGER
            if (actor.isTeacherManager) {
                updates["role"] = user.role.name
                user.assignedTeacherId?.let { updates["assigned_teacher_id"] = it }
                updates["requires_password_change"] = user.requiresPasswordChange
            }

            profilesCollection.document(user.id).update(updates).await()

            // Update student profile learning targets
            if (user.isStudent && user.studentProfile != null) {
                val prof = user.studentProfile
                val studentUpdates = mutableMapOf<String, Any>(
                    "target_sabaq" to prof.dailySabaqTarget,
                    "target_sabqi" to prof.dailySabqiTarget,
                    "target_manzil" to prof.dailyManzilTarget,
                    "updated_at" to FieldValue.serverTimestamp()
                )
                if (actor.isTeacher || actor.isTeacherManager) {
                    studentUpdates["current_juz"] = prof.currentJuz
                    studentUpdates["current_surah_number"] = prof.currentSurahNumber
                    studentUpdates["current_ayah_number"] = prof.currentAyahNumber
                    studentUpdates["assigned_group"] = prof.assignedGroup
                    studentUpdates["total_ayahs_memorized"] = prof.totalAyahsMemorized
                    studentUpdates["total_surahs_completed"] = prof.totalSurahsCompleted
                }
                studentProfilesCollection.document(user.id).update(studentUpdates).await()
            }

            // Append audit log
            val logData = hashMapOf(
                "actor_user_id" to actor.id,
                "action" to "UPDATE_USER",
                "target_user_id" to user.id,
                "details" to "Updated profile for ${user.name}",
                "timestamp" to FieldValue.serverTimestamp()
            )
            auditLogsCollection.add(logData).await()

            true
        } catch (ex: Exception) {
            android.util.Log.e("FirestoreUserRepo", "updateUser failed: ${ex.message}", ex)
            false
        }
    }

    override fun updateStudentTargets(
        studentId: String,
        targetSabaq: String,
        targetSabqi: String,
        targetManzil: String,
        performingUser: User?
    ): Result<Unit> = runBlocking(Dispatchers.IO) {
        val currentAuthUid = try { FirebaseAuth.getInstance().currentUser?.uid } catch (_: Exception) { null }
        val actorId = performingUser?.id?.takeIf { it.isNotBlank() }
            ?: authRepository?.currentUser?.id
            ?: currentAuthUid
            ?: return@runBlocking Result.failure(SecurityException("Authentication required"))

        try {
            val actorDoc = profilesCollection.document(actorId).get().await()
            val actorRole = actorDoc.getString("role") ?: performingUser?.role?.name ?: ""
            val actorStatus = actorDoc.getString("status") ?: performingUser?.status ?: ""
            val isManager = actorRole == UserRole.TEACHER_MANAGER.name && actorStatus.equals("ACTIVE", ignoreCase = true)
            val isTeacher = actorRole == UserRole.TEACHER.name && actorStatus.equals("ACTIVE", ignoreCase = true)

            if (!isManager && !isTeacher) {
                return@runBlocking Result.failure(SecurityException("Only active Teachers or Teacher Managers can update student lesson limits"))
            }

            if (isTeacher && !isManager) {
                val studentProfileDoc = profilesCollection.document(studentId).get().await()
                val assignedTeacherId = studentProfileDoc.getString("assigned_teacher_id")
                if (assignedTeacherId != actorId) {
                    return@runBlocking Result.failure(SecurityException("You are not assigned to this student"))
                }
            }

            val updates = hashMapOf<String, Any>(
                "user_id" to studentId,
                "target_sabaq" to targetSabaq,
                "target_sabqi" to targetSabqi,
                "target_manzil" to targetManzil,
                "updated_at" to FieldValue.serverTimestamp()
            )
            studentProfilesCollection.document(studentId).set(updates, SetOptions.merge()).await()

            runCatching {
                auditLogsCollection.add(
                    hashMapOf(
                        "actor_user_id" to actorId,
                        "action" to "UPDATE_LESSON_TARGETS",
                        "target_user_id" to studentId,
                        "details" to "Updated Sabaq=$targetSabaq | Sabqi=$targetSabqi | Manzil=$targetManzil",
                        "timestamp" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            refreshUsers()
            Result.success(Unit)
        } catch (ex: Exception) {
            Log.e("FirestoreUserRepository", "updateStudentTargets failed: ${ex.message}", ex)
            Result.failure(ex)
        }
    }

    private suspend fun resolveActor(performingUser: User?): User {
        if (performingUser != null && performingUser.isTeacherManager) return performingUser
        authRepository?.currentUser?.let { if (it.isTeacherManager) return it }
        val currentAuthUser = try { FirebaseAuth.getInstance().currentUser } catch (_: Exception) { null }
            ?: throw SecurityException("Authentication required: No active session")
        val inMemory = _usersStateFlow.value.find { it.id == currentAuthUser.uid }
        if (inMemory != null && inMemory.isTeacherManager) return inMemory

        try {
            val doc = profilesCollection.document(currentAuthUser.uid).get().await()
            if (doc.exists()) {
                val role = doc.getString("role")
                val status = doc.getString("status")
                if (role == UserRole.TEACHER_MANAGER.name && status.equals("ACTIVE", ignoreCase = true)) {
                    return mapDocToUser(doc)
                }
            }
        } catch (e: Exception) {
            Log.w("FirestoreUserRepository", "Actor resolution profile query: ${e.message}")
        }
        throw SecurityException("Unauthorized: Only active TEACHER_MANAGER can perform this action")
    }

    override fun assignStudentToTeacherResult(studentId: String, teacherId: String?, performingUser: User?): Result<Unit> = runBlocking(Dispatchers.IO) {
        val actor = try {
            resolveActor(performingUser)
        } catch (ex: Exception) {
            return@runBlocking Result.failure(ex)
        }

        try {
            // If assigning to a teacher, ensure the target account is an ACTIVE TEACHER
            if (teacherId != null) {
                val targetTeacherDoc = profilesCollection.document(teacherId).get().await()
                if (!targetTeacherDoc.exists()) {
                    return@runBlocking Result.failure(IllegalArgumentException("Target teacher $teacherId does not exist"))
                }
                val teacherRole = targetTeacherDoc.getString("role")
                val teacherStatus = targetTeacherDoc.getString("status")
                if (teacherRole != UserRole.TEACHER.name || !teacherStatus.equals("ACTIVE", ignoreCase = true)) {
                    return@runBlocking Result.failure(IllegalStateException("Students can only be assigned to an ACTIVE TEACHER (found role: $teacherRole, status: $teacherStatus)"))
                }
            }

            // Find current assigned teacher to update counts
            val studentDoc = profilesCollection.document(studentId).get().await()
            val previousTeacherId = if (studentDoc.exists()) studentDoc.getString("assigned_teacher_id") else null

            val batch = firestore.batch()
            val profileRef = profilesCollection.document(studentId)
            val studentProfileRef = studentProfilesCollection.document(studentId)

            val updates = mapOf(
                "assigned_teacher_id" to teacherId,
                "updated_at" to FieldValue.serverTimestamp()
            )
            batch.set(profileRef, updates, com.google.firebase.firestore.SetOptions.merge())
            batch.set(studentProfileRef, updates, com.google.firebase.firestore.SetOptions.merge())

            // Reassign active assignments so the new teacher gains access and the old teacher loses access
            if (teacherId != null) {
                try {
                    val activeAssignments = firestore.collection("assignments")
                        .whereEqualTo("student_id", studentId)
                        .whereIn("status", listOf("ASSIGNED", "PRACTICE_IN_PROGRESS", "SUBMITTED", "UNDER_REVIEW", "REVISION_REQUESTED"))
                        .get().await()
                    for (doc in activeAssignments.documents) {
                        batch.update(doc.reference, mapOf(
                            "teacher_id" to teacherId,
                            "updated_at" to FieldValue.serverTimestamp()
                        ))
                    }

                    val pendingSubmissions = firestore.collection("submissions")
                        .whereEqualTo("student_id", studentId)
                        .whereIn("status", listOf("SUBMITTED", "UNDER_REVIEW"))
                        .get().await()
                    for (doc in pendingSubmissions.documents) {
                        batch.update(doc.reference, mapOf(
                            "teacher_id" to teacherId,
                            "updated_at" to FieldValue.serverTimestamp()
                        ))
                    }
                } catch (ex: Exception) {
                    Log.w("FirestoreUserRepository", "Batch update assignments notice: ${ex.message}")
                }
            }

            // Decrement previous teacher's assigned student count
            if (previousTeacherId != null && previousTeacherId != teacherId) {
                try {
                    val prevTeacherRef = profilesCollection.document(previousTeacherId)
                    batch.update(prevTeacherRef, "assigned_student_count", FieldValue.increment(-1))
                } catch (_: Exception) {}
            }

            // Increment new teacher's assigned student count
            if (teacherId != null && teacherId != previousTeacherId) {
                try {
                    val newTeacherRef = profilesCollection.document(teacherId)
                    batch.update(newTeacherRef, "assigned_student_count", FieldValue.increment(1))
                } catch (_: Exception) {}
            }

            val actorUid = FirebaseAuth.getInstance().currentUser?.uid ?: actor.id
            val auditRef = auditLogsCollection.document()
            batch.set(auditRef, hashMapOf(
                "actor_user_id" to actorUid,
                "action" to "ASSIGN_STUDENT_TEACHER",
                "target_user_id" to studentId,
                "details" to "Assigned student $studentId to teacher $teacherId by manager ${actor.name} (previous: $previousTeacherId)",
                "timestamp" to FieldValue.serverTimestamp()
            ))

            batch.commit().await()
            scope.launch { refreshUsers() }
            Result.success(Unit)
        } catch (ex: Exception) {
            val msg = when (ex) {
                is com.google.firebase.firestore.FirebaseFirestoreException -> "Firestore error [${ex.code}]: ${ex.message}"
                else -> ex.localizedMessage ?: "Assignment failed"
            }
            Log.e("FirestoreUserRepository", "assignStudentToTeacher failed: $msg", ex)
            Result.failure(Exception(msg, ex))
        }
    }

    override fun assignStudentToTeacher(studentId: String, teacherId: String?, performingUser: User?): Boolean {
        return assignStudentToTeacherResult(studentId, teacherId, performingUser).isSuccess
    }

    override fun updateStudentStatusResult(studentId: String, newStatus: String, performingUser: User?): Result<Unit> = runBlocking(Dispatchers.IO) {
        val actor = try {
            resolveActor(performingUser)
        } catch (ex: Exception) {
            return@runBlocking Result.failure(ex)
        }

        try {
            val normalizedStatus = when (newStatus.trim().uppercase()) {
                "ACTIVE" -> "ACTIVE"
                "REJECTED" -> "REJECTED"
                "PENDING" -> "PENDING"
                else -> newStatus.trim().uppercase()
            }

            profilesCollection.document(studentId).update(
                mapOf(
                    "status" to normalizedStatus,
                    "updated_at" to FieldValue.serverTimestamp()
                )
            ).await()

            val actorUid = FirebaseAuth.getInstance().currentUser?.uid ?: actor.id
            try {
                auditLogsCollection.add(hashMapOf(
                    "actor_user_id" to actorUid,
                    "action" to "UPDATE_STUDENT_STATUS",
                    "target_user_id" to studentId,
                    "details" to "Manager ${actor.name} set student $studentId status to $normalizedStatus",
                    "timestamp" to FieldValue.serverTimestamp()
                )).await()
            } catch (auditEx: Exception) {
                Log.w("FirestoreUserRepository", "Audit log append notice: ${auditEx.message}")
            }

            scope.launch { refreshUsers() }
            Result.success(Unit)
        } catch (ex: Exception) {
            val msg = when (ex) {
                is com.google.firebase.firestore.FirebaseFirestoreException -> "Firestore error [${ex.code}]: ${ex.message}"
                else -> ex.localizedMessage ?: "Status update failed"
            }
            Log.e("FirestoreUserRepository", "updateStudentStatus failed: $msg", ex)
            Result.failure(Exception(msg, ex))
        }
    }

    override fun updateStudentStatus(studentId: String, newStatus: String, performingUser: User?): Boolean {
        return updateStudentStatusResult(studentId, newStatus, performingUser).isSuccess
    }

    override fun promoteToTeacherResult(userId: String, performingUser: User?): Result<Unit> = runBlocking(Dispatchers.IO) {
        val actor = try {
            resolveActor(performingUser)
        } catch (ex: Exception) {
            return@runBlocking Result.failure(ex)
        }

        try {
            // Check previous profile to see if student had an assigned teacher
            val userDoc = profilesCollection.document(userId).get().await()
            val prevTeacherId = if (userDoc.exists()) userDoc.getString("assigned_teacher_id") else null

            val batch = firestore.batch()
            val profileRef = profilesCollection.document(userId)

            val updates = mutableMapOf<String, Any?>(
                "id" to userId,
                "role" to UserRole.TEACHER.name,
                "status" to "ACTIVE",
                "assigned_teacher_id" to null,
                "assigned_student_count" to 0L,
                "updated_at" to FieldValue.serverTimestamp()
            )
            batch.set(profileRef, updates, com.google.firebase.firestore.SetOptions.merge())

            // If user was previously assigned to a teacher, decrement that teacher's student count
            if (!prevTeacherId.isNullOrBlank()) {
                try {
                    val prevTeacherRef = profilesCollection.document(prevTeacherId)
                    batch.update(prevTeacherRef, "assigned_student_count", FieldValue.increment(-1))
                } catch (_: Exception) {}
            }

            val actorUid = FirebaseAuth.getInstance().currentUser?.uid ?: actor.id
            val auditRef = auditLogsCollection.document()
            batch.set(auditRef, hashMapOf(
                "actor_user_id" to actorUid,
                "action" to "PROMOTE_TO_TEACHER",
                "target_user_id" to userId,
                "details" to "Manager ${actor.name} promoted user $userId to ACTIVE TEACHER",
                "timestamp" to FieldValue.serverTimestamp()
            ))

            batch.commit().await()
            scope.launch { refreshUsers() }
            Result.success(Unit)
        } catch (ex: Exception) {
            val msg = when (ex) {
                is com.google.firebase.firestore.FirebaseFirestoreException -> "Firestore error [${ex.code}]: ${ex.message}"
                else -> ex.localizedMessage ?: "Promotion failed"
            }
            Log.e("FirestoreUserRepository", "promoteToTeacher failed: $msg", ex)
            Result.failure(Exception(msg, ex))
        }
    }

    override fun promoteToTeacher(userId: String, performingUser: User?): Boolean {
        return promoteToTeacherResult(userId, performingUser).isSuccess
    }

    override fun updateUserRole(userId: String, newRole: UserRole, performingUser: User?): Boolean = runBlocking(Dispatchers.IO) {
        val actor = performingUser ?: authRepository?.currentUser
            ?: throw SecurityException("Authentication required")

        if (!actor.isTeacherManager) {
            throw SecurityException("Unauthorized: Only TEACHER_MANAGER can update roles")
        }

        try {
            val updates = mutableMapOf<String, Any>(
                "role" to newRole.name,
                "updated_at" to FieldValue.serverTimestamp()
            )
            // If promoted to TEACHER, ensure status is ACTIVE and assigned_teacher_id is cleared
            if (newRole == UserRole.TEACHER) {
                updates["status"] = "ACTIVE"
                updates["assigned_teacher_id"] = ""
            }

            profilesCollection.document(userId).update(updates).await()

            auditLogsCollection.add(hashMapOf(
                "actor_user_id" to actor.id,
                "action" to "UPDATE_USER_ROLE",
                "target_user_id" to userId,
                "details" to "Updated role to ${newRole.name}",
                "timestamp" to FieldValue.serverTimestamp()
            )).await()

            scope.launch { refreshUsers() }
            true
        } catch (ex: Exception) {
            android.util.Log.e("FirestoreUserRepo", "updateUserRole failed: ${ex.message}", ex)
            false
        }
    }

    override fun registerUserByAdmin(user: User, password: String, performingUser: User?): Result<User> = runBlocking(Dispatchers.IO) {
        val actor = performingUser ?: authRepository?.currentUser
            ?: return@runBlocking Result.failure(SecurityException("Authentication required"))

        if (!actor.isTeacherManager) {
            return@runBlocking Result.failure(SecurityException("Unauthorized: Only TEACHER_MANAGER can register staff"))
        }

        try {
            val newUserId = UUID.randomUUID().toString()
            val profileData = hashMapOf(
                "id" to newUserId,
                "name" to user.name.trim(),
                "email" to user.email.trim(),
                "role" to user.role.name,
                "phone_number" to user.phoneNumber,
                "avatar_url" to user.avatarUrl,
                "assigned_teacher_id" to user.assignedTeacherId,
                "status" to "ACTIVE",
                "requires_password_change" to true,
                "created_at" to FieldValue.serverTimestamp(),
                "updated_at" to FieldValue.serverTimestamp()
            )

            profilesCollection.document(newUserId).set(profileData).await()

            auditLogsCollection.add(hashMapOf(
                "actor_user_id" to actor.id,
                "action" to "REGISTER_USER_BY_ADMIN",
                "target_user_id" to newUserId,
                "details" to "Admin registered ${user.role.name} ${user.name}",
                "timestamp" to FieldValue.serverTimestamp()
            )).await()

            scope.launch { refreshUsers() }

            Result.success(user.copy(id = newUserId))
        } catch (ex: Exception) {
            Result.failure(ex)
        }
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

        if (!actor.isTeacherManager) {
            return@runBlocking Result.failure(SecurityException("Unauthorized: Only TEACHER_MANAGER can register students"))
        }

        // Automatic load-balancing across active teachers if teacherId is null or blank
        val resolvedTeacherId = if (!teacherId.isNullOrBlank() && teacherId != "AUTO") {
            teacherId
        } else {
            try {
                val teachersSnapshot = profilesCollection
                    .whereEqualTo("role", UserRole.TEACHER.name)
                    .whereEqualTo("status", "ACTIVE")
                    .get().await()
                if (!teachersSnapshot.isEmpty) {
                    teachersSnapshot.documents.minByOrNull { doc ->
                        doc.getLong("assigned_student_count") ?: 0L
                    }?.id
                } else null
            } catch (ex: Exception) {
                Log.w("FirestoreUserRepository", "Auto-assignment query fallback: ${ex.message}")
                null
            }
        }

        var studentUid = UUID.randomUUID().toString()

        // Create Firebase Auth user using secondary FirebaseApp instance so manager is NOT logged out
        val appOptions = try { FirebaseApp.getInstance().options } catch (_: Exception) { null }
        val appContext = try { FirebaseApp.getInstance().applicationContext } catch (_: Exception) { null }

        if (appOptions != null && appContext != null) {
            val secondaryAppName = "SecondaryStudentAuth_${System.currentTimeMillis()}"
            var secondaryApp: FirebaseApp? = null
            try {
                secondaryApp = FirebaseApp.initializeApp(appContext, appOptions, secondaryAppName)
                val secondaryAuth = FirebaseAuth.getInstance(secondaryApp)
                val authResult = secondaryAuth.createUserWithEmailAndPassword(email.trim(), password).await()
                val createdUser = authResult.user
                if (createdUser != null) {
                    studentUid = createdUser.uid
                }
                try { secondaryAuth.signOut() } catch (_: Exception) {}
            } catch (ex: Exception) {
                Log.e("FirestoreUserRepository", "Secondary Firebase Auth registration failed: ${ex.message}", ex)
                return@runBlocking Result.failure(ex)
            } finally {
                try { secondaryApp?.delete() } catch (_: Exception) {}
            }
        }

        try {
            val profileData = hashMapOf(
                "id" to studentUid,
                "name" to name.trim(),
                "email" to email.trim(),
                "role" to UserRole.STUDENT.name,
                "phone_number" to phoneNumber.trim(),
                "avatar_url" to "",
                "status" to "ACTIVE",
                "assigned_teacher_id" to resolvedTeacherId,
                "requires_password_change" to false,
                "created_at" to FieldValue.serverTimestamp(),
                "updated_at" to FieldValue.serverTimestamp()
            )
            profilesCollection.document(studentUid).set(profileData).await()

            val studentData = hashMapOf(
                "user_id" to studentUid,
                "assigned_teacher_id" to resolvedTeacherId,
                "target_sabaq" to targetSabaq,
                "target_sabqi" to targetSabqi,
                "target_manzil" to targetManzil,
                "current_juz" to currentJuz,
                "current_surah_number" to 1,
                "current_ayah_number" to 1,
                "assigned_group" to assignedGroup,
                "total_ayahs_memorized" to 0,
                "total_surahs_completed" to 0,
                "created_at" to FieldValue.serverTimestamp(),
                "updated_at" to FieldValue.serverTimestamp()
            )
            studentProfilesCollection.document(studentUid).set(studentData).await()

            if (resolvedTeacherId != null) {
                try {
                    profilesCollection.document(resolvedTeacherId).update(
                        "assigned_student_count", FieldValue.increment(1)
                    ).await()
                } catch (ex: Exception) {
                    Log.w("FirestoreUserRepository", "Could not increment teacher count: ${ex.message}")
                }
            }

            auditLogsCollection.add(hashMapOf(
                "actor_user_id" to actor.id,
                "action" to "REGISTER_STUDENT_BY_MANAGER",
                "target_user_id" to studentUid,
                "details" to "Manager ${actor.name} registered and activated student ${name.trim()} (Teacher: $resolvedTeacherId)",
                "timestamp" to FieldValue.serverTimestamp()
            )).await()

            scope.launch { refreshUsers() }

            val newStudent = User(
                id = studentUid,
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
            Result.success(newStudent)
        } catch (ex: Exception) {
            Log.e("FirestoreUserRepository", "Failed storing student profile: ${ex.message}", ex)
            Result.failure(ex)
        }
    }

    override fun getLoginHistory(): Flow<List<LoginHistoryRecord>> = callbackFlow {
        val listener = auditLogsCollection
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val logs = snapshot.documents.map { doc ->
                        LoginHistoryRecord(
                            id = doc.id,
                            userId = doc.getString("actor_user_id") ?: "",
                            userName = doc.getString("details") ?: "",
                            role = UserRole.STUDENT,
                            loginTimestamp = doc.getTimestamp("timestamp")?.toDate()?.time ?: System.currentTimeMillis(),
                            status = "SUCCESS"
                        )
                    }
                    trySend(logs)
                }
            }
        awaitClose { listener.remove() }
    }.flowOn(Dispatchers.IO)

    override fun addLoginHistory(record: LoginHistoryRecord) {
        scope.launch {
            try {
                auditLogsCollection.add(hashMapOf(
                    "actor_user_id" to record.userId,
                    "action" to "LOGIN",
                    "target_user_id" to record.userId,
                    "details" to "User ${record.userName} logged in (${record.deviceName})",
                    "timestamp" to FieldValue.serverTimestamp()
                )).await()
            } catch (_: Exception) {}
        }
    }

    override fun login(email: String): User? = runBlocking(Dispatchers.IO) {
        try {
            val query = profilesCollection.whereEqualTo("email", email.trim()).get().await()
            val doc = query.documents.firstOrNull() ?: return@runBlocking null
            val studentDoc = if (doc.getString("role") == UserRole.STUDENT.name) {
                studentProfilesCollection.document(doc.id).get().await()
            } else null
            mapDocToUser(doc, studentDoc)
        } catch (ex: Exception) {
            null
        }
    }

    private fun mapDocToUser(doc: DocumentSnapshot, studentDoc: DocumentSnapshot? = null): User {
        val roleStr = doc.getString("role") ?: "STUDENT"
        val role = try { UserRole.valueOf(roleStr) } catch (_: Exception) { UserRole.STUDENT }

        val studentProfile = if (studentDoc != null && studentDoc.exists()) {
            StudentProfile(
                currentJuz = studentDoc.getLong("current_juz")?.toInt() ?: 1,
                currentSurahNumber = studentDoc.getLong("current_surah_number")?.toInt() ?: 1,
                currentAyahNumber = studentDoc.getLong("current_ayah_number")?.toInt() ?: 1,
                assignedGroup = studentDoc.getString("assigned_group") ?: "Group A",
                dailySabaqTarget = studentDoc.getString("target_sabaq") ?: "1 Page",
                dailySabqiTarget = studentDoc.getString("target_sabqi") ?: "0.5 Juz",
                dailyManzilTarget = studentDoc.getString("target_manzil") ?: "1 Juz",
                totalAyahsMemorized = studentDoc.getLong("total_ayahs_memorized")?.toInt() ?: 0,
                totalSurahsCompleted = studentDoc.getLong("total_surahs_completed")?.toInt() ?: 0
            )
        } else if (role == UserRole.STUDENT) {
            StudentProfile()
        } else null

        val rawStatus = doc.getString("status") ?: "ACTIVE"
        val normalizedStatus = when {
            rawStatus.equals("ACTIVE", ignoreCase = true) -> "ACTIVE"
            rawStatus.equals("PENDING", ignoreCase = true) -> "PENDING"
            rawStatus.equals("REJECTED", ignoreCase = true) -> "REJECTED"
            else -> rawStatus.uppercase()
        }

        return User(
            id = doc.id,
            name = doc.getString("name") ?: "",
            email = doc.getString("email") ?: "",
            role = role,
            firebaseUid = doc.id,
            phoneNumber = doc.getString("phone_number") ?: "",
            avatarUrl = doc.getString("avatar_url") ?: "",
            assignedTeacherId = doc.getString("assigned_teacher_id"),
            studentProfile = studentProfile,
            requiresPasswordChange = doc.getBoolean("requires_password_change") ?: false,
            status = normalizedStatus
        )
    }
}
