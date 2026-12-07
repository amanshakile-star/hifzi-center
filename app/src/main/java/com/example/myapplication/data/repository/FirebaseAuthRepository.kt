package com.example.myapplication.data.repository

import android.util.Log
import com.example.myapplication.auth.PasswordPolicy
import com.example.myapplication.auth.SessionManager
import com.example.myapplication.data.database.HafziDatabase
import com.example.myapplication.data.model.StudentProfile
import com.example.myapplication.data.model.User
import com.example.myapplication.data.model.UserRole
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GetTokenResult
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.coroutines.resume

class FirebaseAuthRepository(
    private val database: HafziDatabase? = null,
    private val sessionManager: SessionManager? = null,
    private val firebaseAuthOverride: FirebaseAuth? = null,
    private val firestoreOverride: FirebaseFirestore? = null,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : AuthRepository {

    private val firebaseAuth: FirebaseAuth? by lazy {
        firebaseAuthOverride ?: try {
            FirebaseAuth.getInstance()
        } catch (_: Throwable) {
            null
        }
    }

    private val firestore: FirebaseFirestore? by lazy {
        firestoreOverride ?: try {
            FirebaseFirestore.getInstance()
        } catch (_: Throwable) {
            null
        }
    }

    private val _currentAuthenticatedUser = MutableStateFlow<User?>(null)
    override val currentAuthenticatedUser: StateFlow<User?> = _currentAuthenticatedUser.asStateFlow()

    private val _sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Unauthenticated)
    override val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    init {
        scope.launch {
            restoreSession()
        }
    }

    override suspend fun restoreSession(): Result<User?> = withContext(Dispatchers.IO) {
        val fa = firebaseAuth ?: return@withContext Result.success(null)
        val fbUser = fa.currentUser

        if (fbUser == null) {
            _currentAuthenticatedUser.value = null
            _sessionState.value = AuthSessionState.Unauthenticated
            return@withContext Result.success(null)
        }

        try {
            val tokenResult = getFirebaseTokenResultSuspend(fbUser, forceRefresh = false)
            val idToken = tokenResult?.token ?: ""

            val fs = firestore
            val user = if (fs != null) {
                val profileDoc = fs.collection("profiles").document(fbUser.uid).get().await()
                if (profileDoc.exists()) {
                    val roleStr = profileDoc.getString("role") ?: "STUDENT"
                    val role = try { UserRole.valueOf(roleStr) } catch (_: Exception) { UserRole.STUDENT }
                    val studentDoc = if (role == UserRole.STUDENT) {
                        fs.collection("student_profiles").document(fbUser.uid).get().await()
                    } else null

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
                    } else null

                    User(
                        id = fbUser.uid,
                        name = profileDoc.getString("name") ?: fbUser.displayName ?: "User",
                        email = profileDoc.getString("email") ?: fbUser.email ?: "",
                        role = role,
                        firebaseUid = fbUser.uid,
                        phoneNumber = profileDoc.getString("phone_number") ?: "",
                        avatarUrl = profileDoc.getString("avatar_url") ?: "",
                        assignedTeacherId = profileDoc.getString("assigned_teacher_id"),
                        studentProfile = studentProfile,
                        requiresPasswordChange = profileDoc.getBoolean("requires_password_change") ?: false,
                        status = profileDoc.getString("status") ?: "ACTIVE"
                    )
                } else null
            } else null

            _currentAuthenticatedUser.value = user
            _sessionState.value = if (user != null) {
                AuthSessionState.CloudAuthenticated(fbUser, idToken)
            } else {
                AuthSessionState.Unauthenticated
            }
            if (user != null) {
                sessionManager?.saveSession(user.id, idToken)
            }

            Result.success(user)
        } catch (e: Exception) {
            _currentAuthenticatedUser.value = null
            _sessionState.value = AuthSessionState.Unauthenticated
            Result.failure(e)
        }
    }

    override suspend fun login(email: String, password: String?): Result<User> = withContext(Dispatchers.IO) {
        try {
            val trimmedEmail = email.trim()
            if (trimmedEmail.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Email cannot be empty"))
            }
            if (password.isNullOrBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Password cannot be empty"))
            }

            val fa = firebaseAuth ?: return@withContext Result.failure(IllegalStateException("Firebase Auth service unavailable"))

            val authResult = signInWithFirebase(fa, trimmedEmail, password)
            if (authResult.isFailure) {
                _currentAuthenticatedUser.value = null
                _sessionState.value = AuthSessionState.Unauthenticated
                return@withContext Result.failure(
                    authResult.exceptionOrNull() ?: Exception("Invalid login credentials")
                )
            }

            val fbUser = authResult.getOrNull()!!
            val tokenResult = getFirebaseTokenResultSuspend(fbUser, forceRefresh = true)
            val idToken = tokenResult?.token ?: ""

            val fs = firestore
            val user: User
            if (fs != null) {
                val profileDoc = fs.collection("profiles").document(fbUser.uid).get().await()
                if (profileDoc.exists()) {
                    val roleStr = profileDoc.getString("role") ?: "STUDENT"
                    val role = try { UserRole.valueOf(roleStr) } catch (_: Exception) { UserRole.STUDENT }
                    val studentDoc = if (role == UserRole.STUDENT) {
                        fs.collection("student_profiles").document(fbUser.uid).get().await()
                    } else null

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
                    } else null

                    user = User(
                        id = fbUser.uid,
                        name = profileDoc.getString("name") ?: fbUser.displayName ?: trimmedEmail.substringBefore("@"),
                        email = profileDoc.getString("email") ?: trimmedEmail,
                        role = role,
                        firebaseUid = fbUser.uid,
                        phoneNumber = profileDoc.getString("phone_number") ?: "",
                        avatarUrl = profileDoc.getString("avatar_url") ?: "",
                        assignedTeacherId = profileDoc.getString("assigned_teacher_id"),
                        studentProfile = studentProfile,
                        requiresPasswordChange = profileDoc.getBoolean("requires_password_change") ?: false,
                        status = profileDoc.getString("status") ?: "ACTIVE"
                    )
                } else {
                    val profileData = hashMapOf(
                        "id" to fbUser.uid,
                        "name" to (fbUser.displayName ?: trimmedEmail.substringBefore("@")),
                        "email" to trimmedEmail,
                        "role" to UserRole.STUDENT.name,
                        "status" to "PENDING",
                        "assigned_teacher_id" to null,
                        "requires_password_change" to false,
                        "created_at" to FieldValue.serverTimestamp(),
                        "updated_at" to FieldValue.serverTimestamp()
                    )
                    fs.collection("profiles").document(fbUser.uid).set(profileData).await()

                    val studentData = hashMapOf(
                        "user_id" to fbUser.uid,
                        "target_sabaq" to "1 Page",
                        "target_sabqi" to "0.5 Juz",
                        "target_manzil" to "1 Juz",
                        "current_juz" to 1,
                        "current_surah_number" to 1,
                        "current_ayah_number" to 1,
                        "assigned_group" to "Group A",
                        "total_ayahs_memorized" to 0,
                        "total_surahs_completed" to 0,
                        "created_at" to FieldValue.serverTimestamp(),
                        "updated_at" to FieldValue.serverTimestamp()
                    )
                    fs.collection("student_profiles").document(fbUser.uid).set(studentData).await()

                    user = User(
                        id = fbUser.uid,
                        name = fbUser.displayName ?: trimmedEmail.substringBefore("@"),
                        email = trimmedEmail,
                        role = UserRole.STUDENT,
                        firebaseUid = fbUser.uid,
                        studentProfile = StudentProfile()
                    )
                }
            } else {
                user = User(
                    id = fbUser.uid,
                    name = fbUser.displayName ?: trimmedEmail.substringBefore("@"),
                    email = trimmedEmail,
                    role = UserRole.STUDENT,
                    firebaseUid = fbUser.uid,
                    studentProfile = StudentProfile()
                )
            }

            _currentAuthenticatedUser.value = user
            _sessionState.value = AuthSessionState.CloudAuthenticated(fbUser, idToken)
            sessionManager?.saveSession(user.id, idToken)

            Result.success(user)
        } catch (t: Throwable) {
            Log.e("FirebaseAuthRepo", "Login error: ${t.message}", t)
            Result.failure(t)
        }
    }

    override suspend fun registerUser(user: User, password: String): Result<User> = withContext(Dispatchers.IO) {
        try {
            // Enforce strict security rule: Public self-registration ONLY creates STUDENT accounts
            if (user.role != UserRole.STUDENT) {
                return@withContext Result.failure(
                    SecurityException("Security violation: Public registration is exclusively permitted for Student accounts.")
                )
            }

            val fa = firebaseAuth ?: return@withContext Result.failure(IllegalStateException("Firebase Auth service unavailable"))

            val pwdValidation = PasswordPolicy.validate(password)
            if (!pwdValidation.isAccepted) {
                return@withContext Result.failure(IllegalArgumentException(pwdValidation.failureSummary))
            }

            val regResult = createUserWithFirebase(fa, user.email.trim(), password)
            if (regResult.isFailure) {
                return@withContext Result.failure(
                    regResult.exceptionOrNull() ?: Exception("Registration failed in Firebase Auth")
                )
            }

            val fbUser = regResult.getOrNull()!!
            val tokenResult = getFirebaseTokenResultSuspend(fbUser, forceRefresh = true)
            val idToken = tokenResult?.token ?: ""

            val fs = firestore
            var autoAssignedTeacherId: String? = null
            if (fs != null) {
                // 3. Automatic student assignment: Load balance across active teachers
                try {
                    val teachersSnapshot = fs.collection("profiles")
                        .whereEqualTo("role", UserRole.TEACHER.name)
                        .whereEqualTo("status", "ACTIVE")
                        .get()
                        .await()

                    if (!teachersSnapshot.isEmpty) {
                        // Pick the active teacher with the fewest assigned students
                        val chosenTeacherDoc = teachersSnapshot.documents.minByOrNull { doc ->
                            doc.getLong("assigned_student_count")
                                ?: (doc.get("student_ids") as? List<*>)?.size?.toLong()
                                ?: 0L
                        }
                        autoAssignedTeacherId = chosenTeacherDoc?.id
                    }
                } catch (ex: Exception) {
                    Log.w("FirebaseAuthRepo", "Auto-assignment query fallback: ${ex.message}")
                }

                val profileData = hashMapOf(
                    "id" to fbUser.uid,
                    "name" to user.name.trim(),
                    "email" to user.email.trim(),
                    "role" to UserRole.STUDENT.name,
                    "phone_number" to user.phoneNumber,
                    "avatar_url" to user.avatarUrl,
                    "status" to "PENDING",
                    "assigned_teacher_id" to autoAssignedTeacherId,
                    "requires_password_change" to false,
                    "created_at" to FieldValue.serverTimestamp(),
                    "updated_at" to FieldValue.serverTimestamp()
                )
                fs.collection("profiles").document(fbUser.uid).set(profileData).await()

                val studentData = hashMapOf(
                    "user_id" to fbUser.uid,
                    "assigned_teacher_id" to autoAssignedTeacherId,
                    "target_sabaq" to "1 Page",
                    "target_sabqi" to "0.5 Juz",
                    "target_manzil" to "1 Juz",
                    "current_juz" to 1,
                    "current_surah_number" to 1,
                    "current_ayah_number" to 1,
                    "assigned_group" to "Group A",
                    "total_ayahs_memorized" to 0,
                    "total_surahs_completed" to 0,
                    "created_at" to FieldValue.serverTimestamp(),
                    "updated_at" to FieldValue.serverTimestamp()
                )
                fs.collection("student_profiles").document(fbUser.uid).set(studentData).await()

                if (autoAssignedTeacherId != null) {
                    try {
                        fs.collection("profiles").document(autoAssignedTeacherId).update(
                            "assigned_student_count", FieldValue.increment(1)
                        ).await()
                    } catch (ex: Exception) {
                        Log.w("FirebaseAuthRepo", "Could not increment teacher student count: ${ex.message}")
                    }
                }
            }

            val registeredUser = user.copy(
                id = fbUser.uid,
                firebaseUid = fbUser.uid,
                status = "PENDING",
                assignedTeacherId = autoAssignedTeacherId,
                studentProfile = StudentProfile()
            )
            _currentAuthenticatedUser.value = registeredUser
            _sessionState.value = AuthSessionState.CloudAuthenticated(fbUser, idToken)
            sessionManager?.saveSession(registeredUser.id, idToken)

            Result.success(registeredUser)
        } catch (t: Throwable) {
            Log.e("FirebaseAuthRepo", "Student registration error: ${t.message}", t)
            Result.failure(t)
        }
    }

    override suspend fun signInWithGoogleIdToken(idToken: String): Result<User> = withContext(Dispatchers.IO) {
        try {
            if (idToken.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Missing Google ID token."))
            }
            val fa = firebaseAuth
                ?: return@withContext Result.failure(IllegalStateException("Firebase Auth service unavailable"))

            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = fa.signInWithCredential(credential).await()
            val fbUser = authResult.user
                ?: return@withContext Result.failure(IllegalStateException("Google authentication succeeded but Firebase user was null."))

            val tokenResult = getFirebaseTokenResultSuspend(fbUser, forceRefresh = true)
            val firebaseToken = tokenResult?.token ?: ""
            val email = fbUser.email?.trim().orEmpty()
            val displayName = fbUser.displayName?.trim().takeUnless { it.isNullOrBlank() }
                ?: email.substringBefore("@").ifBlank { "Hifzi User" }

            val fs = firestore
            val user: User
            if (fs != null) {
                val profileDoc = fs.collection("profiles").document(fbUser.uid).get().await()
                if (profileDoc.exists()) {
                    val roleStr = profileDoc.getString("role") ?: "STUDENT"
                    val role = try { UserRole.valueOf(roleStr) } catch (_: Exception) { UserRole.STUDENT }
                    val studentDoc = if (role == UserRole.STUDENT) {
                        fs.collection("student_profiles").document(fbUser.uid).get().await()
                    } else null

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
                    } else null

                    user = User(
                        id = fbUser.uid,
                        name = profileDoc.getString("name") ?: displayName,
                        email = profileDoc.getString("email") ?: email,
                        role = role,
                        firebaseUid = fbUser.uid,
                        phoneNumber = profileDoc.getString("phone_number") ?: "",
                        avatarUrl = profileDoc.getString("avatar_url") ?: "",
                        assignedTeacherId = profileDoc.getString("assigned_teacher_id"),
                        studentProfile = studentProfile,
                        requiresPasswordChange = profileDoc.getBoolean("requires_password_change") ?: false,
                        status = profileDoc.getString("status") ?: "ACTIVE"
                    )
                } else {
                    // First-time Google sign-in follows the exact student registration & manager approval workflow
                    var autoAssignedTeacherId: String? = null
                    try {
                        val teachersSnapshot = fs.collection("profiles")
                            .whereEqualTo("role", UserRole.TEACHER.name)
                            .whereEqualTo("status", "ACTIVE")
                            .get()
                            .await()
                        if (!teachersSnapshot.isEmpty) {
                            autoAssignedTeacherId = teachersSnapshot.documents.minByOrNull { doc ->
                                doc.getLong("assigned_student_count")
                                    ?: (doc.get("student_ids") as? List<*>)?.size?.toLong()
                                    ?: 0L
                            }?.id
                        }
                    } catch (ex: Exception) {
                        Log.w("FirebaseAuthRepo", "Google onboarding auto-assignment fallback: ${ex.message}")
                    }

                    val profileData = hashMapOf(
                        "id" to fbUser.uid,
                        "name" to displayName,
                        "email" to email,
                        "role" to UserRole.STUDENT.name,
                        "phone_number" to (fbUser.phoneNumber ?: ""),
                        "avatar_url" to (fbUser.photoUrl?.toString() ?: ""),
                        "status" to "PENDING",
                        "assigned_teacher_id" to autoAssignedTeacherId,
                        "requires_password_change" to false,
                        "created_at" to FieldValue.serverTimestamp(),
                        "updated_at" to FieldValue.serverTimestamp()
                    )
                    fs.collection("profiles").document(fbUser.uid).set(profileData).await()

                    val studentData = hashMapOf(
                        "user_id" to fbUser.uid,
                        "assigned_teacher_id" to autoAssignedTeacherId,
                        "target_sabaq" to "1 Page",
                        "target_sabqi" to "0.5 Juz",
                        "target_manzil" to "1 Juz",
                        "current_juz" to 1,
                        "current_surah_number" to 1,
                        "current_ayah_number" to 1,
                        "assigned_group" to "Group A",
                        "total_ayahs_memorized" to 0,
                        "total_surahs_completed" to 0,
                        "created_at" to FieldValue.serverTimestamp(),
                        "updated_at" to FieldValue.serverTimestamp()
                    )
                    fs.collection("student_profiles").document(fbUser.uid).set(studentData).await()

                    if (autoAssignedTeacherId != null) {
                        try {
                            fs.collection("profiles").document(autoAssignedTeacherId)
                                .update("assigned_student_count", FieldValue.increment(1))
                                .await()
                        } catch (_: Exception) { }
                    }

                    user = User(
                        id = fbUser.uid,
                        name = displayName,
                        email = email,
                        role = UserRole.STUDENT,
                        firebaseUid = fbUser.uid,
                        avatarUrl = fbUser.photoUrl?.toString() ?: "",
                        assignedTeacherId = autoAssignedTeacherId,
                        studentProfile = StudentProfile(),
                        status = "PENDING"
                    )
                }
            } else {
                user = User(
                    id = fbUser.uid,
                    name = displayName,
                    email = email,
                    role = UserRole.STUDENT,
                    firebaseUid = fbUser.uid,
                    studentProfile = StudentProfile(),
                    status = "PENDING"
                )
            }

            _currentAuthenticatedUser.value = user
            _sessionState.value = AuthSessionState.CloudAuthenticated(fbUser, firebaseToken)
            sessionManager?.saveSession(user.id, firebaseToken)

            Result.success(user)
        } catch (t: Throwable) {
            Log.e("FirebaseAuthRepo", "Google sign-in error: ${t.message}", t)
            Result.failure(t)
        }
    }

    override fun hasPasswordProvider(): Boolean {
        val fbUser = firebaseAuth?.currentUser ?: return false
        return fbUser.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID }
    }

    override suspend fun logout(): Unit = withContext(Dispatchers.IO) {
        try {
            firebaseAuth?.signOut()
            _currentAuthenticatedUser.value = null
            _sessionState.value = AuthSessionState.Unauthenticated
            sessionManager?.clearSession()
        } catch (t: Throwable) {
            Log.e("FirebaseAuthRepo", "Logout error: ${t.message}", t)
        }
    }

    override fun getCurrentUser(): User? {
        return _currentAuthenticatedUser.value
    }

    override suspend fun changePassword(userId: String, newPassword: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val user = firebaseAuth?.currentUser
            ?: return@withContext Result.failure(IllegalStateException("No active Firebase session"))

        val pwdValidation = PasswordPolicy.validate(newPassword)
        if (!pwdValidation.isAccepted) {
            return@withContext Result.failure(IllegalArgumentException(pwdValidation.failureSummary))
        }

        try {
            user.updatePassword(newPassword).await()
            val fs = firestore
            if (fs != null) {
                runCatching {
                    fs.collection("profiles").document(user.uid)
                        .update("requires_password_change", false)
                        .await()
                }
            }
            _currentAuthenticatedUser.value = _currentAuthenticatedUser.value?.copy(requiresPasswordChange = false)
            Result.success(true)
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            Result.failure(IllegalStateException("For security, please enter your current password to confirm this change.", e))
        } catch (e: FirebaseAuthWeakPasswordException) {
            Result.failure(IllegalArgumentException("New password is too weak. Use at least 6 characters with letters and numbers.", e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun reauthenticateAndChangePassword(
        currentPassword: String,
        newPassword: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val user = firebaseAuth?.currentUser
            ?: return@withContext Result.failure(IllegalStateException("No active Firebase session"))
        val email = user.email
            ?: return@withContext Result.failure(IllegalStateException("Account has no email address associated with it"))

        if (currentPassword.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter your current password"))
        }
        val pwdValidation = PasswordPolicy.validate(newPassword)
        if (!pwdValidation.isAccepted) {
            return@withContext Result.failure(IllegalArgumentException(pwdValidation.failureSummary))
        }
        if (currentPassword == newPassword) {
            return@withContext Result.failure(IllegalArgumentException("New password must be different from your current password"))
        }

        try {
            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()
            user.updatePassword(newPassword).await()

            val fs = firestore
            if (fs != null) {
                runCatching {
                    fs.collection("profiles").document(user.uid)
                        .update(
                            mapOf(
                                "requires_password_change" to false,
                                "updated_at" to FieldValue.serverTimestamp()
                            )
                        ).await()
                }
            }
            _currentAuthenticatedUser.value = _currentAuthenticatedUser.value?.copy(requiresPasswordChange = false)
            Result.success(true)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(IllegalArgumentException("Current password is incorrect.", e))
        } catch (e: FirebaseAuthWeakPasswordException) {
            Result.failure(IllegalArgumentException("New password is too weak. Choose at least 6 characters.", e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateCurrentUserProfile(name: String, phoneNumber: String): Result<User> = withContext(Dispatchers.IO) {
        val fbUser = firebaseAuth?.currentUser
            ?: return@withContext Result.failure(IllegalStateException("No active Firebase session"))
        val trimmedName = name.trim()
        val trimmedPhone = phoneNumber.trim()
        if (trimmedName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Full name cannot be empty"))
        }

        try {
            val fs = firestore ?: return@withContext Result.failure(IllegalStateException("Firestore unavailable"))
            fs.collection("profiles").document(fbUser.uid).update(
                mapOf(
                    "name" to trimmedName,
                    "phone_number" to trimmedPhone,
                    "updated_at" to FieldValue.serverTimestamp()
                )
            ).await()

            runCatching {
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(trimmedName)
                    .build()
                fbUser.updateProfile(profileUpdates).await()
            }

            val updated = (_currentAuthenticatedUser.value ?: restoreSession().getOrNull())?.copy(
                name = trimmedName,
                phoneNumber = trimmedPhone
            ) ?: User(
                id = fbUser.uid,
                name = trimmedName,
                email = fbUser.email ?: "",
                role = UserRole.STUDENT,
                firebaseUid = fbUser.uid,
                phoneNumber = trimmedPhone
            )
            _currentAuthenticatedUser.value = updated
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val fa = firebaseAuth ?: return@withContext Result.failure(IllegalStateException("Firebase Auth service unavailable"))
        suspendCancellableCoroutine<Result<Boolean>> { cont ->
            fa.sendPasswordResetEmail(email.trim())
                .addOnSuccessListener { cont.resume(Result.success(true)) }
                .addOnFailureListener { e -> cont.resume(Result.failure(e)) }
        }
    }

    override suspend fun getFirebaseIdToken(forceRefresh: Boolean): String? {
        val fa = firebaseAuth ?: return null
        val user = fa.currentUser ?: return null
        val tokenResult = getFirebaseTokenResultSuspend(user, forceRefresh)
        return tokenResult?.token
    }

    override suspend fun seedDefaultDataIfEmpty() {
        // Cloud Firestore is authoritative backend
    }

    private suspend fun signInWithFirebase(
        fa: FirebaseAuth,
        email: String,
        pass: String
    ): Result<FirebaseUser> = suspendCancellableCoroutine { continuation ->
        fa.signInWithEmailAndPassword(email, pass)
            .addOnSuccessListener { authResult: AuthResult ->
                val fbUser = authResult.user
                if (fbUser != null) {
                    continuation.resume(Result.success(fbUser))
                } else {
                    continuation.resume(Result.failure(Exception("Firebase user is null after sign in")))
                }
            }
            .addOnFailureListener { ex ->
                continuation.resume(Result.failure(ex))
            }
    }

    private suspend fun createUserWithFirebase(
        fa: FirebaseAuth,
        email: String,
        pass: String
    ): Result<FirebaseUser> = suspendCancellableCoroutine { continuation ->
        fa.createUserWithEmailAndPassword(email, pass)
            .addOnSuccessListener { authResult: AuthResult ->
                val fbUser = authResult.user
                if (fbUser != null) {
                    continuation.resume(Result.success(fbUser))
                } else {
                    continuation.resume(Result.failure(Exception("Firebase user is null after creation")))
                }
            }
            .addOnFailureListener { ex ->
                continuation.resume(Result.failure(ex))
            }
    }

    private suspend fun getFirebaseTokenResultSuspend(
        fbUser: FirebaseUser,
        forceRefresh: Boolean
    ): GetTokenResult? = suspendCancellableCoroutine { continuation ->
        fbUser.getIdToken(forceRefresh)
            .addOnSuccessListener { tokenResult ->
                continuation.resume(tokenResult)
            }
            .addOnFailureListener {
                continuation.resume(null)
            }
    }
}
