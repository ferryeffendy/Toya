package com.example.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.util.SyncableEntity
import java.util.UUID

@Entity(
    tableName = "kurir",
    indices = [
        Index(value = ["syncId"], unique = true),
        Index(value = ["isDeleted", "nama"])
    ]
)
data class Kurir(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nama: String = "",
    val komisi_per_galon: Double = 0.0,
    val email: String = "",
    // Legacy: kolom lama dipertahankan agar migrasi aman, tetapi selalu diisi kosong.
    @Deprecated("Password tidak lagi dipakai; autentikasi memakai akun Google.")
    val password: String = "",
    val akses_aktif: Boolean = true,
    val skema_komisi: String = "TETAP",
    val aturan_komisi: String = "",
    override val updatedAt: Long = System.currentTimeMillis(),
    override val syncId: String = UUID.randomUUID().toString(),
    val isDeleted: Boolean = false
) : SyncableEntity
