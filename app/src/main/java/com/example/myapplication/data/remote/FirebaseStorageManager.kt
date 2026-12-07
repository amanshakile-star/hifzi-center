package com.example.myapplication.data.remote

import android.net.Uri
import com.example.myapplication.data.remote.dto.isRemoteUrl
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

open class FirebaseStorageManager(
    storageProvider: (() -> FirebaseStorage)? = null
) {
    private val storage: FirebaseStorage by lazy {
        storageProvider?.invoke()
            ?: runCatching { FirebaseStorage.getInstance() }.getOrNull()
            ?: throw IllegalStateException("FirebaseStorage is not available (FirebaseApp is not initialized)")
    }
    companion object {
        const val FOLDER_RECITATIONS = "recitations"
        const val FOLDER_FEEDBACK = "feedback"
        const val MAX_RECITATION_SIZE_BYTES = 50L * 1024L * 1024L // 50MB
        const val MAX_FEEDBACK_SIZE_BYTES = 25L * 1024L * 1024L   // 25MB
    }

    open suspend fun uploadStudentRecitationAudio(localFilePath: String): String =
        uploadStudentRecitationAudio("student_default", localFilePath)

    open suspend fun uploadTeacherFeedbackAudio(localFilePath: String): String =
        uploadTeacherFeedbackAudio("teacher_default", localFilePath)

    open suspend fun uploadStudentRecitationAudio(studentId: String, localFilePath: String): String = withContext(Dispatchers.IO) {
        if (localFilePath.isBlank()) return@withContext ""
        if (isRemoteUrl(localFilePath)) return@withContext localFilePath

        val file = File(localFilePath)
        if (!file.exists() || !file.canRead()) {
            throw IllegalArgumentException("Audio file does not exist or cannot be read: $localFilePath")
        }
        if (file.length() > MAX_RECITATION_SIZE_BYTES) {
            throw IllegalArgumentException("Audio file exceeds maximum allowed size of 50MB (${file.length()} bytes)")
        }

        val extension = file.extension.ifBlank { "m4a" }
        val fileName = "recitation_${UUID.randomUUID()}.$extension"
        val storageRef = storage.reference.child("$FOLDER_RECITATIONS/$studentId/$fileName")

        val metadata = StorageMetadata.Builder()
            .setContentType(getAudioMimeType(extension))
            .setCustomMetadata("studentId", studentId)
            .build()

        uploadFileToStorage(storageRef, file, metadata)
    }

    open suspend fun uploadTeacherFeedbackAudio(teacherId: String, localFilePath: String): String = withContext(Dispatchers.IO) {
        if (localFilePath.isBlank()) return@withContext ""
        if (isRemoteUrl(localFilePath)) return@withContext localFilePath

        val file = File(localFilePath)
        if (!file.exists() || !file.canRead()) {
            throw IllegalArgumentException("Feedback audio file does not exist or cannot be read: $localFilePath")
        }
        if (file.length() > MAX_FEEDBACK_SIZE_BYTES) {
            throw IllegalArgumentException("Feedback audio file exceeds maximum allowed size of 25MB")
        }

        val extension = file.extension.ifBlank { "m4a" }
        val fileName = "feedback_${UUID.randomUUID()}.$extension"
        val storageRef = storage.reference.child("$FOLDER_FEEDBACK/$teacherId/$fileName")

        val metadata = StorageMetadata.Builder()
            .setContentType(getAudioMimeType(extension))
            .setCustomMetadata("teacherId", teacherId)
            .build()

        uploadFileToStorage(storageRef, file, metadata)
    }

    private suspend fun uploadFileToStorage(
        ref: com.google.firebase.storage.StorageReference,
        file: File,
        metadata: StorageMetadata
    ): String = suspendCancellableCoroutine { continuation ->
        val uri = Uri.fromFile(file)
        val uploadTask = ref.putFile(uri, metadata)

        uploadTask.addOnSuccessListener {
            ref.downloadUrl.addOnSuccessListener { downloadUri ->
                continuation.resume(downloadUri.toString())
            }.addOnFailureListener { ex ->
                continuation.resumeWithException(ex)
            }
        }.addOnFailureListener { ex ->
            continuation.resumeWithException(ex)
        }

        continuation.invokeOnCancellation {
            uploadTask.cancel()
        }
    }

    private fun getAudioMimeType(extension: String): String {
        return when (extension.lowercase()) {
            "m4a" -> "audio/mp4"
            "mp3" -> "audio/mpeg"
            "wav" -> "audio/wav"
            "aac" -> "audio/aac"
            "ogg" -> "audio/ogg"
            else -> "audio/mp4"
        }
    }

    fun isAudioRemote(path: String?): Boolean = isRemoteUrl(path)
}

