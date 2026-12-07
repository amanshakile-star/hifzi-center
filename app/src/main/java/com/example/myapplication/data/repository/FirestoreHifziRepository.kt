package com.example.myapplication.data.repository

import android.util.Log
import com.example.myapplication.data.model.AssignmentAttempt
import com.example.myapplication.data.model.AssignmentStatus
import com.example.myapplication.data.model.HifzGrade
import com.example.myapplication.data.model.HifzLog
import com.example.myapplication.data.model.LogStatus
import com.example.myapplication.data.model.LogType
import com.example.myapplication.data.model.MistakeCategory
import com.example.myapplication.data.model.MistakeRecord
import com.example.myapplication.data.model.MistakeSeverity
import com.example.myapplication.data.model.Portion
import com.example.myapplication.data.model.RevisionSchedule
import com.example.myapplication.data.model.TeacherAssignment
import com.example.myapplication.data.model.TeacherReview
import com.example.myapplication.data.model.User
import com.example.myapplication.data.remote.FirebaseStorageManager
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreHifziRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val userRepository: UserRepository? = null,
    private val authRepository: AuthRepository? = null,
    private val storageManager: FirebaseStorageManager = FirebaseStorageManager()
) : HifzRepository {

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("FirestoreHifziRepository", "Unhandled coroutine exception in scope", throwable)
    }
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    private val assignmentsCollection = firestore.collection("assignments")
    private val submissionsCollection = firestore.collection("submissions")
    private val teacherReviewsCollection = firestore.collection("teacher_reviews")
    private val mistakeRecordsCollection = firestore.collection("mistake_records")
    private val verifiedProgressCollection = firestore.collection("verified_progress")
    private val hifzLogsCollection = firestore.collection("hifz_logs")
    private val revisionSchedulesCollection = firestore.collection("revision_schedules")
    private val auditLogsCollection = firestore.collection("audit_logs")

    override val logs: StateFlow<List<HifzLog>> = getAllLogs()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    override val schedules: StateFlow<List<RevisionSchedule>> = getAllRevisionSchedules()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    override val assignments: StateFlow<List<TeacherAssignment>> = getAllAssignments()
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    // --- ASSIGNMENTS ---

    override fun getAllAssignments(): Flow<List<TeacherAssignment>> = callbackFlow {
        val listener = assignmentsCollection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.map { mapDocToAssignment(it) }
                trySend(list)
            }
        }
        awaitClose { listener.remove() }
    }.flowOn(Dispatchers.IO)

    override fun getAssignmentsForStudent(studentId: String): Flow<List<TeacherAssignment>> = callbackFlow {
        val query = assignmentsCollection.whereEqualTo("student_id", studentId)
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.map { mapDocToAssignment(it) }
                trySend(list)
            }
        }
        awaitClose { listener.remove() }
    }.flowOn(Dispatchers.IO)

    override fun getAssignmentsForTeacher(teacherId: String): Flow<List<TeacherAssignment>> = callbackFlow {
        val query = assignmentsCollection.whereEqualTo("teacher_id", teacherId)
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.map { mapDocToAssignment(it) }
                trySend(list)
            }
        }
        awaitClose { listener.remove() }
    }.flowOn(Dispatchers.IO)

    override fun getAssignmentById(id: String): TeacherAssignment? = runBlocking(Dispatchers.IO) {
        try {
            val doc = assignmentsCollection.document(id).get().await()
            if (doc.exists()) mapDocToAssignment(doc) else null
        } catch (ex: Exception) {
            null
        }
    }

    override fun createAssignments(
        teacherId: String,
        studentIds: List<String>,
        surahNumber: Int,
        surahName: String,
        startAyah: Int,
        endAyah: Int,
        logType: LogType,
        dueDateTimestamp: Long?,
        notes: String,
        performingUser: User?
    ): List<TeacherAssignment> = runBlocking(Dispatchers.IO) {
        val actor = performingUser ?: authRepository?.currentUser
            ?: throw SecurityException("Authentication required")

        val createdList = mutableListOf<TeacherAssignment>()
        val batch = firestore.batch()

        for (studentId in studentIds) {
            val assignmentId = "assign_${UUID.randomUUID().toString().take(8)}"
            val docRef = assignmentsCollection.document(assignmentId)

            val assignmentData = hashMapOf(
                "id" to assignmentId,
                "student_id" to studentId,
                "teacher_id" to teacherId,
                "surah_number" to surahNumber,
                "surah_name" to surahName,
                "start_ayah" to startAyah,
                "end_ayah" to endAyah,
                "log_type" to logType.name,
                "created_timestamp" to FieldValue.serverTimestamp(),
                "due_date_timestamp" to dueDateTimestamp,
                "status" to AssignmentStatus.ASSIGNED.name,
                "notes" to notes
            )
            batch.set(docRef, assignmentData)

            val auditRef = auditLogsCollection.document()
            batch.set(auditRef, hashMapOf(
                "actor_user_id" to actor.id,
                "action" to "CREATE_ASSIGNMENT",
                "target_user_id" to studentId,
                "details" to "Created assignment $assignmentId for Surah $surahName ($startAyah-$endAyah)",
                "timestamp" to FieldValue.serverTimestamp()
            ))

            createdList.add(
                TeacherAssignment(
                    id = assignmentId,
                    studentId = studentId,
                    teacherId = teacherId,
                    surahNumber = surahNumber,
                    surahName = surahName,
                    startAyah = startAyah,
                    endAyah = endAyah,
                    logType = logType,
                    dueDateTimestamp = dueDateTimestamp,
                    status = AssignmentStatus.ASSIGNED,
                    notes = notes
                )
            )
        }

        batch.commit().await()
        createdList
    }

    override fun submitAssignment(
        assignmentId: String,
        studentId: String,
        audioRecordingPath: String?,
        notes: String,
        performingUser: User?
    ): Boolean = runBlocking(Dispatchers.IO) {
        try {
            val actor = performingUser ?: authRepository?.currentUser
            if (actor == null) {
                android.util.Log.e("FirestoreHifziRepo", "submitAssignment failed: Authentication required")
                return@runBlocking false
            }

            if (actor.isStudent && actor.id != studentId) {
                android.util.Log.e("FirestoreHifziRepo", "Unauthorized: Student ${actor.id} cannot submit for $studentId")
                return@runBlocking false
            }

            val assignmentDoc = assignmentsCollection.document(assignmentId).get().await()
            if (!assignmentDoc.exists()) return@runBlocking false
            val teacherId = assignmentDoc.getString("teacher_id") ?: ""

            // Upload audio to Firebase Storage if local file path, with safe fallback if storage is unprovisioned
            var remoteAudioUrl = audioRecordingPath
            if (!audioRecordingPath.isNullOrBlank() && !storageManager.isAudioRemote(audioRecordingPath)) {
                remoteAudioUrl = try {
                    storageManager.uploadStudentRecitationAudio(studentId, audioRecordingPath)
                } catch (stEx: Exception) {
                    android.util.Log.w("FirestoreHifziRepo", "Audio upload to Storage skipped/failed (free tier or unprovisioned): ${stEx.message}")
                    audioRecordingPath
                }
            }

            val batch = firestore.batch()
            val submissionId = "sub_${UUID.randomUUID().toString().take(8)}"
            val submissionRef = submissionsCollection.document(submissionId)

            val submissionData = hashMapOf(
                "id" to submissionId,
                "assignment_id" to assignmentId,
                "student_id" to studentId,
                "teacher_id" to teacherId,
                "surah_number" to assignmentDoc.getLong("surah_number")?.toInt(),
                "start_ayah" to assignmentDoc.getLong("start_ayah")?.toInt(),
                "end_ayah" to assignmentDoc.getLong("end_ayah")?.toInt(),
                "log_type" to assignmentDoc.getString("log_type"),
                "audio_recording_url" to (remoteAudioUrl ?: ""),
                "student_notes" to notes,
                "status" to AssignmentStatus.SUBMITTED.name,
                "attempt_number" to 1,
                "submitted_at" to FieldValue.serverTimestamp()
            )
            batch.set(submissionRef, submissionData)

            val assignmentRef = assignmentsCollection.document(assignmentId)
            batch.update(assignmentRef, mapOf(
                "status" to AssignmentStatus.SUBMITTED.name,
                "submission_timestamp" to FieldValue.serverTimestamp(),
                "audio_recording_path" to remoteAudioUrl,
                "student_notes" to notes
            ))

            val auditRef = auditLogsCollection.document()
            batch.set(auditRef, hashMapOf(
                "actor_user_id" to actor.id,
                "action" to "SUBMIT_ASSIGNMENT",
                "target_user_id" to studentId,
                "details" to "Submitted assignment $assignmentId",
                "timestamp" to FieldValue.serverTimestamp()
            ))

            batch.commit().await()
            true
        } catch (ex: Exception) {
            android.util.Log.e("FirestoreHifziRepo", "submitAssignment failed: ${ex.message}", ex)
            false
        }
    }

    override fun evaluateSubmission(
        assignmentId: String,
        teacherId: String,
        isApproved: Boolean,
        mistakes: List<MistakeRecord>,
        feedback: String,
        performingUser: User?
    ): Boolean = runBlocking(Dispatchers.IO) {
        val actor = performingUser ?: authRepository?.currentUser
            ?: throw SecurityException("Authentication required")

        try {
            val assignmentDoc = assignmentsCollection.document(assignmentId).get().await()
            if (!assignmentDoc.exists()) return@runBlocking false
            val studentId = assignmentDoc.getString("student_id") ?: ""
            val surahNumber = assignmentDoc.getLong("surah_number")?.toInt() ?: 1
            val startAyah = assignmentDoc.getLong("start_ayah")?.toInt() ?: 1
            val endAyah = assignmentDoc.getLong("end_ayah")?.toInt() ?: 1

            val newStatus = if (isApproved) AssignmentStatus.APPROVED else AssignmentStatus.REVISION_REQUESTED
            val batch = firestore.batch()

            // 1. Update Assignment
            val assignmentRef = assignmentsCollection.document(assignmentId)
            batch.update(assignmentRef, mapOf(
                "status" to newStatus.name,
                "reviewed_timestamp" to FieldValue.serverTimestamp(),
                "teacher_review_notes" to feedback
            ))

            // 2. Insert Teacher Review
            val reviewId = "rev_${UUID.randomUUID().toString().take(6)}"
            val reviewRef = teacherReviewsCollection.document(reviewId)
            batch.set(reviewRef, hashMapOf(
                "id" to reviewId,
                "assignment_id" to assignmentId,
                "student_id" to studentId,
                "teacher_id" to teacherId,
                "teacher_name" to actor.name,
                "rating" to if (isApproved) 5 else 3,
                "grade" to if (isApproved) HifzGrade.EXCELLENT.name else HifzGrade.NEEDS_WORK.name,
                "written_feedback" to feedback,
                "reviewed_at" to FieldValue.serverTimestamp()
            ))

            // 3. Insert Mistake Records
            for (mstk in mistakes) {
                val mistakeId = "mstk_${UUID.randomUUID().toString().take(6)}"
                val mistakeRef = mistakeRecordsCollection.document(mistakeId)
                batch.set(mistakeRef, hashMapOf(
                    "id" to mistakeId,
                    "review_id" to reviewId,
                    "assignment_id" to assignmentId,
                    "student_id" to studentId,
                    "teacher_id" to teacherId,
                    "surah_number" to surahNumber,
                    "ayah_number" to mstk.ayahNumber,
                    "category" to mstk.category.name,
                    "severity" to mstk.severity.name,
                    "note" to mstk.note,
                    "audio_timestamp_ms" to mstk.audioTimestampMs,
                    "timestamp" to FieldValue.serverTimestamp()
                ))
            }

            // 4. If approved, record authoritative Verified Progress
            if (isApproved) {
                val progressId = "ver_${studentId}_${surahNumber}_${startAyah}_${endAyah}"
                val progressRef = verifiedProgressCollection.document(progressId)
                batch.set(progressRef, hashMapOf(
                    "id" to progressId,
                    "student_id" to studentId,
                    "verified_by_teacher_id" to teacherId,
                    "surah_number" to surahNumber,
                    "start_ayah" to startAyah,
                    "end_ayah" to endAyah,
                    "status" to "VERIFIED",
                    "notes" to feedback,
                    "verified_timestamp" to FieldValue.serverTimestamp()
                ))
            }

            // 5. Append Audit Log
            val auditRef = auditLogsCollection.document()
            batch.set(auditRef, hashMapOf(
                "actor_user_id" to actor.id,
                "action" to "EVALUATE_SUBMISSION",
                "target_user_id" to studentId,
                "details" to "Evaluated assignment $assignmentId status: ${newStatus.name}",
                "timestamp" to FieldValue.serverTimestamp()
            ))

            batch.commit().await()
            true
        } catch (ex: Exception) {
            android.util.Log.e("FirestoreHifziRepo", "evaluateSubmission failed: ${ex.message}", ex)
            false
        }
    }

    // --- HIFZ LOGS ---

    override fun getAllLogs(): Flow<List<HifzLog>> = callbackFlow {
        val listener = hifzLogsCollection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.map { mapDocToLog(it) }
                trySend(list)
            }
        }
        awaitClose { listener.remove() }
    }.flowOn(Dispatchers.IO)

    override fun getLogsForStudent(studentId: String): Flow<List<HifzLog>> = callbackFlow {
        val query = hifzLogsCollection.whereEqualTo("student_id", studentId)
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.map { mapDocToLog(it) }
                trySend(list)
            }
        }
        awaitClose { listener.remove() }
    }.flowOn(Dispatchers.IO)

    override fun getLogsForTeacher(teacherId: String): Flow<List<HifzLog>> = callbackFlow {
        val query = hifzLogsCollection.whereEqualTo("teacher_id", teacherId)
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.map { mapDocToLog(it) }
                trySend(list)
            }
        }
        awaitClose { listener.remove() }
    }.flowOn(Dispatchers.IO)

    override fun getLogById(id: String): HifzLog? = runBlocking(Dispatchers.IO) {
        try {
            val doc = hifzLogsCollection.document(id).get().await()
            if (doc.exists()) mapDocToLog(doc) else null
        } catch (ex: Exception) {
            null
        }
    }

    override fun addLog(log: HifzLog): HifzLog = runBlocking(Dispatchers.IO) {
        val logId = if (log.id.isBlank()) "log_${UUID.randomUUID().toString().take(8)}" else log.id
        val logData = hashMapOf(
            "id" to logId,
            "student_id" to log.studentId,
            "student_name" to log.studentName,
            "teacher_id" to log.teacherId,
            "date" to FieldValue.serverTimestamp(),
            "log_type" to log.logType.name,
            "surah_number" to log.surahNumber,
            "surah_name" to log.surahName,
            "start_ayah" to log.startAyah,
            "end_ayah" to log.endAyah,
            "juz_number" to log.juzNumber,
            "page_number" to log.pageNumber,
            "status" to log.status.name,
            "grade" to log.grade.name,
            "audio_recording_path" to log.audioRecordingPath,
            "notes" to log.notes
        )
        try {
            hifzLogsCollection.document(logId).set(logData).await()
            log.copy(id = logId)
        } catch (ex: Exception) {
            android.util.Log.e("FirestoreHifziRepo", "addLog failed: ${ex.message}", ex)
            log.copy(id = "")
        }
    }

    override fun updateLog(log: HifzLog): Boolean = runBlocking(Dispatchers.IO) {
        try {
            hifzLogsCollection.document(log.id).update(
                mapOf(
                    "status" to log.status.name,
                    "grade" to log.grade.name,
                    "notes" to log.notes
                )
            ).await()
            true
        } catch (ex: Exception) {
            false
        }
    }

    override fun deleteLog(id: String): Boolean = false // Immutable log policy

    override fun addTeacherReview(logId: String, review: TeacherReview): Boolean = runBlocking(Dispatchers.IO) {
        try {
            val revId = if (review.id.isBlank()) "rev_${UUID.randomUUID().toString().take(6)}" else review.id
            teacherReviewsCollection.document(revId).set(
                hashMapOf(
                    "id" to revId,
                    "log_id" to logId,
                    "student_id" to "",
                    "teacher_id" to review.teacherId,
                    "teacher_name" to review.teacherName,
                    "rating" to review.rating,
                    "written_feedback" to review.feedback,
                    "reviewed_at" to FieldValue.serverTimestamp()
                )
            ).await()
            true
        } catch (ex: Exception) {
            false
        }
    }

    override fun updateLogWithReview(
        logId: String,
        status: LogStatus,
        grade: HifzGrade,
        mistakes: List<MistakeRecord>,
        review: TeacherReview
    ): Boolean = runBlocking(Dispatchers.IO) {
        try {
            val batch = firestore.batch()
            val logRef = hifzLogsCollection.document(logId)
            batch.update(logRef, mapOf(
                "status" to status.name,
                "grade" to grade.name
            ))

            val revId = if (review.id.isBlank()) "rev_${UUID.randomUUID().toString().take(6)}" else review.id
            val revRef = teacherReviewsCollection.document(revId)
            batch.set(revRef, hashMapOf(
                "id" to revId,
                "log_id" to logId,
                "teacher_id" to review.teacherId,
                "teacher_name" to review.teacherName,
                "rating" to review.rating,
                "grade" to grade.name,
                "written_feedback" to review.feedback,
                "reviewed_at" to FieldValue.serverTimestamp()
            ))

            for (mstk in mistakes) {
                val mstkId = "mstk_${UUID.randomUUID().toString().take(6)}"
                val mstkRef = mistakeRecordsCollection.document(mstkId)
                batch.set(mstkRef, hashMapOf(
                    "id" to mstkId,
                    "log_id" to logId,
                    "surah_number" to mstk.surahNumber,
                    "ayah_number" to mstk.ayahNumber,
                    "category" to mstk.category.name,
                    "severity" to mstk.severity.name,
                    "note" to mstk.note,
                    "timestamp" to FieldValue.serverTimestamp()
                ))
            }

            batch.commit().await()
            true
        } catch (ex: Exception) {
            false
        }
    }

    override fun getMistakeStatsForStudent(studentId: String): Map<MistakeCategory, Int> = runBlocking(Dispatchers.IO) {
        try {
            val snapshot = mistakeRecordsCollection.whereEqualTo("student_id", studentId).get().await()
            val counts = mutableMapOf<MistakeCategory, Int>()
            MistakeCategory.entries.forEach { counts[it] = 0 }

            for (doc in snapshot.documents) {
                val catStr = doc.getString("category")
                val cat = try { MistakeCategory.valueOf(catStr ?: "") } catch (_: Exception) { MistakeCategory.OMISSION }
                counts[cat] = (counts[cat] ?: 0) + 1
            }
            counts
        } catch (ex: Exception) {
            emptyMap()
        }
    }

    // --- REVISION SCHEDULES ---

    override fun getRevisionSchedule(studentId: String): Flow<RevisionSchedule?> = callbackFlow {
        val docRef = revisionSchedulesCollection.document(studentId)
        val listener = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(null)
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                trySend(mapDocToSchedule(snapshot))
            } else {
                trySend(null)
            }
        }
        awaitClose { listener.remove() }
    }.flowOn(Dispatchers.IO)

    override fun getAllRevisionSchedules(): Flow<List<RevisionSchedule>> = callbackFlow {
        val listener = revisionSchedulesCollection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.map { mapDocToSchedule(it) }
                trySend(list)
            }
        }
        awaitClose { listener.remove() }
    }.flowOn(Dispatchers.IO)

    override fun updateRevisionSchedule(schedule: RevisionSchedule): Boolean =
        updateRevisionScheduleResult(schedule).isSuccess

    override fun updateRevisionScheduleResult(schedule: RevisionSchedule, performingUser: User?): Result<Unit> = runBlocking(Dispatchers.IO) {
        try {
            val actor = performingUser ?: authRepository?.currentUser
            val resolvedTeacherId = schedule.teacherId.ifBlank { actor?.id ?: "" }
            val resolvedTeacherName = schedule.teacherName.ifBlank { actor?.name ?: "" }

            val data = hashMapOf(
                "student_id" to schedule.studentId,
                "student_name" to schedule.studentName,
                "teacher_id" to resolvedTeacherId,
                "teacher_name" to resolvedTeacherName,
                "assignment_status" to schedule.assignmentStatus,
                "sabaq_surah_number" to schedule.sabaqTarget.surahNumber,
                "sabaq_surah_name" to schedule.sabaqTarget.surahName,
                "sabaq_start_ayah" to schedule.sabaqTarget.startAyah,
                "sabaq_end_ayah" to schedule.sabaqTarget.endAyah,
                "sabaq_juz" to schedule.sabaqTarget.juzNumber,
                "sabqi_surah_number" to schedule.sabqiTarget.surahNumber,
                "sabqi_surah_name" to schedule.sabqiTarget.surahName,
                "sabqi_start_ayah" to schedule.sabqiTarget.startAyah,
                "sabqi_end_ayah" to schedule.sabqiTarget.endAyah,
                "sabqi_juz" to schedule.sabqiTarget.juzNumber,
                "manzil_surah_number" to schedule.manzilTarget.surahNumber,
                "manzil_surah_name" to schedule.manzilTarget.surahName,
                "manzil_start_ayah" to schedule.manzilTarget.startAyah,
                "manzil_end_ayah" to schedule.manzilTarget.endAyah,
                "manzil_juz" to schedule.manzilTarget.juzNumber,
                "is_completed" to schedule.isCompleted,
                "notes" to schedule.notes,
                "updated_at" to FieldValue.serverTimestamp()
            )
            revisionSchedulesCollection.document(schedule.studentId).set(data, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (ex: Exception) {
            Log.e("FirestoreHifziRepository", "updateRevisionScheduleResult failed: ${ex.message}", ex)
            Result.failure(ex)
        }
    }

    override fun getFilteredAssignmentsForTeacher(
        teacherId: String,
        filter: com.example.myapplication.data.model.TeacherAssignmentFilter
    ): Flow<List<TeacherAssignment>> {
        return getAssignmentsForTeacher(teacherId).map { list ->
            when (filter) {
                com.example.myapplication.data.model.TeacherAssignmentFilter.PENDING_SUBMISSIONS -> list.filter {
                    it.status == AssignmentStatus.SUBMITTED || it.status == AssignmentStatus.UNDER_REVIEW
                }
                com.example.myapplication.data.model.TeacherAssignmentFilter.OVERDUE -> list.filter {
                    it.isOverdue
                }
                com.example.myapplication.data.model.TeacherAssignmentFilter.REVISION_REQUIRED -> list.filter {
                    it.status == AssignmentStatus.REVISION_REQUESTED
                }
                com.example.myapplication.data.model.TeacherAssignmentFilter.RECENTLY_COMPLETED -> list.filter {
                    it.status == AssignmentStatus.APPROVED || it.status == AssignmentStatus.TEACHER_VERIFIED
                }
                com.example.myapplication.data.model.TeacherAssignmentFilter.ALL -> list
            }
        }
    }

    override fun getVerifiedMemorizationAyahsCount(studentId: String): Int = runBlocking(Dispatchers.IO) {
        try {
            val progressSnapshot = verifiedProgressCollection.whereEqualTo("student_id", studentId).get().await()
            val countFromProgress = progressSnapshot.documents.sumOf { doc ->
                val start = doc.getLong("start_ayah")?.toInt() ?: 1
                val end = doc.getLong("end_ayah")?.toInt() ?: 1
                (end - start + 1).coerceAtLeast(1)
            }

            val assignmentsSnapshot = assignmentsCollection
                .whereEqualTo("student_id", studentId)
                .whereEqualTo("status", AssignmentStatus.APPROVED.name)
                .get().await()
            val assignAyahs = assignmentsSnapshot.documents.sumOf { doc ->
                val start = doc.getLong("start_ayah")?.toInt() ?: 1
                val end = doc.getLong("end_ayah")?.toInt() ?: 1
                (end - start + 1).coerceAtLeast(1)
            }

            maxOf(countFromProgress, assignAyahs)
        } catch (ex: Exception) {
            0
        }
    }

    override fun getReportedCompletionAyahsCount(studentId: String): Int = runBlocking(Dispatchers.IO) {
        try {
            val snapshot = submissionsCollection.whereEqualTo("student_id", studentId).get().await()
            snapshot.documents.sumOf { doc ->
                val start = doc.getLong("start_ayah")?.toInt() ?: 1
                val end = doc.getLong("end_ayah")?.toInt() ?: 1
                (end - start + 1).coerceAtLeast(1)
            }
        } catch (ex: Exception) {
            0
        }
    }

    override fun getPracticeReadingAyahsCount(studentId: String): Int = runBlocking(Dispatchers.IO) {
        try {
            val logsSnapshot = hifzLogsCollection.whereEqualTo("student_id", studentId).get().await()
            logsSnapshot.documents.sumOf { doc ->
                val start = doc.getLong("start_ayah")?.toInt() ?: 1
                val end = doc.getLong("end_ayah")?.toInt() ?: 1
                (end - start + 1).coerceAtLeast(1)
            }
        } catch (ex: Exception) {
            0
        }
    }

    override fun isLessonUnlocked(
        studentId: String,
        requiredSurah: Int,
        requiredStartAyah: Int,
        requiredEndAyah: Int
    ): Boolean = runBlocking(Dispatchers.IO) {
        try {
            val progressSnapshot = verifiedProgressCollection
                .whereEqualTo("student_id", studentId)
                .whereEqualTo("surah_number", requiredSurah)
                .get().await()

            val isVerified = progressSnapshot.documents.any { doc ->
                val start = doc.getLong("start_ayah")?.toInt() ?: 1
                val end = doc.getLong("end_ayah")?.toInt() ?: 1
                start <= requiredStartAyah && end >= requiredEndAyah
            }
            if (isVerified) return@runBlocking true

            val assignSnapshot = assignmentsCollection
                .whereEqualTo("student_id", studentId)
                .whereEqualTo("surah_number", requiredSurah)
                .whereEqualTo("status", AssignmentStatus.APPROVED.name)
                .get().await()

            assignSnapshot.documents.any { doc ->
                val start = doc.getLong("start_ayah")?.toInt() ?: 1
                val end = doc.getLong("end_ayah")?.toInt() ?: 1
                start <= requiredStartAyah && end >= requiredEndAyah
            }
        } catch (ex: Exception) {
            false
        }
    }

    // --- MAPPING HELPERS ---

    private fun mapDocToAssignment(doc: DocumentSnapshot): TeacherAssignment {
        val logTypeStr = doc.getString("log_type") ?: LogType.SABAQ.name
        val logType = try { LogType.valueOf(logTypeStr) } catch (_: Exception) { LogType.SABAQ }

        val statusStr = doc.getString("status") ?: AssignmentStatus.ASSIGNED.name
        val status = try { AssignmentStatus.valueOf(statusStr) } catch (_: Exception) { AssignmentStatus.ASSIGNED }

        return TeacherAssignment(
            id = doc.id,
            studentId = doc.getString("student_id") ?: "",
            teacherId = doc.getString("teacher_id") ?: "",
            surahNumber = doc.getLong("surah_number")?.toInt() ?: 1,
            surahName = doc.getString("surah_name") ?: "",
            startAyah = doc.getLong("start_ayah")?.toInt() ?: 1,
            endAyah = doc.getLong("end_ayah")?.toInt() ?: 1,
            logType = logType,
            createdTimestamp = doc.getTimestamp("created_timestamp")?.toDate()?.time ?: System.currentTimeMillis(),
            dueDateTimestamp = doc.getLong("due_date_timestamp"),
            status = status,
            notes = doc.getString("notes") ?: "",
            submissionTimestamp = doc.getTimestamp("submission_timestamp")?.toDate()?.time,
            audioRecordingPath = doc.getString("audio_recording_path"),
            studentNotes = doc.getString("student_notes") ?: "",
            reviewedTimestamp = doc.getTimestamp("reviewed_timestamp")?.toDate()?.time,
            teacherReviewNotes = doc.getString("teacher_review_notes") ?: ""
        )
    }

    private fun mapDocToLog(doc: DocumentSnapshot): HifzLog {
        val logType = try { LogType.valueOf(doc.getString("log_type") ?: "") } catch (_: Exception) { LogType.SABAQ }
        val status = try { LogStatus.valueOf(doc.getString("status") ?: "") } catch (_: Exception) { LogStatus.PENDING_REVIEW }
        val grade = try { HifzGrade.valueOf(doc.getString("grade") ?: "") } catch (_: Exception) { HifzGrade.GOOD }

        return HifzLog(
            id = doc.id,
            studentId = doc.getString("student_id") ?: "",
            studentName = doc.getString("student_name") ?: "",
            teacherId = doc.getString("teacher_id") ?: "",
            date = doc.getTimestamp("date")?.toDate()?.time ?: System.currentTimeMillis(),
            logType = logType,
            surahNumber = doc.getLong("surah_number")?.toInt() ?: 1,
            surahName = doc.getString("surah_name") ?: "",
            startAyah = doc.getLong("start_ayah")?.toInt() ?: 1,
            endAyah = doc.getLong("end_ayah")?.toInt() ?: 1,
            juzNumber = doc.getLong("juz_number")?.toInt() ?: 1,
            pageNumber = doc.getLong("page_number")?.toInt(),
            status = status,
            grade = grade,
            audioRecordingPath = doc.getString("audio_recording_path"),
            notes = doc.getString("notes") ?: ""
        )
    }

    private fun mapDocToSchedule(doc: DocumentSnapshot): RevisionSchedule {
        return RevisionSchedule(
            id = doc.id,
            studentId = doc.getString("student_id") ?: doc.id,
            studentName = doc.getString("student_name") ?: "",
            scheduleDate = doc.getTimestamp("updated_at")?.toDate()?.time ?: System.currentTimeMillis(),
            sabaqTarget = Portion(
                surahNumber = doc.getLong("sabaq_surah_number")?.toInt() ?: 1,
                surahName = doc.getString("sabaq_surah_name") ?: "",
                startAyah = doc.getLong("sabaq_start_ayah")?.toInt() ?: 1,
                endAyah = doc.getLong("sabaq_end_ayah")?.toInt() ?: 1,
                juzNumber = doc.getLong("sabaq_juz")?.toInt() ?: 1
            ),
            sabqiTarget = Portion(
                surahNumber = doc.getLong("sabqi_surah_number")?.toInt() ?: 1,
                surahName = doc.getString("sabqi_surah_name") ?: "",
                startAyah = doc.getLong("sabqi_start_ayah")?.toInt() ?: 1,
                endAyah = doc.getLong("sabqi_end_ayah")?.toInt() ?: 1,
                juzNumber = doc.getLong("sabqi_juz")?.toInt() ?: 1
            ),
            manzilTarget = Portion(
                surahNumber = doc.getLong("manzil_surah_number")?.toInt() ?: 1,
                surahName = doc.getString("manzil_surah_name") ?: "",
                startAyah = doc.getLong("manzil_start_ayah")?.toInt() ?: 1,
                endAyah = doc.getLong("manzil_end_ayah")?.toInt() ?: 1,
                juzNumber = doc.getLong("manzil_juz")?.toInt() ?: 1
            ),
            isCompleted = doc.getBoolean("is_completed") ?: false,
            notes = doc.getString("notes") ?: "",
            teacherId = doc.getString("teacher_id") ?: "",
            teacherName = doc.getString("teacher_name") ?: "",
            assignmentStatus = doc.getString("assignment_status") ?: "ASSIGNED"
        )
    }
}
