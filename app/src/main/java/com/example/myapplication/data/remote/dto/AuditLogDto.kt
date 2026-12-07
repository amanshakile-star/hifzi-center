package com.example.myapplication.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AuditLogDto(
    @SerialName("id") val id: String,
    @SerialName("actor_user_id") val actorUserId: String? = null,
    @SerialName("action") val action: String,
    @SerialName("target_user_id") val targetUserId: String? = null,
    @SerialName("details") val details: String? = null,
    @SerialName("timestamp") val timestamp: Long = System.currentTimeMillis(),
    @SerialName("created_at") val createdAt: String? = null
)
