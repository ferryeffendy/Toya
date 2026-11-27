package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.entity.PendingSyncEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingSyncDao {
    @Query("SELECT COUNT(*) FROM pending_sync")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM pending_sync ORDER BY updatedAt ASC")
    fun observeAllPending(): Flow<List<PendingSyncEntity>>

    @Query("SELECT * FROM pending_sync ORDER BY updatedAt ASC")
    suspend fun getAllPending(): List<PendingSyncEntity>

    @Query("SELECT * FROM pending_sync WHERE collectionName = :collectionName AND syncId = :syncId LIMIT 1")
    suspend fun getByKey(collectionName: String, syncId: String): PendingSyncEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: PendingSyncEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueAll(items: List<PendingSyncEntity>)

    @Query("DELETE FROM pending_sync WHERE collectionName = :collectionName AND syncId = :syncId")
    suspend fun remove(collectionName: String, syncId: String)

    @Query("DELETE FROM pending_sync WHERE collectionName = :collectionName AND syncId = :syncId AND updatedAt <= :maxUpdatedAt")
    suspend fun removeIfNotNewer(collectionName: String, syncId: String, maxUpdatedAt: Long)

    @Query("DELETE FROM pending_sync WHERE collectionName = :collectionName AND syncId IN (:syncIds)")
    suspend fun removeByCollectionAndSyncIds(collectionName: String, syncIds: List<String>)

    @Query("DELETE FROM pending_sync WHERE updatedAt < :threshold")
    suspend fun pruneStaleEntries(threshold: Long)

    @Query("SELECT COUNT(*) FROM pending_sync")
    suspend fun getQueueSize(): Int

    @Query("DELETE FROM pending_sync")
    suspend fun deleteAll()
}
