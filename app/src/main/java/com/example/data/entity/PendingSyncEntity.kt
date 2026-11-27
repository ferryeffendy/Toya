package com.example.data.entity

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "pending_sync",
    primaryKeys = ["collectionName", "syncId"],
    indices = [Index(value = ["updatedAt"])]
)
data class PendingSyncEntity(
    val collectionName: String,
    val syncId: String,
    val operation: String,
    val updatedAt: Long = System.currentTimeMillis()
)
