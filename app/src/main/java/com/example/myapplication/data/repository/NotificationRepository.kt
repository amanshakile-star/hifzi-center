package com.example.myapplication.data.repository

import android.util.Log
import com.example.myapplication.data.model.AppNotification
import com.example.myapplication.data.model.NotificationType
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

interface NotificationRepository {
    fun observeNotifications(userId: String): Flow<List<AppNotification>>
    suspend fun sendNotification(notification: AppNotification): Result<Unit>
    suspend fun markAsRead(notificationId: String): Result<Unit>
    suspend fun markAllAsRead(userId: String): Result<Unit>
}

class FirestoreNotificationRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : NotificationRepository {

    private val collection = firestore.collection("notifications")

    override fun observeNotifications(userId: String): Flow<List<AppNotification>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }

        val listener = collection
            .whereEqualTo("recipient_id", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("FirestoreNotifRepo", "Notifications listener error: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val items = snapshot.documents.map { doc ->
                        val typeStr = doc.getString("type") ?: NotificationType.ACCOUNT_UPDATE.name
                        val type = try {
                            NotificationType.valueOf(typeStr)
                        } catch (_: Exception) {
                            NotificationType.ACCOUNT_UPDATE
                        }
                        AppNotification(
                            id = doc.id,
                            recipientId = doc.getString("recipient_id") ?: "",
                            senderId = doc.getString("sender_id") ?: "",
                            senderName = doc.getString("sender_name") ?: "",
                            type = type,
                            title = doc.getString("title") ?: "",
                            message = doc.getString("message") ?: "",
                            targetRoute = doc.getString("target_route") ?: "assigned_lessons",
                            relatedId = doc.getString("related_id") ?: "",
                            isRead = doc.getBoolean("is_read") ?: false,
                            createdAt = doc.getTimestamp("created_at")?.toDate()?.time
                                ?: doc.getLong("created_at_ms")
                                ?: System.currentTimeMillis()
                        )
                    }.sortedByDescending { it.createdAt }
                    trySend(items)
                }
            }
        awaitClose { listener.remove() }
    }.flowOn(Dispatchers.IO)

    override suspend fun sendNotification(notification: AppNotification): Result<Unit> = withContext(Dispatchers.IO) {
        if (notification.recipientId.isBlank() || notification.senderId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Recipient and sender IDs are required"))
        }
        try {
            val id = notification.id.ifBlank { "notif_${UUID.randomUUID().toString().take(8)}" }
            val data = hashMapOf(
                "id" to id,
                "recipient_id" to notification.recipientId,
                "sender_id" to notification.senderId,
                "sender_name" to notification.senderName,
                "type" to notification.type.name,
                "title" to notification.title,
                "message" to notification.message,
                "target_route" to notification.targetRoute,
                "related_id" to notification.relatedId,
                "is_read" to false,
                "created_at" to FieldValue.serverTimestamp(),
                "created_at_ms" to notification.createdAt
            )
            collection.document(id).set(data).await()
            Result.success(Unit)
        } catch (ex: Exception) {
            Log.e("FirestoreNotifRepo", "Failed sending notification: ${ex.message}", ex)
            Result.failure(ex)
        }
    }

    override suspend fun markAsRead(notificationId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            collection.document(notificationId).update(
                mapOf(
                    "is_read" to true,
                    "read_at" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (ex: Exception) {
            Result.failure(ex)
        }
    }

    override suspend fun markAllAsRead(userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val unread = collection
                .whereEqualTo("recipient_id", userId)
                .whereEqualTo("is_read", false)
                .get()
                .await()
            if (unread.isEmpty) return@withContext Result.success(Unit)
            val batch = firestore.batch()
            unread.documents.forEach { doc ->
                batch.update(
                    doc.reference,
                    mapOf(
                        "is_read" to true,
                        "read_at" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (ex: Exception) {
            Result.failure(ex)
        }
    }
}

class LocalNotificationRepository : NotificationRepository {
    private val _items = MutableStateFlow<List<AppNotification>>(emptyList())

    override fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        _items.map { list -> list.filter { it.recipientId == userId }.sortedByDescending { it.createdAt } }

    override suspend fun sendNotification(notification: AppNotification): Result<Unit> {
        _items.value = _items.value + notification
        return Result.success(Unit)
    }

    override suspend fun markAsRead(notificationId: String): Result<Unit> {
        _items.value = _items.value.map { if (it.id == notificationId) it.copy(isRead = true) else it }
        return Result.success(Unit)
    }

    override suspend fun markAllAsRead(userId: String): Result<Unit> {
        _items.value = _items.value.map { if (it.recipientId == userId) it.copy(isRead = true) else it }
        return Result.success(Unit)
    }
}

