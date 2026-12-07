package com.example.myapplication.data.repository

import android.util.Log
import com.example.myapplication.data.model.PrivateGoalType
import com.example.myapplication.data.model.PrivateStudentTask
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

interface PrivateTaskRepository {
    fun observeTasks(studentId: String): Flow<List<PrivateStudentTask>>
    suspend fun createTask(task: PrivateStudentTask): Result<PrivateStudentTask>
    suspend fun incrementSession(studentId: String, task: PrivateStudentTask): Result<Unit>
    suspend fun toggleCompleted(studentId: String, taskId: String, completed: Boolean): Result<Unit>
    suspend fun deleteTask(studentId: String, taskId: String): Result<Unit>
}

/**
 * Private student goals & self-study repository strictly isolated at:
 * /student_private_tasks/{studentId}/tasks/{taskId}
 * Firestore rules permit ONLY the owning active student to read/write these documents.
 */
class FirestorePrivateTaskRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : PrivateTaskRepository {

    private fun tasksCollection(studentId: String) =
        firestore.collection("student_private_tasks")
            .document(studentId)
            .collection("tasks")

    override fun observeTasks(studentId: String): Flow<List<PrivateStudentTask>> = callbackFlow {
        if (studentId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }

        val listener = tasksCollection(studentId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("PrivateTaskRepo", "Private tasks listener error: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents.map { doc ->
                        val typeStr = doc.getString("goal_type") ?: PrivateGoalType.MEMORIZATION.name
                        val type = try {
                            PrivateGoalType.valueOf(typeStr)
                        } catch (_: Exception) {
                            PrivateGoalType.MEMORIZATION
                        }
                        PrivateStudentTask(
                            id = doc.id,
                            studentId = doc.getString("student_id") ?: studentId,
                            title = doc.getString("title") ?: "",
                            goalType = type,
                            surahNumber = doc.getLong("surah_number")?.toInt() ?: 1,
                            surahName = doc.getString("surah_name") ?: "",
                            startAyah = doc.getLong("start_ayah")?.toInt() ?: 1,
                            endAyah = doc.getLong("end_ayah")?.toInt() ?: 1,
                            targetSessions = doc.getLong("target_sessions")?.toInt() ?: 1,
                            completedSessions = doc.getLong("completed_sessions")?.toInt() ?: 0,
                            isCompleted = doc.getBoolean("is_completed") ?: false,
                            personalNotes = doc.getString("personal_notes") ?: "",
                            createdAt = doc.getTimestamp("created_at")?.toDate()?.time
                                ?: doc.getLong("created_at_ms")
                                ?: System.currentTimeMillis(),
                            updatedAt = doc.getTimestamp("updated_at")?.toDate()?.time
                                ?: doc.getLong("updated_at_ms")
                                ?: System.currentTimeMillis()
                        )
                    }.sortedByDescending { it.updatedAt }
                    trySend(list)
                }
            }
        awaitClose { listener.remove() }
    }.flowOn(Dispatchers.IO)

    override suspend fun createTask(task: PrivateStudentTask): Result<PrivateStudentTask> = withContext(Dispatchers.IO) {
        try {
            val id = task.id.ifBlank { "ptask_${UUID.randomUUID().toString().take(8)}" }
            val now = System.currentTimeMillis()
            val data = hashMapOf(
                "id" to id,
                "student_id" to task.studentId,
                "title" to task.title.trim(),
                "goal_type" to task.goalType.name,
                "surah_number" to task.surahNumber,
                "surah_name" to task.surahName,
                "start_ayah" to task.startAyah,
                "end_ayah" to task.endAyah,
                "target_sessions" to task.targetSessions.coerceAtLeast(1),
                "completed_sessions" to task.completedSessions.coerceAtLeast(0),
                "is_completed" to task.isCompleted,
                "personal_notes" to task.personalNotes.trim(),
                "created_at" to FieldValue.serverTimestamp(),
                "updated_at" to FieldValue.serverTimestamp(),
                "created_at_ms" to now,
                "updated_at_ms" to now
            )
            tasksCollection(task.studentId).document(id).set(data).await()
            Result.success(task.copy(id = id, createdAt = now, updatedAt = now))
        } catch (ex: Exception) {
            Log.e("PrivateTaskRepo", "Failed creating private task: ${ex.message}", ex)
            Result.failure(ex)
        }
    }

    override suspend fun incrementSession(studentId: String, task: PrivateStudentTask): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val nextCount = task.completedSessions + 1
            val reachedTarget = nextCount >= task.targetSessions
            val now = System.currentTimeMillis()
            tasksCollection(studentId).document(task.id).update(
                mapOf(
                    "completed_sessions" to nextCount,
                    "is_completed" to (task.isCompleted || reachedTarget),
                    "updated_at" to FieldValue.serverTimestamp(),
                    "updated_at_ms" to now
                )
            ).await()
            Result.success(Unit)
        } catch (ex: Exception) {
            Result.failure(ex)
        }
    }

    override suspend fun toggleCompleted(studentId: String, taskId: String, completed: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            tasksCollection(studentId).document(taskId).update(
                mapOf(
                    "is_completed" to completed,
                    "updated_at" to FieldValue.serverTimestamp(),
                    "updated_at_ms" to now
                )
            ).await()
            Result.success(Unit)
        } catch (ex: Exception) {
            Result.failure(ex)
        }
    }

    override suspend fun deleteTask(studentId: String, taskId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            tasksCollection(studentId).document(taskId).delete().await()
            Result.success(Unit)
        } catch (ex: Exception) {
            Result.failure(ex)
        }
    }
}

class LocalPrivateTaskRepository : PrivateTaskRepository {
    private val _tasks = MutableStateFlow<List<PrivateStudentTask>>(emptyList())

    override fun observeTasks(studentId: String): Flow<List<PrivateStudentTask>> =
        _tasks.map { list -> list.filter { it.studentId == studentId }.sortedByDescending { it.updatedAt } }

    override suspend fun createTask(task: PrivateStudentTask): Result<PrivateStudentTask> {
        _tasks.value = _tasks.value + task
        return Result.success(task)
    }

    override suspend fun incrementSession(studentId: String, task: PrivateStudentTask): Result<Unit> {
        _tasks.value = _tasks.value.map {
            if (it.id == task.id && it.studentId == studentId) {
                val next = it.completedSessions + 1
                it.copy(
                    completedSessions = next,
                    isCompleted = it.isCompleted || next >= it.targetSessions,
                    updatedAt = System.currentTimeMillis()
                )
            } else it
        }
        return Result.success(Unit)
    }

    override suspend fun toggleCompleted(studentId: String, taskId: String, completed: Boolean): Result<Unit> {
        _tasks.value = _tasks.value.map {
            if (it.id == taskId && it.studentId == studentId) {
                it.copy(isCompleted = completed, updatedAt = System.currentTimeMillis())
            } else it
        }
        return Result.success(Unit)
    }

    override suspend fun deleteTask(studentId: String, taskId: String): Result<Unit> {
        _tasks.value = _tasks.value.filterNot { it.id == taskId && it.studentId == studentId }
        return Result.success(Unit)
    }
}

