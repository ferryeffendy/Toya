package com.example

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.PerawatanItem
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.data.repository.MasterDataRepositoryDelegate
import com.example.data.repository.PelangganKasbonRepositoryDelegate
import com.example.data.repository.PerawatanRepositoryDelegate
import com.example.data.repository.TransaksiRepositoryDelegate
import com.example.util.AccountDeletionHelper
import com.example.util.AppCheckInitializer
import com.example.util.DepotMembershipAndProfileSync
import com.example.util.DepotProfileStore
import com.example.util.DepotRole
import com.example.util.OfflineSessionManager
import com.example.util.PendingSyncSupport
import com.example.util.RealtimeSyncEngine
import com.example.util.SyncCollections
import com.example.util.SyncOperations
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RepositoryDelegatesAndAccountDeletionUnitTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private val mutationCount = AtomicInteger(0)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        mutationCount.set(0)
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun masterDataDelegate_produkCrudAndDeleteUnlinksTransaksiAndEnqueuesSync() = runBlocking {
        val delegate = MasterDataRepositoryDelegate(db) { mutationCount.incrementAndGet() }

        val prodId = delegate.insertProduk(
            Produk(nama_produk = "Air RO 19L", harga = 6_000.0, syncId = "prod_del_1")
        ).toInt()
        val pelId = db.pelangganDao().insert(
            Pelanggan(nama = "Bu Rina", syncId = "pel_m1")
        ).toInt()
        db.transaksiDao().insert(
            Transaksi(
                tanggal = 1_700_000_000_000L,
                id_pelanggan = pelId,
                id_kurir = null,
                id_produk = prodId,
                jumlah = 2,
                harga_satuan = 6_000.0,
                total_harga = 12_000.0,
                total_komisi = 0.0,
                metode_bayar = "Cash",
                status = "Lunas",
                syncId = "tx_m1",
                updatedAt = 1_700_000_000_000L
            )
        )

        val savedProd = delegate.getProdukById(prodId)!!
        delegate.updateProduk(savedProd.copy(harga = 6_500.0))
        val updatedProd = delegate.getProdukById(prodId)!!
        assertEquals(6_500.0, updatedProd.harga, 0.001)
        assertTrue(updatedProd.updatedAt > savedProd.updatedAt)

        delegate.deleteProduk(updatedProd)
        assertNull(delegate.getProdukById(prodId))
        val txAfterDelete = db.transaksiDao().getBySyncId("tx_m1")!!
        assertNull(txAfterDelete.id_produk)

        val pendingProd = db.pendingSyncDao().getByKey(SyncCollections.PRODUK, "prod_del_1")
        val pendingTx = db.pendingSyncDao().getByKey(SyncCollections.TRANSAKSI, "tx_m1")
        assertEquals(SyncOperations.DELETE, pendingProd?.operation)
        assertEquals(SyncOperations.UPSERT, pendingTx?.operation)
        assertEquals(3, mutationCount.get())
    }

    @Test
    fun masterDataDelegate_kurirSanitizesPasswordAndSoftDeleteUnlinksCustomers() = runBlocking {
        val delegate = MasterDataRepositoryDelegate(db) { mutationCount.incrementAndGet() }

        @Suppress("DEPRECATION")
        val kurirId = delegate.insertKurir(
            Kurir(
                nama = "  Andi Kurir  ",
                komisi_per_galon = -500.0,
                email = "  ANDI@Example.COM ",
                password = "secret-should-be-cleared",
                skema_komisi = "   ",
                syncId = "kur_m1"
            )
        ).toInt()

        val inserted = delegate.getKurirById(kurirId)!!
        assertEquals("Andi Kurir", inserted.nama)
        assertEquals(0.0, inserted.komisi_per_galon, 0.001)
        assertEquals("andi@example.com", inserted.email)
        @Suppress("DEPRECATION")
        assertEquals("", inserted.password)
        assertEquals("TETAP", inserted.skema_komisi)

        val pelId = db.pelangganDao().insert(
            Pelanggan(nama = "Pak Budi", id_kurir_langganan = kurirId, syncId = "pel_k1")
        ).toInt()

        delegate.deleteKurir(inserted)

        val deletedKurir = delegate.getKurirById(kurirId)!!
        assertTrue(deletedKurir.isDeleted)
        assertFalse(deletedKurir.akses_aktif)

        val customerAfter = db.pelangganDao().getById(pelId)!!
        assertNull(customerAfter.id_kurir_langganan)
        assertEquals(
            SyncOperations.UPSERT,
            db.pendingSyncDao().getByKey(SyncCollections.PELANGGAN, "pel_k1")?.operation
        )
    }

    @Test
    fun perawatanDelegate_pengeluaranUpdateDeleteAndRestoreRelinksPerawatanLog() = runBlocking {
        val delegate = PerawatanRepositoryDelegate(db) { mutationCount.incrementAndGet() }
        val now = 1_700_000_000_000L

        val scheduleId = delegate.insertPerawatan(
            PerawatanItem(
                nama = "Ganti Filter Sedimen",
                intervalHari = 30,
                jadwalBerikutnya = now,
                syncId = "prw_1"
            )
        ).toInt()
        val schedule = db.perawatanDao().getById(scheduleId)!!

        val completed = delegate.completePerawatan(
            item = schedule,
            tanggalSelesai = now,
            biaya = 75_000.0,
            catatan = "Ganti 2 cartridge"
        )
        assertTrue(completed)

        val log = db.perawatanLogDao().getByPerawatanSyncId("prw_1").single()
        val linkedExpSyncId = log.pengeluaranSyncId!!
        val linkedExp = db.pengeluaranDao().getBySyncId(linkedExpSyncId)!!
        assertEquals(75_000.0, linkedExp.nominal, 0.001)

        // Edit pengeluaran cascades new nominal to linked PerawatanLog
        delegate.updatePengeluaran(linkedExp.copy(nominal = 80_000.0))
        assertEquals(80_000.0, db.perawatanLogDao().getBySyncId(log.syncId)!!.biaya, 0.001)

        // Delete pengeluaran unlinks log and zeroes biaya
        delegate.deletePengeluaran(db.pengeluaranDao().getBySyncId(linkedExpSyncId)!!)
        val unlinkedLog = db.perawatanLogDao().getBySyncId(log.syncId)!!
        assertEquals(0.0, unlinkedLog.biaya, 0.001)
        assertNull(unlinkedLog.pengeluaranSyncId)

        // Undo restorePengeluaran restores both pengeluaran and link on PerawatanLog
        delegate.restorePengeluaran(linkedExp.copy(nominal = 80_000.0))
        val relinkedLog = db.perawatanLogDao().getBySyncId(log.syncId)!!
        assertEquals(80_000.0, relinkedLog.biaya, 0.001)
        assertEquals(linkedExpSyncId, relinkedLog.pengeluaranSyncId)
    }

    @Test
    fun perawatanDelegate_updateAndDeletePerawatanLogSyncsExpenseAndRollsBackSchedule() = runBlocking {
        val delegate = PerawatanRepositoryDelegate(db) { mutationCount.incrementAndGet() }
        val day1 = 1_700_000_000_000L
        val day2 = day1 + 10L * 86_400_000L

        val scheduleId = delegate.insertPerawatan(
            PerawatanItem(nama = "Cuci Membran RO", intervalHari = 30, jadwalBerikutnya = day1, syncId = "prw_2")
        ).toInt()
        val schedule = db.perawatanDao().getById(scheduleId)!!

        // First completion (day1, Rp 0)
        assertTrue(delegate.completePerawatan(schedule, tanggalSelesai = day1, biaya = 0.0, catatan = "Tahap 1"))
        // Second completion (day2, Rp 50.000)
        assertTrue(
            delegate.completePerawatan(
                db.perawatanDao().getById(scheduleId)!!,
                tanggalSelesai = day2,
                biaya = 50_000.0,
                catatan = "Tahap 2"
            )
        )

        val logsBefore = db.perawatanLogDao().getByPerawatanSyncId("prw_2").sortedBy { it.tanggalSelesai }
        assertEquals(2, logsBefore.size)
        val latestLog = logsBefore.last()
        val originalExpenseSyncId = latestLog.pengeluaranSyncId!!

        // Setting biaya to 0 removes linked Pengeluaran and enqueues DELETE
        assertTrue(
            delegate.updatePerawatanLog(
                log = latestLog,
                tanggalSelesaiBaru = day2,
                biayaBaru = 0.0,
                catatanBaru = "Gratis garansi"
            )
        )
        assertNull(db.pengeluaranDao().getBySyncId(originalExpenseSyncId))
        assertEquals(
            SyncOperations.DELETE,
            db.pendingSyncDao().getByKey(SyncCollections.PENGELUARAN, originalExpenseSyncId)?.operation
        )

        // Deleting latest log rolls back parent schedule's terakhirSelesai to day1
        val refreshedLatestLog = db.perawatanLogDao().getBySyncId(latestLog.syncId)!!
        delegate.deletePerawatanLog(refreshedLatestLog)
        val rolledBackSchedule = db.perawatanDao().getById(scheduleId)!!
        assertEquals(day1, rolledBackSchedule.terakhirSelesai)

        // Standalone log rejects blank name and records valid standalone entry
        assertFalse(delegate.recordLinkedOrStandalonePerawatanLog(null, "   ", day2, "Kosong", 0.0))
        assertTrue(delegate.recordLinkedOrStandalonePerawatanLog(null, "Cek Pompa Booster", day2, "Normal", 25_000.0))
        val standalone = db.perawatanLogDao().getAllOnce().first { it.perawatanSyncId == "standalone" }
        assertNotNull(standalone.pengeluaranSyncId)
    }

    @Test
    fun pelangganKasbonDelegate_guardsActiveKasbonAndAllocatesFifoWithKembalian() = runBlocking {
        val delegate = PelangganKasbonRepositoryDelegate(db) { mutationCount.incrementAndGet() }

        val pelId = delegate.insertPelanggan(
            Pelanggan(nama = "Warung Jaya", alamat = "Jl. Kenanga", sisa_kasbon = 30_000.0, syncId = "pel_fk_1")
        ).toInt()
        db.transaksiDao().insert(
            Transaksi(
                tanggal = 1_700_000_000_000L,
                id_pelanggan = pelId,
                id_kurir = null,
                id_produk = null,
                jumlah = 3,
                harga_satuan = 6_000.0,
                total_harga = 18_000.0,
                total_komisi = 0.0,
                metode_bayar = "-",
                status = "Kasbon",
                sisaKasbon = 18_000L,
                syncId = "tx_fifo_1"
            )
        )
        db.transaksiDao().insert(
            Transaksi(
                tanggal = 1_700_000_100_000L,
                id_pelanggan = pelId,
                id_kurir = null,
                id_produk = null,
                jumlah = 2,
                harga_satuan = 6_000.0,
                total_harga = 12_000.0,
                total_komisi = 0.0,
                metode_bayar = "-",
                status = "Kasbon",
                sisaKasbon = 12_000L,
                syncId = "tx_fifo_2"
            )
        )

        // Karyawan soft-delete blocked while kasbon > 0
        assertFalse(delegate.softDeletePelangganByKaryawan(delegate.getPelangganById(pelId)!!, "Budi"))

        // Pay Rp 50.000 against Rp 30.000 total -> effectivePaid 30.000, kembalian 20.000, both notes Lunas
        val breakdown = delegate.bayarKasbonPelanggan(pelId, nominalBayar = 50_000.0, metodeBayar = "Cash")
        assertNotNull(breakdown)
        assertEquals(30_000.0, breakdown!!.effectivePaid, 0.001)
        assertEquals(20_000.0, breakdown.kembalian, 0.001)
        assertEquals(0.0, breakdown.remainingAfterPay, 0.001)
        assertEquals("Lunas", db.transaksiDao().getBySyncId("tx_fifo_1")!!.status)
        assertEquals("Lunas", db.transaksiDao().getBySyncId("tx_fifo_2")!!.status)

        val log = db.kasbonLogDao().getByPelangganIdOnce(pelId).single()
        assertTrue(log.transaksiSyncIds.contains("tx_fifo_1:18000"))
        assertTrue(log.transaksiSyncIds.contains("tx_fifo_2:12000"))

        // Now kasbon is 0 -> karyawan soft-delete succeeds and restore works
        assertTrue(delegate.softDeletePelangganByKaryawan(delegate.getPelangganById(pelId)!!, "Budi"))
        val softDeleted = delegate.getPelangganById(pelId)!!
        assertTrue(softDeleted.isDeleted)
        assertEquals("Budi", softDeleted.deletedBy)

        delegate.restorePelanggan(softDeleted)
        assertFalse(delegate.getPelangganById(pelId)!!.isDeleted)

        // Permanent delete with historical transactions keeps soft-deleted row for FK integrity
        delegate.permanentlyDeletePelanggan(delegate.getPelangganById(pelId)!!)
        assertTrue(delegate.getPelangganById(pelId)!!.isDeleted)
        assertEquals(
            SyncOperations.DELETE,
            db.pendingSyncDao().getByKey(SyncCollections.PELANGGAN, "pel_fk_1")?.operation
        )

        // Permanent delete without any transactions removes row completely
        val emptyCustId = delegate.insertPelanggan(Pelanggan(nama = "Tanpa Nota", syncId = "pel_empty_1")).toInt()
        delegate.permanentlyDeletePelanggan(delegate.getPelangganById(emptyCustId)!!)
        assertNull(delegate.getPelangganById(emptyCustId))
    }

    @Test
    fun transaksiDelegate_upgradesFullDpToLunasCapsCommissionAndEnsuresGeneralCustomer() = runBlocking {
        val delegate = TransaksiRepositoryDelegate(db) { mutationCount.incrementAndGet() }

        val general1 = delegate.ensureGeneralCustomer()
        val general2 = delegate.ensureGeneralCustomer()
        assertEquals(general1.id, general2.id)
        assertEquals("pelanggan_umum_tunai", general1.syncId)

        val kurirId = db.kurirDao().insert(
            Kurir(nama = "Kurir High", komisi_per_galon = 50_000.0, syncId = "kur_cap")
        ).toInt()

        val txId = delegate.recordTransaksi(
            tanggal = 1_700_000_000_000L,
            idPelanggan = general1.id,
            idKurir = kurirId,
            idProduk = null,
            jumlah = 2,
            hargaSatuan = 6_000.0,
            metodeBayar = "Bayar Sebagian (QRIS)",
            status = "Kasbon",
            uangMuka = 15_000L, // >= total 12.000 -> auto Lunas
            sisaKasbon = 0L
        ).toInt()

        val saved = db.transaksiDao().getDetailById(txId)!!.transaksi
        assertEquals("Lunas", saved.status)
        assertEquals("QRIS", saved.metode_bayar)
        assertEquals(12_000L, saved.uangMuka)
        assertEquals(0L, saved.sisaKasbon)
        // Commission capped at total_harga (12.000 instead of 100.000)
        assertEquals(12_000.0, saved.total_komisi, 0.001)
    }

    @Test
    fun accountDeletion_validatesUidAndFailsFastWithoutWipingLocalDataOnOfflineOrCloudError() = runBlocking {
        val prefs = context.getSharedPreferences("account_delete_test_prefs", Context.MODE_PRIVATE)
        val profileStore = DepotProfileStore(context)
        val pendingSupport = PendingSyncSupport(db, prefs)
        val membershipSync = DepotMembershipAndProfileSync(
            db = db,
            profileStore = profileStore,
            pendingSyncSupport = pendingSupport,
            isOnlineProvider = { true },
            activeUidProvider = { "owner_uid_1" },
            activeEmailProvider = { "owner@example.com" },
            activeDisplayNameProvider = { "Pemilik" },
            activeRoleProvider = { DepotRole.OWNER },
            onMirroredTierUpdated = {}
        )
        val deletionHelper = AccountDeletionHelper(membershipSync, pendingSupport)

        // 1. AccountDeletionHelper rejects blank or OFFLINE_LOCAL_UID
        val offlineEngine = RealtimeSyncEngine(
            context = context,
            db = db,
            firestoreProvider = { error("Cloud Firestore tidak boleh dipanggil saat offline/gagal") },
            profileStore = profileStore
        )

        db.pelangganDao().insert(Pelanggan(nama = "Pelanggan Aman", syncId = "pel_safe_1"))
        db.produkDao().insert(Produk(nama_produk = "Air RO", harga = 6_000.0, syncId = "prod_safe_1"))

        // 2. Cloud failure (firestoreProvider throws) fails fast WITHOUT wiping Room
        val cloudFailRes = offlineEngine.deleteCloudAccountAndLocalData("owner_uid_1")
        assertTrue(cloudFailRes.isFailure)
        assertEquals(1, db.pelangganDao().getAllOnce().size)
        assertEquals(1, db.produkDao().getAllOnce().size)

        // 3. Offline network fails fast with IllegalStateException("Offline") WITHOUT wiping Room
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        Shadows.shadowOf(cm).setDefaultNetworkActive(false)
        @Suppress("DEPRECATION")
        Shadows.shadowOf(cm).setActiveNetworkInfo(null)
        val offlineRes = offlineEngine.deleteCloudAccountAndLocalData("owner_uid_1")
        assertTrue(offlineRes.isFailure)
        assertEquals(1, db.pelangganDao().getAllOnce().size)

        // 4. OFFLINE_LOCAL_UID wipes local data cleanly without touching cloud Firestore
        val localWipeRes = offlineEngine.deleteCloudAccountAndLocalData(OfflineSessionManager.OFFLINE_LOCAL_UID)
        assertTrue(localWipeRes.isSuccess)
        assertTrue(db.pelangganDao().getAllOnce().isEmpty())
        assertTrue(db.produkDao().getAllOnce().isEmpty())
        offlineEngine.stop()

        // 5. Direct AccountDeletionHelper contract rejects blank and OFFLINE_LOCAL_UID before touching network
        val testApp = FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder()
                .setApplicationId("1:1234567890:android:abcdef123456")
                .setApiKey("test-api-key-not-real")
                .setProjectId("santoya-test-project")
                .build()
        )!!
        val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance(testApp)
        var blankRejected = false
        try {
            deletionHelper.deleteCloudAccountResources(
                firestore = firestore,
                uid = "   ",
                email = "a@b.com",
                depotId = "depot_1",
                role = DepotRole.OWNER
            )
        } catch (_: IllegalArgumentException) {
            blankRejected = true
        }
        assertTrue(blankRejected)

        var offlineUidRejected = false
        try {
            deletionHelper.deleteCloudAccountResources(
                firestore = firestore,
                uid = OfflineSessionManager.OFFLINE_LOCAL_UID,
                email = "",
                depotId = "",
                role = DepotRole.OWNER
            )
        } catch (_: IllegalArgumentException) {
            offlineUidRejected = true
        }
        assertTrue(offlineUidRejected)
    }

    @Test
    fun appCheckInitializer_persistsDebugTokenSynchronouslyFromLaunchIntent() {
        val app = FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder()
                .setApplicationId("1:1234567890:android:abcdef123456")
                .setApiKey("test-api-key-not-real")
                .setProjectId("santoya-test-project")
                .build()
        )
        assertNotNull(app)

        val token = "debug-token-test-12345"
        val intent = Intent().putExtra(AppCheckInitializer.DEBUG_TOKEN_EXTRA, token)
        val installed = AppCheckInitializer.configureAppCheck(context, intent)
        assertTrue(installed)

        val prefs = context.getSharedPreferences(
            "${AppCheckInitializer.DEBUG_STORE_PREFIX}${app!!.persistenceKey}",
            Context.MODE_PRIVATE
        )
        assertEquals(token, prefs.getString(AppCheckInitializer.DEBUG_SECRET_KEY, null))

        // Calling again with null intent succeeds without erasing the persisted debug token
        assertTrue(AppCheckInitializer.configureAppCheck(context, null))
        assertEquals(token, prefs.getString(AppCheckInitializer.DEBUG_SECRET_KEY, null))
    }
}
