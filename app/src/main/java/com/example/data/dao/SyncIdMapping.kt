package com.example.data.dao

/**
 * Proyeksi ringan hanya (id, syncId) untuk pemetaan sinkronisasi Firestore
 * tanpa memuat seluruh kolom entitas ke memori.
 */
data class SyncIdMapping(
    val id: Int,
    val syncId: String
)
