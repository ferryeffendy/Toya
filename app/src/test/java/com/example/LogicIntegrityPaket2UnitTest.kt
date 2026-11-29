package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.PerawatanItem
import com.example.data.entity.Produk
import com.example.data.repository.ToyaRepository
import com.example.util.ExportHelper
import com.example.util.PerawatanScheduler
import com.example.util.SyncCollections
import com.example.util.SyncOperations
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

/**
 * Pengujian integritas logika Paket 2 (#5–#6):
 * 5. Konsistensi 2-arah Pengeluaran <-> PerawatanLog (edit/hapus/undo) & proteksi jadwal backdated.
 * 6. Penyelarasan mutasi karyawan dengan firestore.rules (preserveExistingCommission),
 *    sanitasi master kurir, dan normalisasi matematika/panjang impor JSON cadangan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LogicIntegrityPaket2UnitTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: ToyaRepository

    private val zone = ZoneId.of("Asia/Jakarta")

    private fun epochOf(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = ToyaRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // =========================================================================
    // #5A: Backdated maintenance completion must NEVER rewind schedule dates
    // =========================================================================

    @Test
    fun completePerawatan_backdatedEntry_doesNotRewindTerakhirSelesaiOrJadwalBerikutnya() = runBlocking {
        val newestDone = epochOf(2026, 6, 20)
        val backdatedDone = epochOf(2026, 5, 10)
        val expectedNextDue = PerawatanScheduler.calculateNextDueDateMillis(newestDone, 30)

        val itemId = repo.insertPerawatan(
            PerawatanItem(
                nama = "Filter Sedimen",
                intervalHari = 30,
                terakhirSelesai = newestDone,
                jadwalBerikutnya = expectedNextDue,
                syncId = "perawatan_sedimen_1"
            )
        ).toInt()
        val item = db.perawatanDao().getById(itemId)!!

        // Record a forgotten older maintenance entry with cost
        val saved = repo.completePerawatan(
            item = item,
            tanggalSelesai = backdatedDone,
            biaya = 75_000.0,
            catatan = "Riwayat bulan lalu"
        )
        assertTrue(saved)

        val afterItem = db.perawatanDao().getById(itemId)!!
        assertEquals("terakhirSelesai must not rewind", newestDone, afterItem.terakhirSelesai)
        assertEquals("jadwalBerikutnya must not rewind", expectedNextDue, afterItem.jadwalBerikutnya)

        val logs = db.perawatanLogDao().getByPerawatanSyncId("perawatan_sedimen_1")
        assertEquals(1, logs.size)
        assertEquals(backdatedDone, logs.first().tanggalSelesai)
        assertEquals(75_000.0, logs.first().biaya, 0.01)
        assertNotNull(logs.first().pengeluaranSyncId)

        val expenses = db.pengeluaranDao().getAllOnce()
        assertEquals(1, expenses.size)
        assertEquals(75_000.0, expenses.first().nominal, 0.01)
    }

    @Test
    fun completePerawatanBatch_andRecordLinkedLog_protectScheduleFromBackdatedEntries() = runBlocking {
        val newestDone = epochOf(2026, 6, 25)
        val backdatedDone = epochOf(2026, 6, 1)
        val expectedNextDue = PerawatanScheduler.calculateNextDueDateMillis(newestDone, 7)

        val itemId = repo.insertPerawatan(
            PerawatanItem(
                nama = "Cek TDS",
                intervalHari = 7,
                terakhirSelesai = newestDone,
                jadwalBerikutnya = expectedNextDue,
                syncId = "perawatan_tds_1"
            )
        ).toInt()
        val item = db.perawatanDao().getById(itemId)!!

        val batchCount = repo.completePerawatanBatch(
            items = listOf(item),
            tanggalSelesai = backdatedDone,
            catatan = "Batch backdated"
        )
        assertEquals(1, batchCount)

        val afterBatch = db.perawatanDao().getById(itemId)!!
        assertEquals(newestDone, afterBatch.terakhirSelesai)
        assertEquals(expectedNextDue, afterBatch.jadwalBerikutnya)

        val linkedSaved = repo.recordLinkedOrStandalonePerawatanLog(
            targetScheduleSyncId = item.syncId,
            namaPerawatan = item.nama,
            tanggalSelesai = backdatedDone,
            catatan = "Cek membran backdated",
            biaya = 0.0
        )
        assertTrue(linkedSaved)

        val afterLinked = db.perawatanDao().getById(itemId)!!
        assertEquals(newestDone, afterLinked.terakhirSelesai)
        assertEquals(expectedNextDue, afterLinked.jadwalBerikutnya)
        assertEquals(2, db.perawatanLogDao().getByPerawatanSyncId(item.syncId).size)
    }

    // =========================================================================
    // #5B: updatePerawatan recalculates jadwalBerikutnya when intervalHari changes
    // =========================================================================

    @Test
    fun updatePerawatan_intervalChanged_recalculatesJadwalBerikutnyaFromTerakhirSelesai() = runBlocking {
        val lastDone = epochOf(2026, 6, 1)
        val initialDue = PerawatanScheduler.calculateNextDueDateMillis(lastDone, 30)
        val itemId = repo.insertPerawatan(
            PerawatanItem(
                nama = "Cuci Tangki",
                intervalHari = 30,
                terakhirSelesai = lastDone,
                jadwalBerikutnya = initialDue,
                syncId = "perawatan_tangki_1"
            )
        ).toInt()
        val existing = db.perawatanDao().getById(itemId)!!

        // Change intervalHari to 14 without overriding jadwalBerikutnya
        repo.updatePerawatan(existing.copy(intervalHari = 14))
        val updated = db.perawatanDao().getById(itemId)!!
        assertEquals(14, updated.intervalHari)
        assertEquals(
            PerawatanScheduler.calculateNextDueDateMillis(lastDone, 14),
            updated.jadwalBerikutnya
        )

        // Explicit jadwalBerikutnya override must be respected
        val customDue = epochOf(2026, 7, 10)
        repo.updatePerawatan(updated.copy(intervalHari = 21, jadwalBerikutnya = customDue))
        val customUpdated = db.perawatanDao().getById(itemId)!!
        assertEquals(21, customUpdated.intervalHari)
        assertEquals(customDue, customUpdated.jadwalBerikutnya)
    }

    // =========================================================================
    // #5C: Bidirectional Pengeluaran <-> PerawatanLog sync (update/delete/undo)
    // =========================================================================

    @Test
    fun pengeluaranEditDeleteRestore_staysBidirectionallySyncedWithPerawatanLog() = runBlocking {
        val doneDate = epochOf(2026, 6, 15)
        val itemId = repo.insertPerawatan(
            PerawatanItem(
                nama = "Membran RO",
                intervalHari = 180,
                jadwalBerikutnya = PerawatanScheduler.calculateNextDueDateMillis(doneDate, 180),
                syncId = "perawatan_ro_1"
            )
        ).toInt()
        val item = db.perawatanDao().getById(itemId)!!

        assertTrue(repo.completePerawatan(item, doneDate, biaya = 350_000.0, catatan = "Ganti membran"))

        val initialLog = db.perawatanLogDao().getByPerawatanSyncId(item.syncId).single()
        val expSyncId = initialLog.pengeluaranSyncId
        assertNotNull(expSyncId)
        val initialExpense = db.pengeluaranDao().getBySyncId(expSyncId!!)!!
        assertEquals(350_000.0, initialExpense.nominal, 0.01)

        // 1. Edit Pengeluaran nominal -> PerawatanLog.biaya must update & enqueue sync
        repo.updatePengeluaran(initialExpense.copy(nominal = 425_000.0))
        val logAfterEdit = db.perawatanLogDao().getBySyncId(initialLog.syncId)!!
        assertEquals(425_000.0, logAfterEdit.biaya, 0.01)
        assertEquals(expSyncId, logAfterEdit.pengeluaranSyncId)
        val pendingLogAfterEdit = db.pendingSyncDao().getByKey(SyncCollections.PERAWATAN_LOG, initialLog.syncId)
        assertNotNull(pendingLogAfterEdit)
        assertEquals(SyncOperations.UPSERT, pendingLogAfterEdit!!.operation)

        // 2. Delete Pengeluaran -> PerawatanLog must clear biaya=0 and pengeluaranSyncId=null
        val latestExpense = db.pengeluaranDao().getBySyncId(expSyncId)!!
        repo.deletePengeluaran(latestExpense)
        assertNull(db.pengeluaranDao().getBySyncId(expSyncId))

        val logAfterDelete = db.perawatanLogDao().getBySyncId(initialLog.syncId)!!
        assertEquals(0.0, logAfterDelete.biaya, 0.01)
        assertNull(logAfterDelete.pengeluaranSyncId)
        val pendingExpAfterDelete = db.pendingSyncDao().getByKey(SyncCollections.PENGELUARAN, expSyncId)
        assertEquals(SyncOperations.DELETE, pendingExpAfterDelete?.operation)
        val pendingLogAfterDelete = db.pendingSyncDao().getByKey(SyncCollections.PERAWATAN_LOG, initialLog.syncId)
        assertEquals(SyncOperations.UPSERT, pendingLogAfterDelete?.operation)

        // 3. Undo (restorePengeluaran) -> PerawatanLog relinks biaya & pengeluaranSyncId seamlessly
        repo.restorePengeluaran(latestExpense)
        val restoredExpense = db.pengeluaranDao().getBySyncId(expSyncId)
        assertNotNull(restoredExpense)
        assertEquals(425_000.0, restoredExpense!!.nominal, 0.01)

        val logAfterRestore = db.perawatanLogDao().getBySyncId(initialLog.syncId)!!
        assertEquals(425_000.0, logAfterRestore.biaya, 0.01)
        assertEquals(expSyncId, logAfterRestore.pengeluaranSyncId)
        assertTrue(logAfterRestore.updatedAt > logAfterDelete.updatedAt)
    }

    // =========================================================================
    // #6A: preserveExistingCommission keeps staff edits compliant with firestore.rules
    // =========================================================================

    @Test
    fun updateTransaksi_preserveExistingCommission_keepsOriginalCommissionAfterRateChange() = runBlocking {
        val prodId = repo.insertProduk(Produk(nama_produk = "RO 19L", harga = 6_000.0)).toInt()
        val kurirId = repo.insertKurir(
            Kurir(nama = "Budi", komisi_per_galon = 1_000.0, email = "budi@depot.id", syncId = "kurir_budi")
        ).toInt()
        val custId = repo.insertPelanggan(Pelanggan(nama = "Bu Sari", id_kurir_langganan = kurirId)).toInt()

        val txId = repo.recordTransaksi(
            tanggal = 1_700_000_000_000L,
            idPelanggan = custId,
            idKurir = kurirId,
            idProduk = prodId,
            jumlah = 5,
            hargaSatuan = 6_000.0,
            metodeBayar = "-",
            status = "Kasbon",
            uangMuka = 0L,
            sisaKasbon = 30_000L
        ).toInt()

        val originalTx = db.transaksiDao().getDetailById(txId)!!.transaksi
        assertEquals(5_000.0, originalTx.total_komisi, 0.01)

        // Owner later raises courier commission from 1.000 -> 1.500 per gallon
        val kurir = db.kurirDao().getById(kurirId)!!
        repo.updateKurir(kurir.copy(komisi_per_galon = 1_500.0))

        // Staff updates payment status to Lunas with preserveExistingCommission = true
        repo.updateTransaksi(
            id = txId,
            tanggal = originalTx.tanggal,
            idPelanggan = custId,
            idKurir = kurirId,
            idProduk = prodId,
            jumlah = 5,
            hargaSatuan = 6_000.0,
            metodeBayar = "Cash",
            status = "Lunas",
            uangMuka = 0L,
            preserveExistingCommission = true
        )

        val afterStaffEdit = db.transaksiDao().getDetailById(txId)!!.transaksi
        assertEquals("Lunas", afterStaffEdit.status)
        assertEquals(
            "Staff edit must preserve total_komisi to comply with firestore.rules",
            5_000.0,
            afterStaffEdit.total_komisi,
            0.01
        )

        // Owner edit (preserveExistingCommission = false) recalculates commission using updated rate
        repo.updateTransaksi(
            id = txId,
            tanggal = originalTx.tanggal,
            idPelanggan = custId,
            idKurir = kurirId,
            idProduk = prodId,
            jumlah = 5,
            hargaSatuan = 6_000.0,
            metodeBayar = "Transfer",
            status = "Lunas",
            uangMuka = 0L,
            preserveExistingCommission = false
        )

        val afterOwnerEdit = db.transaksiDao().getDetailById(txId)!!.transaksi
        assertEquals(7_500.0, afterOwnerEdit.total_komisi, 0.01)
    }

    // =========================================================================
    // #6B: MasterDataRepositoryDelegate kurir field sanitization
    // =========================================================================

    @Test
    fun insertAndUpdateKurir_sanitizesEmailCommissionAturanAndClearsLegacyPassword() = runBlocking {
        val longAturan = "A".repeat(350)
        @Suppress("DEPRECATION")
        val id = repo.insertKurir(
            Kurir(
                nama = "  Andi  ",
                komisi_per_galon = -500.0,
                email = "  ANDI@Example.COM ",
                password = "secret_legacy_password",
                aturan_komisi = longAturan
            )
        ).toInt()

        val saved = db.kurirDao().getById(id)!!
        assertEquals("Andi", saved.nama)
        assertEquals(0.0, saved.komisi_per_galon, 0.01)
        assertEquals("andi@example.com", saved.email)
        @Suppress("DEPRECATION")
        assertEquals("", saved.password)
        assertEquals(200, saved.aturan_komisi.length)

        @Suppress("DEPRECATION")
        repo.updateKurir(
            saved.copy(
                komisi_per_galon = Double.NaN,
                email = "  ANDI.NEW@Example.COM ",
                password = "another_secret",
                aturan_komisi = "B".repeat(260)
            )
        )

        val updated = db.kurirDao().getById(id)!!
        assertEquals(0.0, updated.komisi_per_galon, 0.01)
        assertEquals("andi.new@example.com", updated.email)
        @Suppress("DEPRECATION")
        assertEquals("", updated.password)
        assertEquals(200, updated.aturan_komisi.length)
    }

    // =========================================================================
    // #6C: ExportJsonImporter enforces firestore.rules bounds on kurir & kasbon_logs
    // =========================================================================

    @Test
    fun importJsonData_normalizesKasbonLogMathAndTruncatesKurirAturanToFirestoreRules() = runBlocking {
        val longAturan = "R".repeat(450)
        val backupJson = """
            {
              "master_kurir": [
                {
                  "id": 1,
                  "syncId": "kurir_imp_1",
                  "nama": "Joko",
                  "komisi_per_galon": 1000,
                  "email": "joko@depot.id",
                  "akses_aktif": true,
                  "skema_komisi": "TETAP",
                  "aturan_komisi": "$longAturan"
                }
              ],
              "master_produk": [
                {
                  "id": 1,
                  "syncId": "prod_imp_1",
                  "nama_produk": "Galon RO",
                  "harga": 6000
                }
              ],
              "data_pelanggan_nested": [
                {
                  "id": 1,
                  "syncId": "cust_imp_1",
                  "nama": "Pak Hasan",
                  "alamat": "Jl. Merpati",
                  "no_hp": "08123456789",
                  "sisa_kasbon": 10000
                }
              ],
              "kasbon_logs": [
                {
                  "id": 1,
                  "syncId": "klog_broken_math",
                  "pelangganSyncId": "cust_imp_1",
                  "tanggal": 1700000000000,
                  "jumlah_bayar": 20000,
                  "sisa_kasbon_sebelum": 12000,
                  "sisa_kasbon_sesudah": 5000,
                  "metode_bayar": "Cash",
                  "catatan": "Data backup tidak sinkron"
                }
              ]
            }
        """.trimIndent()

        val result = ExportHelper.importJsonData(context, db, backupJson, ownerEmail = "owner@depot.id")
        assertTrue(result.success)

        val importedKurir = db.kurirDao().getBySyncId("kurir_imp_1")!!
        assertEquals(200, importedKurir.aturan_komisi.length)

        val importedLog = db.kasbonLogDao().getBySyncId("klog_broken_math")!!
        assertEquals(20_000.0, importedLog.jumlah_bayar, 0.01)
        assertTrue(
            "sisa_kasbon_sebelum must be >= jumlah_bayar",
            importedLog.sisa_kasbon_sebelum >= importedLog.jumlah_bayar
        )
        assertTrue(
            "sisa_kasbon_sesudah must satisfy sisa_kasbon_sebelum - jumlah_bayar == sisa_kasbon_sesudah",
            abs((importedLog.sisa_kasbon_sebelum - importedLog.jumlah_bayar) - importedLog.sisa_kasbon_sesudah) <= 0.01
        )
        assertTrue(importedLog.sisa_kasbon_sesudah >= 0.0)
    }
}
