package com.example.myapplication.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val actorUserId: String,
    val action: String,
    val targetUserId: String? = null,
    val details: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
