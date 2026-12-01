package com.example.data.entity

import androidx.room.Entity
import androidx.room.Index

/**
 * Tabel dead-letter untuk item sinkronisasi yang ditolak permanen oleh Firestore
 * (mis. INVALID_ARGUMENT, OUT_OF_RANGE, DATA_LOSS, atau PERMISSION_DENIED berulang)
 * agar tidak pernah dibuang diam-diam tanpa sepengetahuan pengguna.
 */
@Entity(
    tableName = "failed_sync",
    primaryKeys = ["collectionName", "syncId"],
    indices = [Index(value = ["failedAt"])]
)
data class FailedSyncEntity(
    val collectionName: String,
    val syncId: String,
    val operation: String,
    val updatedAt: Long,
    val failedAt: Long = System.currentTimeMillis(),
    val errorCode: String = "",
    val errorMessage: String = "",
    val attempts: Int = 1
)
