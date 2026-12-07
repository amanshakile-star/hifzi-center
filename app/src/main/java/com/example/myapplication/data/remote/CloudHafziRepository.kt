package com.example.myapplication.data.remote

import com.example.myapplication.data.database.HafziDatabase
import com.example.myapplication.data.database.entity.SyncQueueEntity
import com.example.myapplication.data.remote.dto.AssignmentDto
import com.example.myapplication.data.remote.dto.AuditLogDto
import com.example.myapplication.data.remote.dto.MistakeRecordDto
import com.example.myapplication.data.remote.dto.ProfileDto
import com.example.myapplication.data.remote.dto.StudentProfileDto
import com.example.myapplication.data.remote.dto.SubmissionDto
import com.example.myapplication.data.remote.dto.TeacherReviewDto
import com.example.myapplication.data.remote.dto.VerifiedProgressDto
import com.example.myapplication.data.remote.dto.toAssignmentEntity
import com.example.myapplication.data.remote.dto.toAuditLogEntity
import com.example.myapplication.data.remote.dto.toMistakeRecordEntity
import com.example.myapplication.data.remote.dto.toStudentProfileEntity
import com.example.myapplication.data.remote.dto.toSubmissionEntity
import com.example.myapplication.data.remote.dto.toTeacherReviewEntity
import com.example.myapplication.data.remote.dto.toUserEntity
import com.example.myapplication.data.remote.dto.toVerifiedProgressEntity
import com.example.myapplication.data.remote.dto.toDeterministicUuid
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class ApproveSubmissionParams(
    @SerialName("p_submission_id") val submissionId: String,
    @SerialName("p_rating") val rating: Int = 5,
    @SerialName("p_grade") val grade: String = "GOOD",
    @SerialName("p_comments") val comments: String? = null,
    @SerialName("p_mistakes_json") val mistakesJson: String? = "[]",
    @SerialName("p_assignment_id") val assignmentId: String? = null,
    @SerialName("p_teacher_id") val teacherId: String? = null,
    @SerialName("p_feedback") val feedback: String? = null
)

open class CloudHafziRepository(
    private val firestoreOverride: FirebaseFirestore? = null
) {
    private val firestore: FirebaseFirestore? by lazy {
        firestoreOverride ?: try {
            FirebaseFirestore.getInstance()
        } catch (_: Throwable) {
            null
        }
    }

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun logError(message: String, tr: Throwable? = null) {
        runCatching {
            android.util.Log.e("CloudHafziRepository", message, tr)
        }.onFailure {
            println("CloudHafziRepository ERROR: $message ${tr?.message ?: ""}")
        }
    }

    open suspend fun fetchProfileByFirebaseUid(firebaseUid: String): ProfileDto? {
        val fs = firestore ?: return null
        return runCatching {
            val doc = fs.collection("profiles").document(firebaseUid).get().await()
            if (doc.exists()) {
                ProfileDto(
                    id = doc.id,
                    firebaseUid = doc.id,
                    email = doc.getString("email") ?: "",
                    name = doc.getString("name") ?: "",
                    role = doc.getString("role") ?: "STUDENT",
                    phoneNumber = doc.getString("phone_number"),
                    avatarUrl = doc.getString("avatar_url"),
                    assignedTeacherId = doc.getString("assigned_teacher_id"),
                    requiresPasswordChange = doc.getBoolean("requires_password_change") ?: false,
                    status = doc.getString("status") ?: "ACTIVE"
                )
            } else null
        }.onFailure { ex ->
            logError("Error fetching profile by firebase_uid $firebaseUid: ${ex.message}", ex)
        }.getOrNull()
    }

    open suspend fun fetchProfile(userId: String, database: HafziDatabase? = null): ProfileDto? {
        val fs = firestore ?: return null
        return runCatching {
            val doc = fs.collection("profiles").document(userId).get().await()
            if (doc.exists()) {
                val dto = ProfileDto(
                    id = doc.id,
                    firebaseUid = doc.id,
                    email = doc.getString("email") ?: "",
                    name = doc.getString("name") ?: "",
                    role = doc.getString("role") ?: "STUDENT",
                    phoneNumber = doc.getString("phone_number"),
                    avatarUrl = doc.getString("avatar_url"),
                    assignedTeacherId = doc.getString("assigned_teacher_id"),
                    requiresPasswordChange = doc.getBoolean("requires_password_change") ?: false,
                    status = doc.getString("status") ?: "ACTIVE"
                )
                if (database != null) {
                    database.userDao().insertUser(dto.toUserEntity())
                }
                dto
            } else null
        }.onFailure { ex ->
            logError("Error fetching profile for $userId: ${ex.message}", ex)
        }.getOrNull()
    }

    open suspend fun fetchAllStudents(teacherId: String? = null): List<ProfileDto> {
        val fs = firestore ?: return emptyList()
        return runCatching {
            var query = fs.collection("profiles").whereEqualTo("role", "STUDENT")
            if (!teacherId.isNullOrBlank()) {
                query = query.whereEqualTo("assigned_teacher_id", teacherId)
            }
            val snapshot = query.get().await()
            snapshot.documents.map { doc ->
                ProfileDto(
                    id = doc.id,
                    firebaseUid = doc.id,
                    email = doc.getString("email") ?: "",
                    name = doc.getString("name") ?: "",
                    role = "STUDENT",
                    phoneNumber = doc.getString("phone_number"),
                    avatarUrl = doc.getString("avatar_url"),
                    assignedTeacherId = doc.getString("assigned_teacher_id"),
                    requiresPasswordChange = doc.getBoolean("requires_password_change") ?: false,
                    status = doc.getString("status") ?: "ACTIVE"
                )
            }
        }.onFailure { ex ->
            logError("Error fetching students: ${ex.message}", ex)
        }.getOrDefault(emptyList())
    }

    open suspend fun fetchAllTeachers(): List<ProfileDto> {
        val fs = firestore ?: return emptyList()
        return runCatching {
            val snapshot = fs.collection("profiles").whereIn("role", listOf("TEACHER", "TEACHER_MANAGER")).get().await()
            snapshot.documents.map { doc ->
                ProfileDto(
                    id = doc.id,
                    firebaseUid = doc.id,
                    email = doc.getString("email") ?: "",
                    name = doc.getString("name") ?: "",
                    role = doc.getString("role") ?: "TEACHER",
                    phoneNumber = doc.getString("phone_number"),
                    avatarUrl = doc.getString("avatar_url"),
                    assignedTeacherId = doc.getString("assigned_teacher_id"),
                    requiresPasswordChange = doc.getBoolean("requires_password_change") ?: false,
                    status = doc.getString("status") ?: "ACTIVE"
                )
            }
        }.onFailure { ex ->
            logError("Error fetching teachers: ${ex.message}", ex)
        }.getOrDefault(emptyList())
    }

    open suspend fun assignTeacherToStudent(studentId: String, teacherId: String): Boolean {
        val fs = firestore ?: return false
        return runCatching {
            fs.collection("profiles").document(studentId).update(mapOf("assigned_teacher_id" to teacherId)).await()
            fs.collection("student_profiles").document(studentId).update(mapOf("assigned_teacher_id" to teacherId)).await()
            true
        }.onFailure { ex ->
            logError("Error assigning teacher $teacherId to student $studentId: ${ex.message}", ex)
        }.getOrDefault(false)
    }

    open suspend fun fetchSubmissionsForStudent(studentId: String): List<SubmissionDto> {
        val fs = firestore ?: return emptyList()
        return runCatching {
            val snapshot = fs.collection("submissions").whereEqualTo("student_id", studentId).get().await()
            snapshot.documents.map { doc ->
                SubmissionDto(
                    id = doc.id,
                    assignmentId = doc.getString("assignment_id") ?: "",
                    studentId = doc.getString("student_id") ?: "",
                    teacherId = doc.getString("teacher_id") ?: "",
                    surahNumber = doc.getLong("surah_number")?.toInt(),
                    startAyah = doc.getLong("start_ayah")?.toInt(),
                    endAyah = doc.getLong("end_ayah")?.toInt(),
                    logType = doc.getString("log_type"),
                    audioRecordingUrl = doc.getString("audio_recording_url"),
                    studentNotes = doc.getString("student_notes"),
                    status = doc.getString("status") ?: "SUBMITTED",
                    attemptNumber = doc.getLong("attempt_number")?.toInt() ?: 1
                )
            }
        }.onFailure { ex ->
            logError("Error fetching submissions for student $studentId: ${ex.message}", ex)
        }.getOrDefault(emptyList())
    }

    open suspend fun fetchStudentProfile(userId: String, database: HafziDatabase? = null): StudentProfileDto? {
        val fs = firestore ?: return null
        return runCatching {
            val doc = fs.collection("student_profiles").document(userId).get().await()
            if (doc.exists()) {
                val dto = StudentProfileDto(
                    userId = doc.id,
                    assignedTeacherId = doc.getString("assigned_teacher_id"),
                    targetSabaq = doc.getString("target_sabaq") ?: "1 Page",
                    targetSabqi = doc.getString("target_sabqi") ?: "0.5 Juz",
                    targetManzil = doc.getString("target_manzil") ?: "1 Juz",
                    currentJuz = doc.getLong("current_juz")?.toInt() ?: 1,
                    currentSurahNumber = doc.getLong("current_surah_number")?.toInt() ?: 1,
                    currentAyahNumber = doc.getLong("current_ayah_number")?.toInt() ?: 1,
                    assignedGroup = doc.getString("assigned_group") ?: "Group A",
                    totalAyahsMemorized = doc.getLong("total_ayahs_memorized")?.toInt() ?: 0,
                    totalSurahsCompleted = doc.getLong("total_surahs_completed")?.toInt() ?: 0
                )
                if (database != null) {
                    database.studentProfileDao().insertProfile(dto.toStudentProfileEntity())
                }
                dto
            } else null
        }.onFailure { ex ->
            logError("Error fetching student profile for $userId: ${ex.message}", ex)
        }.getOrNull()
    }

    open suspend fun fetchAssignmentsForStudent(studentId: String, database: HafziDatabase? = null): List<AssignmentDto> {
        val fs = firestore ?: return emptyList()
        return runCatching {
            val snapshot = fs.collection("assignments").whereEqualTo("student_id", studentId).get().await()
            val list = snapshot.documents.map { doc ->
                AssignmentDto(
                    id = doc.id,
                    studentId = doc.getString("student_id") ?: "",
                    teacherId = doc.getString("teacher_id") ?: "",
                    surahNumber = doc.getLong("surah_number")?.toInt() ?: 1,
                    surahName = doc.getString("surah_name") ?: "",
                    startAyah = doc.getLong("start_ayah")?.toInt() ?: 1,
                    endAyah = doc.getLong("end_ayah")?.toInt() ?: 1,
                    logType = doc.getString("log_type") ?: "SABAQ",
                    status = doc.getString("status") ?: "ASSIGNED",
                    notes = doc.getString("notes")
                )
            }
            if (list.isNotEmpty() && database != null) {
                database.assignmentDao().insertAssignments(list.map { it.toAssignmentEntity() })
            }
            list
        }.onFailure { ex ->
            logError("Error fetching assignments for student $studentId: ${ex.message}", ex)
        }.getOrDefault(emptyList())
    }

    open suspend fun fetchAssignmentsForTeacher(teacherId: String, database: HafziDatabase? = null): List<AssignmentDto> {
        val fs = firestore ?: return emptyList()
        return runCatching {
            val snapshot = fs.collection("assignments").whereEqualTo("teacher_id", teacherId).get().await()
            val list = snapshot.documents.map { doc ->
                AssignmentDto(
                    id = doc.id,
                    studentId = doc.getString("student_id") ?: "",
                    teacherId = doc.getString("teacher_id") ?: "",
                    surahNumber = doc.getLong("surah_number")?.toInt() ?: 1,
                    surahName = doc.getString("surah_name") ?: "",
                    startAyah = doc.getLong("start_ayah")?.toInt() ?: 1,
                    endAyah = doc.getLong("end_ayah")?.toInt() ?: 1,
                    logType = doc.getString("log_type") ?: "SABAQ",
                    status = doc.getString("status") ?: "ASSIGNED",
                    notes = doc.getString("notes")
                )
            }
            if (list.isNotEmpty() && database != null) {
                database.assignmentDao().insertAssignments(list.map { it.toAssignmentEntity() })
            }
            list
        }.onFailure { ex ->
            logError("Error fetching assignments for teacher $teacherId: ${ex.message}", ex)
        }.getOrDefault(emptyList())
    }

    open suspend fun fetchSubmissionsForTeacher(teacherId: String, database: HafziDatabase? = null): List<SubmissionDto> {
        val fs = firestore ?: return emptyList()
        return runCatching {
            val snapshot = fs.collection("submissions").whereEqualTo("teacher_id", teacherId).get().await()
            val list = snapshot.documents.map { doc ->
                SubmissionDto(
                    id = doc.id,
                    assignmentId = doc.getString("assignment_id") ?: "",
                    studentId = doc.getString("student_id") ?: "",
                    teacherId = doc.getString("teacher_id") ?: "",
                    surahNumber = doc.getLong("surah_number")?.toInt(),
                    startAyah = doc.getLong("start_ayah")?.toInt(),
                    endAyah = doc.getLong("end_ayah")?.toInt(),
                    logType = doc.getString("log_type"),
                    audioRecordingUrl = doc.getString("audio_recording_url"),
                    studentNotes = doc.getString("student_notes"),
                    status = doc.getString("status") ?: "SUBMITTED",
                    attemptNumber = doc.getLong("attempt_number")?.toInt() ?: 1
                )
            }
            if (list.isNotEmpty() && database != null) {
                list.map { it.toSubmissionEntity() }.forEach { database.submissionDao().insertSubmission(it) }
            }
            list
        }.onFailure { ex ->
            logError("Error fetching submissions for teacher $teacherId: ${ex.message}", ex)
        }.getOrDefault(emptyList())
    }

    open suspend fun fetchVerifiedProgressForStudent(studentId: String, database: HafziDatabase? = null): List<VerifiedProgressDto> {
        val fs = firestore ?: return emptyList()
        return runCatching {
            val snapshot = fs.collection("verified_progress").whereEqualTo("student_id", studentId).get().await()
            val list = snapshot.documents.map { doc ->
                VerifiedProgressDto(
                    id = doc.id,
                    studentId = doc.getString("student_id") ?: "",
                    verifiedByTeacherId = doc.getString("verified_by_teacher_id") ?: "",
                    surahNumber = doc.getLong("surah_number")?.toInt() ?: 1,
                    startAyah = doc.getLong("start_ayah")?.toInt() ?: 1,
                    endAyah = doc.getLong("end_ayah")?.toInt() ?: 1,
                    status = doc.getString("status") ?: "VERIFIED",
                    notes = doc.getString("notes")
                )
            }
            if (list.isNotEmpty() && database != null) {
                database.verifiedProgressDao().insertVerifiedProgressList(list.map { it.toVerifiedProgressEntity() })
            }
            list
        }.onFailure { ex ->
            logError("Error fetching verified progress for student $studentId: ${ex.message}", ex)
        }.getOrDefault(emptyList())
    }

    open suspend fun pushAssignment(dto: AssignmentDto) {
        val fs = firestore ?: return
        fs.collection("assignments").document(dto.id).set(dto).await()
    }

    open suspend fun pushSubmission(dto: SubmissionDto) {
        val fs = firestore ?: return
        fs.collection("submissions").document(dto.id).set(dto).await()
    }

    open suspend fun pushProfile(dto: ProfileDto) {
        val fs = firestore ?: return
        runCatching {
            fs.collection("profiles").document(dto.id).set(dto).await()
        }.onFailure {
            logError("pushProfile error for ${dto.id}: ${it.message}", it)
        }
    }

    open suspend fun pushStudentProfile(dto: StudentProfileDto) {
        val fs = firestore ?: return
        runCatching {
            fs.collection("student_profiles").document(dto.userId).set(dto).await()
        }.onFailure {
            logError("pushStudentProfile error for ${dto.userId}: ${it.message}", it)
        }
    }

    open suspend fun pushTeacherReview(dto: TeacherReviewDto) {
        val fs = firestore ?: return
        fs.collection("teacher_reviews").document(dto.id).set(dto).await()
    }

    open suspend fun pushMistakeRecord(dto: MistakeRecordDto) {
        val fs = firestore ?: return
        fs.collection("mistake_records").document(dto.id).set(dto).await()
    }

    open suspend fun pushVerifiedProgress(dto: VerifiedProgressDto) {
        val fs = firestore ?: return
        fs.collection("verified_progress").document(dto.id).set(dto).await()
    }

    open suspend fun pushAuditLog(dto: AuditLogDto) {
        val fs = firestore ?: return
        fs.collection("audit_logs").document(dto.id).set(dto).await()
    }

    open suspend fun approveSubmissionAndVerify(
        submissionId: String,
        rating: Int = 5,
        grade: String = "GOOD",
        comments: String? = null,
        mistakesJson: String? = "[]",
        assignmentId: String? = null,
        teacherId: String? = null,
        feedback: String? = null
    ) {
        val fs = firestore ?: return
        runCatching {
            val batch = fs.batch()
            if (!assignmentId.isNullOrBlank()) {
                val assignRef = fs.collection("assignments").document(assignmentId)
                batch.update(assignRef, mapOf(
                    "status" to "APPROVED",
                    "teacher_review_notes" to (comments ?: feedback)
                ))
            }
            val subRef = fs.collection("submissions").document(submissionId)
            batch.update(subRef, mapOf(
                "status" to "APPROVED",
                "feedback" to (comments ?: feedback)
            ))
            batch.commit().await()
        }
    }

    open suspend fun pushSyncItem(item: SyncQueueEntity) {
        when (item.operation) {
            "APPROVE_RPC" -> {
                val params = json.decodeFromString<ApproveSubmissionParams>(item.payloadJson)
                approveSubmissionAndVerify(
                    submissionId = params.submissionId,
                    rating = params.rating,
                    grade = params.grade,
                    comments = params.comments,
                    mistakesJson = params.mistakesJson,
                    assignmentId = params.assignmentId,
                    teacherId = params.teacherId,
                    feedback = params.feedback
                )
            }
            else -> {
                when (item.entityType.trim().lowercase()) {
                    "assignment", "assignments" -> {
                        val dto = json.decodeFromString<AssignmentDto>(item.payloadJson)
                        pushAssignment(dto)
                    }
                    "submission", "submissions" -> {
                        val dto = json.decodeFromString<SubmissionDto>(item.payloadJson)
                        pushSubmission(dto)
                    }
                    "teacher_review", "teacher_reviews" -> {
                        val dto = json.decodeFromString<TeacherReviewDto>(item.payloadJson)
                        pushTeacherReview(dto)
                    }
                    "mistake_record", "mistake_records" -> {
                        val dto = json.decodeFromString<MistakeRecordDto>(item.payloadJson)
                        pushMistakeRecord(dto)
                    }
                    "verified_progress" -> {
                        val dto = json.decodeFromString<VerifiedProgressDto>(item.payloadJson)
                        pushVerifiedProgress(dto)
                    }
                    "audit_log", "audit_logs" -> {
                        val dto = json.decodeFromString<AuditLogDto>(item.payloadJson)
                        pushAuditLog(dto)
                    }
                    else -> {
                        throw IllegalArgumentException("Unsupported entity type: ${item.entityType}")
                    }
                }
            }
        }
    }

    open suspend fun pullRemoteUpdates(database: HafziDatabase) {
        // Direct Firebase architecture uses real-time snapshot listeners
    }
}
