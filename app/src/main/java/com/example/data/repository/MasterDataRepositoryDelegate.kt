package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.database.AppDatabase
import com.example.data.entity.Kurir
import com.example.data.entity.Produk
import com.example.util.SyncCollections

internal class MasterDataRepositoryDelegate(
    private val db: AppDatabase,
    private val notifyLocalMutation: () -> Unit
) {
    suspend fun insertProduk(produk: Produk): Long {
        val now = System.currentTimeMillis()
        val entity = produk.copy(updatedAt = now)
        val id = db.withTransaction {
            val insertedId = db.produkDao().insert(entity)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PRODUK, entity.syncId, now)
            insertedId
        }
        notifyLocalMutation()
        return id
    }

    suspend fun updateProduk(produk: Produk) {
        db.withTransaction {
            val existing = db.produkDao().getById(produk.id)
            val now = RepositorySyncSupport.monotonicNow(produk.updatedAt, existing?.updatedAt ?: 0L)
            val entity = produk.copy(updatedAt = now)
            db.produkDao().update(entity)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PRODUK, entity.syncId, now)
        }
        notifyLocalMutation()
    }

    suspend fun deleteProduk(produk: Produk) {
        db.withTransaction {
            val affectedTx = db.transaksiDao().getByProdukIdOnce(produk.id)
            val existing = db.produkDao().getById(produk.id)
            val maxTxTs = affectedTx.maxOfOrNull { it.updatedAt } ?: 0L
            val now = RepositorySyncSupport.monotonicNow(produk.updatedAt, existing?.updatedAt ?: 0L, maxTxTs)
            db.transaksiDao().clearProdukFromTransaksi(produk.id, now)
            affectedTx.forEach { tx ->
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.TRANSAKSI, tx.syncId, now)
            }
            db.produkDao().delete(produk)
            RepositorySyncSupport.enqueueDelete(db, SyncCollections.PRODUK, produk.syncId, now)
        }
        notifyLocalMutation()
    }

    suspend fun getProdukById(id: Int): Produk? = db.produkDao().getById(id)

    suspend fun insertKurir(kurir: Kurir): Long {
        val now = System.currentTimeMillis()
        @Suppress("DEPRECATION")
        val entity = kurir.copy(
            nama = kurir.nama.trim().take(120),
            komisi_per_galon = kurir.komisi_per_galon.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
            email = kurir.email.trim().lowercase().take(160),
            skema_komisi = kurir.skema_komisi.trim().take(40).ifBlank { "TETAP" },
            aturan_komisi = kurir.aturan_komisi.trim().take(200),
            password = "",
            updatedAt = now
        )
        val id = db.withTransaction {
            val insertedId = db.kurirDao().insert(entity)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.KURIR, entity.syncId, now)
            insertedId
        }
        notifyLocalMutation()
        return id
    }

    suspend fun updateKurir(kurir: Kurir) {
        db.withTransaction {
            val existing = db.kurirDao().getById(kurir.id)
            val now = RepositorySyncSupport.monotonicNow(kurir.updatedAt, existing?.updatedAt ?: 0L)
            @Suppress("DEPRECATION")
            val entity = kurir.copy(
                nama = kurir.nama.trim().take(120),
                komisi_per_galon = kurir.komisi_per_galon.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0,
                email = kurir.email.trim().lowercase().take(160),
                skema_komisi = kurir.skema_komisi.trim().take(40).ifBlank { "TETAP" },
                aturan_komisi = kurir.aturan_komisi.trim().take(200),
                password = "",
                updatedAt = now
            )
            db.kurirDao().update(entity)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.KURIR, entity.syncId, now)
        }
        notifyLocalMutation()
    }

    suspend fun deleteKurir(kurir: Kurir) {
        db.withTransaction {
            val latest = db.kurirDao().getById(kurir.id) ?: kurir
            val allCust = db.pelangganDao().getByKurirIdOnce(kurir.id)
            val maxCustTs = allCust.maxOfOrNull { it.updatedAt } ?: 0L
            val now = RepositorySyncSupport.monotonicNow(kurir.updatedAt, latest.updatedAt, maxCustTs)
            // Nonaktifkan dan sembunyikan kurir, tetapi jangan hapus barisnya
            // karena transaksi lama masih memakai id_kurir untuk komisi historis.
            val updated = latest.copy(
                akses_aktif = false,
                isDeleted = true,
                updatedAt = now
            )
            db.kurirDao().update(updated)
            RepositorySyncSupport.enqueueUpsert(db, SyncCollections.KURIR, updated.syncId, now)

            // Lepaskan tautan kurir langganan pada pelanggan aktif agar tidak merujuk ke kurir nonaktif
            allCust.forEach { p ->
                val updatedCust = p.copy(id_kurir_langganan = null, updatedAt = now)
                db.pelangganDao().update(updatedCust)
                RepositorySyncSupport.enqueueUpsert(db, SyncCollections.PELANGGAN, updatedCust.syncId, now)
            }
        }
        notifyLocalMutation()
    }

    suspend fun getKurirById(id: Int): Kurir? = db.kurirDao().getById(id)
}
