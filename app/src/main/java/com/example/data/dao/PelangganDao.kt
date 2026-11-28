package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.entity.Pelanggan
import kotlinx.coroutines.flow.Flow

@Dao
interface PelangganDao {
    @Query("SELECT * FROM pelanggan ORDER BY nama ASC")
    fun getAll(): Flow<List<Pelanggan>>

    @Query("SELECT * FROM pelanggan ORDER BY nama ASC")
    suspend fun getAllOnce(): List<Pelanggan>

    @Query("SELECT * FROM pelanggan WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): Pelanggan?

    @Query("SELECT * FROM pelanggan WHERE syncId = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): Pelanggan?

    @Query("SELECT * FROM pelanggan WHERE id_kurir_langganan = :kurirId")
    suspend fun getByKurirIdOnce(kurirId: Int): List<Pelanggan>

    @Query("SELECT id, syncId FROM pelanggan")
    suspend fun getSyncIdMappings(): List<SyncIdMapping>

    @Query("""
        SELECT p.* FROM pelanggan p
        WHERE p.isDeleted = 0
          AND COALESCE(p.alamat, '') NOT LIKE '[DIHAPUS:%'
          AND (
              COALESCE(p.sisa_kasbon, 0.0) > 0 
              OR p.id IN (SELECT DISTINCT id_pelanggan FROM transaksi WHERE LOWER(status) = 'kasbon' AND isDeleted = 0)
          )
        ORDER BY p.sisa_kasbon DESC, p.nama ASC
    """)
    fun getWithKasbon(): Flow<List<Pelanggan>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pelanggan: Pelanggan): Long

    @Update
    suspend fun update(pelanggan: Pelanggan)

    @Delete
    suspend fun delete(pelanggan: Pelanggan)

    @Query("DELETE FROM pelanggan WHERE syncId = :syncId")
    suspend fun deleteBySyncId(syncId: String)

    @Query("UPDATE pelanggan SET sisa_kasbon = CASE WHEN (COALESCE(sisa_kasbon, 0.0) + :delta) < 0 THEN 0.0 ELSE (COALESCE(sisa_kasbon, 0.0) + :delta) END, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateKasbon(id: Int, delta: Double, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE pelanggan SET sisa_kasbon = :newBalance, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setKasbon(id: Int, newBalance: Double, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT * FROM pelanggan WHERE LOWER(nama) = LOWER(:nama) LIMIT 1")
    suspend fun getByName(nama: String): Pelanggan?

    @Query("SELECT COUNT(*) FROM pelanggan")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM pelanggan WHERE isDeleted = 0 AND SUBSTR(LTRIM(COALESCE(alamat, ''), ' ' || CHAR(9) || CHAR(10) || CHAR(13)), 1, 9) != '[DIHAPUS:'")
    fun observeActiveCount(): Flow<Int>

    @Query("""
        SELECT COUNT(*) AS activeCount,
               COALESCE(SUM(CASE WHEN sisa_kasbon > 0 THEN sisa_kasbon ELSE 0.0 END), 0.0) AS totalPiutang
        FROM pelanggan
        WHERE isDeleted = 0
          AND SUBSTR(LTRIM(COALESCE(alamat, ''), ' ' || CHAR(9) || CHAR(10) || CHAR(13)), 1, 9) != '[DIHAPUS:'
    """)
    fun observeDashboardStats(): Flow<PelangganDashboardStats>

    @Query("""
        SELECT COUNT(*) AS activeCount,
               COALESCE(SUM(CASE WHEN sisa_kasbon > 0 THEN sisa_kasbon ELSE 0.0 END), 0.0) AS totalPiutang
        FROM pelanggan
        WHERE isDeleted = 0
          AND SUBSTR(LTRIM(COALESCE(alamat, ''), ' ' || CHAR(9) || CHAR(10) || CHAR(13)), 1, 9) != '[DIHAPUS:'
          AND id_kurir_langganan = :kurirId
    """)
    fun observeDashboardStatsByKurir(kurirId: Int): Flow<PelangganDashboardStats>

    @Query("""
        SELECT id FROM pelanggan
        WHERE isDeleted = 0
          AND SUBSTR(LTRIM(COALESCE(alamat, ''), ' ' || CHAR(9) || CHAR(10) || CHAR(13)), 1, 9) != '[DIHAPUS:'
          AND id_kurir_langganan = :kurirId
    """)
    fun observeActiveIdsByKurir(kurirId: Int): Flow<List<Int>>

    @Query("DELETE FROM pelanggan")
    suspend fun deleteAll()
}

data class PelangganDashboardStats(
    val activeCount: Int = 0,
    val totalPiutang: Double = 0.0
)
