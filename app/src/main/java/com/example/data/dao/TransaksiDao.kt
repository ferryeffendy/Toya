package com.example.data.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import kotlinx.coroutines.flow.Flow

@Dao
interface TransaksiDao {
    @Transaction
    @Query("SELECT * FROM transaksi ORDER BY tanggal DESC")
    fun getAllWithDetail(): Flow<List<TransaksiDetail>>

    @Query("SELECT * FROM transaksi ORDER BY tanggal DESC")
    fun getTransaksiPaged(): PagingSource<Int, Transaksi>

    @Query("SELECT * FROM transaksi WHERE isDeleted = 0 AND status NOT IN ('Dihapus', 'dihapus', 'DIHAPUS') ORDER BY tanggal DESC")
    fun getActiveTransaksiPaged(): PagingSource<Int, Transaksi>

    @Query("SELECT * FROM transaksi WHERE isDeleted = 0 AND status NOT IN ('Dihapus', 'dihapus', 'DIHAPUS') AND id_kurir = :kurirId ORDER BY tanggal DESC")
    fun getActiveTransaksiByKurirPaged(kurirId: Int): PagingSource<Int, Transaksi>

    @Query("SELECT COUNT(*) FROM transaksi WHERE isDeleted = 0 AND status NOT IN ('Dihapus', 'dihapus', 'DIHAPUS')")
    fun observeActiveCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM transaksi WHERE isDeleted = 0 AND status NOT IN ('Dihapus', 'dihapus', 'DIHAPUS') AND id_kurir = :kurirId")
    fun observeActiveCountByKurir(kurirId: Int): Flow<Int>

    @Transaction
    @Query(
        """
        SELECT * FROM transaksi
        WHERE tanggal >= :lookbackStart
           OR status IN ('Kasbon', 'kasbon', 'KASBON')
           OR (tanggalBayar IS NOT NULL AND tanggalBayar >= :lookbackStart)
           OR (
               (isDeleted = 1 OR status IN ('Dihapus', 'dihapus', 'DIHAPUS'))
               AND id_pelanggan IN (SELECT DISTINCT id_pelanggan FROM kasbon_log WHERE tanggal >= :lookbackStart)
           )
        ORDER BY tanggal DESC
        """
    )
    fun observeForDashboardWindow(lookbackStart: Long): Flow<List<TransaksiDetail>>

    @Transaction
    @Query("SELECT * FROM transaksi WHERE tanggal >= :startTime AND tanggal <= :endTime ORDER BY tanggal DESC")
    fun getByDateRangeWithDetail(startTime: Long, endTime: Long): Flow<List<TransaksiDetail>>

    @Transaction
    @Query("SELECT * FROM transaksi WHERE status IN ('Kasbon', 'kasbon', 'KASBON') ORDER BY tanggal DESC")
    fun getAllKasbonWithDetail(): Flow<List<TransaksiDetail>>

    @Transaction
    @Query("SELECT * FROM transaksi WHERE id_pelanggan = :pelangganId ORDER BY tanggal DESC")
    fun getByPelangganWithDetail(pelangganId: Int): Flow<List<TransaksiDetail>>

    @Query("SELECT tanggal FROM transaksi WHERE id_pelanggan = :pelangganId ORDER BY tanggal ASC")
    suspend fun getAllDatesByPelanggan(pelangganId: Int): List<Long>

    @Query("SELECT COUNT(*) FROM transaksi WHERE id_pelanggan = :pelangganId")
    suspend fun countByPelanggan(pelangganId: Int): Int

    @Transaction
    @Query("SELECT * FROM transaksi WHERE id = :id LIMIT 1")
    suspend fun getDetailById(id: Int): TransaksiDetail?

    @Query("SELECT * FROM transaksi WHERE id_pelanggan = :pelangganId AND status IN ('Kasbon', 'kasbon', 'KASBON') AND isDeleted = 0 ORDER BY tanggal ASC, id ASC")
    suspend fun getUnpaidByPelanggan(pelangganId: Int): List<Transaksi>

    @Query("SELECT * FROM transaksi WHERE id_pelanggan = :pelangganId ORDER BY tanggal ASC, id ASC")
    suspend fun getByPelangganOnce(pelangganId: Int): List<Transaksi>

    @Query("SELECT * FROM transaksi WHERE status IN ('Kasbon', 'kasbon', 'KASBON') AND isDeleted = 0 ORDER BY tanggal ASC, id ASC")
    suspend fun getAllUnpaidOnce(): List<Transaksi>

    @Query("SELECT * FROM transaksi ORDER BY tanggal DESC")
    suspend fun getAllOnce(): List<Transaksi>

    @Query("SELECT * FROM transaksi WHERE syncId = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): Transaksi?

    @Query("SELECT * FROM transaksi WHERE id_produk = :produkId")
    suspend fun getByProdukIdOnce(produkId: Int): List<Transaksi>

    @Query("SELECT * FROM transaksi WHERE id_kurir = :kurirId")
    suspend fun getByKurirIdOnce(kurirId: Int): List<Transaksi>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaksi: Transaksi): Long

    @Update
    suspend fun update(transaksi: Transaksi)

    @Delete
    suspend fun delete(transaksi: Transaksi)

    @Query("DELETE FROM transaksi WHERE syncId = :syncId")
    suspend fun deleteBySyncId(syncId: String)

    @Query("UPDATE transaksi SET status = 'Lunas', sisaKasbon = 0, updatedAt = :updatedAt WHERE id = :id")
    suspend fun markAsLunas(id: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE transaksi SET id_produk = NULL, updatedAt = :updatedAt WHERE id_produk = :produkId")
    suspend fun clearProdukFromTransaksi(produkId: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE transaksi SET id_kurir = NULL, updatedAt = :updatedAt WHERE id_kurir = :kurirId")
    suspend fun clearKurirFromTransaksi(kurirId: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT tanggal, SUM(total_harga) as total FROM transaksi WHERE tanggal >= :startTime AND status NOT IN ('Dihapus', 'dihapus', 'DIHAPUS') AND isDeleted = 0 GROUP BY tanggal ORDER BY tanggal ASC")
    fun getDailyRevenueLast30Days(startTime: Long): Flow<List<DailyRevenue>>

    @Query(
        """
        SELECT COALESCE(SUM(
            CASE 
                WHEN status IN ('Lunas', 'lunas', 'LUNAS') THEN total_harga 
                ELSE CAST(uangMuka AS REAL) 
            END
        ), 0.0)
        FROM transaksi
        WHERE tanggal >= :startTime AND tanggal <= :endTime AND status NOT IN ('Dihapus', 'dihapus', 'DIHAPUS') AND isDeleted = 0
        """
    )
    fun getTotalPendapatanByDateRange(startTime: Long, endTime: Long): Flow<Double>

    @Query("DELETE FROM transaksi")
    suspend fun deleteAll()
}

data class DailyRevenue(
    val tanggal: Long,
    val total: Double
)
