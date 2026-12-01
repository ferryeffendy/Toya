package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.entity.FailedSyncEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FailedSyncDao {
    @Query("SELECT COUNT(*) FROM failed_sync")
    fun observeFailedCount(): Flow<Int>

    @Query("SELECT * FROM failed_sync ORDER BY failedAt DESC")
    fun observeAllFailed(): Flow<List<FailedSyncEntity>>

    @Query("SELECT * FROM failed_sync ORDER BY failedAt DESC")
    suspend fun getAllFailed(): List<FailedSyncEntity>

    @Query("SELECT COUNT(*) FROM failed_sync")
    suspend fun getFailedCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FailedSyncEntity)

    @Query("DELETE FROM failed_sync WHERE collectionName = :collectionName AND syncId = :syncId")
    suspend fun remove(collectionName: String, syncId: String)

    @Query("DELETE FROM failed_sync WHERE collectionName = :collectionName AND syncId IN (:syncIds)")
    suspend fun removeByCollectionAndSyncIds(collectionName: String, syncIds: List<String>)

    @Query("DELETE FROM failed_sync")
    suspend fun deleteAll()
}
