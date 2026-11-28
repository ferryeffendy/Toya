package com.example.data.repository

import com.example.data.database.AppDatabase
import com.example.data.entity.PendingSyncEntity
import com.example.util.SyncOperations
import kotlin.math.floor

internal object RepositorySyncSupport {

    fun monotonicNow(vararg baseTimestamps: Long): Long {
        val current = System.currentTimeMillis()
        val highestBase = baseTimestamps.maxOrNull() ?: 0L
        return if (current > highestBase) current else highestBase + 1L
    }

    fun safeRupiahToLong(amount: Double): Long {
        if (!amount.isFinite() || amount <= 0.0) return 0L
        return floor(amount).toLong().coerceAtLeast(0L)
    }

    suspend fun enqueueUpsert(db: AppDatabase, collection: String, syncId: String, updatedAt: Long) {
        db.pendingSyncDao().enqueue(
            PendingSyncEntity(
                collectionName = collection,
                syncId = syncId,
                operation = SyncOperations.UPSERT,
                updatedAt = updatedAt
            )
        )
    }

    suspend fun enqueueDelete(db: AppDatabase, collection: String, syncId: String, updatedAt: Long) {
        db.pendingSyncDao().enqueue(
            PendingSyncEntity(
                collectionName = collection,
                syncId = syncId,
                operation = SyncOperations.DELETE,
                updatedAt = updatedAt
            )
        )
    }
}
