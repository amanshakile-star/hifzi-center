package com.example.myapplication.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.myapplication.data.database.HafziDatabase
import com.example.myapplication.data.database.entity.SyncQueueEntity
import com.example.myapplication.data.remote.CloudHafziRepository
import com.example.myapplication.data.remote.FirebaseStorageManager
import com.example.myapplication.data.remote.dto.AssignmentDto
import com.example.myapplication.data.remote.dto.SubmissionDto
import com.example.myapplication.data.remote.dto.TeacherReviewDto
import com.example.myapplication.data.remote.dto.isRemoteUrl
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit

object HafziSyncEngine {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    const val MAX_RETRIES = 5

    suspend fun performSync(
        db: HafziDatabase,
        storage: FirebaseStorageManager,
        cloudRepo: CloudHafziRepository
    ): androidx.work.ListenableWorker.Result {
        val syncQueueDao = db.syncQueueDao()
        val pendingItems = syncQueueDao.getPendingSyncItems()
        var hasFailures = false

        for (item in pendingItems) {
            syncQueueDao.updateSyncItemStatus(item.id, "SYNCING", item.retryCount)

            try {
                val updatedItem = processAudioUploads(item, storage)
                cloudRepo.pushSyncItem(updatedItem)
                syncQueueDao.updateSyncItemStatus(updatedItem.id, "SYNCED", updatedItem.retryCount)
                syncQueueDao.deleteSyncItem(updatedItem.id)
            } catch (_: Exception) {
                hasFailures = true
                val newRetryCount = item.retryCount + 1
                val newStatus = if (newRetryCount >= MAX_RETRIES) "FAILED" else "PENDING"
                syncQueueDao.updateSyncItemStatus(item.id, newStatus, newRetryCount)
            }
        }

        runCatching {
            cloudRepo.pullRemoteUpdates(db)
        }

        return if (hasFailures) androidx.work.ListenableWorker.Result.retry() else androidx.work.ListenableWorker.Result.success()
    }

    suspend fun processAudioUploads(
        item: SyncQueueEntity,
        storage: FirebaseStorageManager
    ): SyncQueueEntity {
        val type = item.entityType.trim().lowercase()

        return when (type) {
            "assignment", "assignments" -> {
                try {
                    val dto = json.decodeFromString<AssignmentDto>(item.payloadJson)
                    val localPath = dto.audioRecordingPath ?: dto.audioRecordingUrl
                    if (!localPath.isNullOrBlank() && !isRemoteUrl(localPath)) {
                        val remoteUrl = storage.uploadStudentRecitationAudio(dto.studentId.ifBlank { "student_default" }, localPath)
                        val updatedDto = dto.copy(
                            audioRecordingUrl = remoteUrl,
                            audioRecordingPath = remoteUrl
                        )
                        item.copy(payloadJson = json.encodeToString(updatedDto))
                    } else item
                } catch (_: Exception) {
                    item
                }
            }
            "submission", "submissions" -> {
                try {
                    val dto = json.decodeFromString<SubmissionDto>(item.payloadJson)
                    val localPath = dto.audioPath ?: dto.audioRecordingUrl
                    if (!localPath.isNullOrBlank() && !isRemoteUrl(localPath)) {
                        val remoteUrl = storage.uploadStudentRecitationAudio(dto.studentId.ifBlank { "student_default" }, localPath)
                        val updatedDto = dto.copy(
                            audioRecordingUrl = remoteUrl,
                            audioPath = remoteUrl
                        )
                        item.copy(payloadJson = json.encodeToString(updatedDto))
                    } else item
                } catch (_: Exception) {
                    item
                }
            }
            "teacher_review", "teacher_reviews", "review", "reviews" -> {
                try {
                    val dto = json.decodeFromString<TeacherReviewDto>(item.payloadJson)
                    val localPath = dto.audioFeedbackPath ?: dto.voiceFeedbackUrl
                    if (!localPath.isNullOrBlank() && !isRemoteUrl(localPath)) {
                        val remoteUrl = storage.uploadTeacherFeedbackAudio(dto.teacherId.ifBlank { "teacher_default" }, localPath)
                        val updatedDto = dto.copy(
                            voiceFeedbackUrl = remoteUrl,
                            audioFeedbackPath = remoteUrl
                        )
                        item.copy(payloadJson = json.encodeToString(updatedDto))
                    } else item
                } catch (_: Exception) {
                    item
                }
            }
            else -> item
        }
    }
}

class HafziSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val database = HafziDatabase.getInstance(applicationContext)
    private val storageManager = FirebaseStorageManager()
    private val cloudRepository = CloudHafziRepository()

    override suspend fun doWork(): Result {
        return HafziSyncEngine.performSync(database, storageManager, cloudRepository)
    }

    companion object {
        const val WORK_NAME_PERIODIC = "hafzi_periodic_sync"
        const val WORK_NAME_ONE_TIME = "hafzi_one_time_sync"

        fun schedulePeriodicSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val periodicWorkRequest = PeriodicWorkRequestBuilder<HafziSyncWorker>(
                15, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    10, TimeUnit.SECONDS
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME_PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                periodicWorkRequest
            )
        }

        fun syncNow(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val syncWorkRequest = OneTimeWorkRequestBuilder<HafziSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    10, TimeUnit.SECONDS
                )
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME_ONE_TIME,
                ExistingWorkPolicy.REPLACE,
                syncWorkRequest
            )
        }
    }
}
