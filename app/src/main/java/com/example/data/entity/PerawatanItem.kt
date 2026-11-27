package com.example.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.util.SyncableEntity
import java.util.UUID

/**
 * Jadwal perawatan berkala mesin RO depot (akses khusus pemilik).
 */
@Entity(
    tableName = "perawatan_item",
    indices = [
        Index(value = ["syncId"], unique = true),
        Index(value = ["jadwalBerikutnya", "nama"])
    ]
)
data class PerawatanItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nama: String = "",
    val intervalHari: Int = 30,
    val terakhirSelesai: Long? = null,
    val jadwalBerikutnya: Long = 0L,
    override val updatedAt: Long = System.currentTimeMillis(),
    override val syncId: String = UUID.randomUUID().toString()
) : SyncableEntity
