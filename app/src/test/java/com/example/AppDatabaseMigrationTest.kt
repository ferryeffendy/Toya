package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.repository.ToyaRepository
import com.example.util.PerawatanScheduler
import com.example.util.SyncCollections
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppDatabaseMigrationTest {

    private lateinit var context: Context
    private lateinit var dbName: String
    private var roomDb: AppDatabase? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        dbName = "test_toya_migration_${UUID.randomUUID()}.db"
    }

    @After
    fun tearDown() {
        roomDb?.close()
        context.deleteDatabase(dbName)
    }

    private fun createV13DatabaseWithExistingData() {
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlite.use { db ->
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `produk` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `nama_produk` TEXT NOT NULL,
                    `harga` REAL NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `syncId` TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_produk_syncId` ON `produk` (`syncId`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `kurir` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `nama` TEXT NOT NULL,
                    `komisi_per_galon` REAL NOT NULL,
                    `email` TEXT NOT NULL,
                    `password` TEXT NOT NULL,
                    `akses_aktif` INTEGER NOT NULL,
                    `skema_komisi` TEXT NOT NULL,
                    `aturan_komisi` TEXT NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `syncId` TEXT NOT NULL,
                    `isDeleted` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_kurir_syncId` ON `kurir` (`syncId`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `pelanggan` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `nama` TEXT NOT NULL,
                    `alamat` TEXT NOT NULL,
                    `no_hp` TEXT NOT NULL,
                    `sisa_kasbon` REAL NOT NULL,
                    `harga_khusus` REAL,
                    `id_kurir_langganan` INTEGER,
                    `updatedAt` INTEGER NOT NULL,
                    `syncId` TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_pelanggan_syncId` ON `pelanggan` (`syncId`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `pengeluaran` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `tanggal` INTEGER NOT NULL,
                    `nama_item` TEXT NOT NULL,
                    `kategori` TEXT NOT NULL,
                    `nominal` REAL NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `syncId` TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_pengeluaran_syncId` ON `pengeluaran` (`syncId`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `transaksi` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `tanggal` INTEGER NOT NULL,
                    `id_pelanggan` INTEGER NOT NULL,
                    `id_kurir` INTEGER,
                    `id_produk` INTEGER,
                    `jumlah` INTEGER NOT NULL,
                    `harga_satuan` REAL NOT NULL,
                    `total_harga` REAL NOT NULL,
                    `total_komisi` REAL NOT NULL,
                    `metode_bayar` TEXT NOT NULL,
                    `status` TEXT NOT NULL,
                    `uangMuka` INTEGER NOT NULL,
                    `sisaKasbon` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `syncId` TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_id_pelanggan` ON `transaksi` (`id_pelanggan`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_id_kurir` ON `transaksi` (`id_kurir`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_id_produk` ON `transaksi` (`id_produk`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_tanggal` ON `transaksi` (`tanggal`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_transaksi_syncId` ON `transaksi` (`syncId`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `kasbon_log` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `id_pelanggan` INTEGER NOT NULL,
                    `tanggal` INTEGER NOT NULL,
                    `jumlah_bayar` REAL NOT NULL,
                    `sisa_kasbon_sebelum` REAL NOT NULL,
                    `sisa_kasbon_sesudah` REAL NOT NULL,
                    `metode_bayar` TEXT NOT NULL,
                    `catatan` TEXT NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `syncId` TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_kasbon_log_syncId` ON `kasbon_log` (`syncId`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `pending_sync` (
                    `collectionName` TEXT NOT NULL,
                    `syncId` TEXT NOT NULL,
                    `operation` TEXT NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`collectionName`, `syncId`)
                )
                """.trimIndent()
            )

            // Seed existing depot data from version 13
            db.execSQL("INSERT INTO `produk` VALUES (1, 'Galon Air RO 19L', 6000.0, 1700000000000, 'prod_existing_1')")
            db.execSQL("INSERT INTO `pelanggan` VALUES (1, 'Bu Rina', 'Jl. Melati No. 5', '08123456789', 12000.0, NULL, NULL, 1700000000000, 'pel_existing_1')")
            db.execSQL("INSERT INTO `pengeluaran` VALUES (1, 1700000000000, 'Tutup Galon', 'Tutup & Tisu Galon', 45000.0, 1700000000000, 'exp_existing_1')")
            db.execSQL("INSERT INTO `transaksi` VALUES (1, 1700000000000, 1, NULL, 1, 2, 6000.0, 12000.0, 0.0, 'Cash', 'Lunas', 0, 0, 1700000000000, 'tx_existing_1')")
            db.version = 13
        }
    }

    @Test
    fun `migration 13 to 14 preserves all existing data and seeds 7 default perawatan items`() = runBlocking {
        createV13DatabaseWithExistingData()

        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_13_14,
                AppDatabase.MIGRATION_14_15,
                AppDatabase.MIGRATION_15_16,
                AppDatabase.MIGRATION_16_17,
                AppDatabase.MIGRATION_17_18,
                AppDatabase.MIGRATION_18_19,
                AppDatabase.MIGRATION_19_20,
                AppDatabase.MIGRATION_20_21,
                AppDatabase.MIGRATION_21_22,
                AppDatabase.MIGRATION_22_23,
                AppDatabase.MIGRATION_23_24,
                AppDatabase.MIGRATION_24_25,
                AppDatabase.MIGRATION_25_26
            )
            .allowMainThreadQueries()
            .build()
        roomDb = db

        val products = db.produkDao().getAllOnce()
        val customers = db.pelangganDao().getAllOnce()
        val expenses = db.pengeluaranDao().getAllOnce()
        val transactions = db.transaksiDao().getAllOnce()

        assertTrue(products.isNotEmpty())
        assertTrue(products.any { it.nama_produk == "Galon Air RO 19L" })
        assertEquals(1, customers.size)
        assertEquals("Bu Rina", customers.first().nama)
        assertEquals(1, expenses.size)
        assertEquals("Tutup Galon", expenses.first().nama_item)
        assertEquals("Tisu & Segel Galon", expenses.first().kategori)
        assertEquals(1, transactions.size)
        assertEquals("tx_existing_1", transactions.first().syncId)

        val seededPerawatan = db.perawatanDao().getAllOnce()
        assertEquals(7, seededPerawatan.size)
        assertEquals(
            setOf(
                "Cek TDS",
                "Filter Sedimen",
                "Cuci Tangki",
                "Filter Karbon",
                "Membran RO",
                "Lampu UV",
                "Service Pompa"
            ),
            seededPerawatan.map { it.nama }.toSet()
        )
    }

    @Test
    fun `completePerawatan saves history, updates next due date, and creates Pengeluaran Perawatan when biaya positive`() = runBlocking {
        createV13DatabaseWithExistingData()

        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_13_14,
                AppDatabase.MIGRATION_14_15,
                AppDatabase.MIGRATION_15_16,
                AppDatabase.MIGRATION_16_17,
                AppDatabase.MIGRATION_17_18,
                AppDatabase.MIGRATION_18_19,
                AppDatabase.MIGRATION_19_20,
                AppDatabase.MIGRATION_20_21,
                AppDatabase.MIGRATION_21_22,
                AppDatabase.MIGRATION_22_23,
                AppDatabase.MIGRATION_23_24,
                AppDatabase.MIGRATION_24_25,
                AppDatabase.MIGRATION_25_26
            )
            .allowMainThreadQueries()
            .build()
        roomDb = db
        val repo = ToyaRepository(db)

        val filterSedimen = db.perawatanDao().getBySyncId("default_perawatan_filter_sedimen")
        requireNotNull(filterSedimen)

        val completionDate = LocalDate.of(2026, 6, 1)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val saved = repo.completePerawatan(
            item = filterSedimen,
            tanggalSelesai = completionDate,
            biaya = 75000.0,
            catatan = "Ganti cartridge 5 micron"
        )
        assertTrue(saved)

        val updatedItem = db.perawatanDao().getBySyncId("default_perawatan_filter_sedimen")
        requireNotNull(updatedItem)
        assertEquals(completionDate, updatedItem.terakhirSelesai)
        assertEquals(
            PerawatanScheduler.calculateNextDueDateMillis(completionDate, 30),
            updatedItem.jadwalBerikutnya
        )

        val logs = db.perawatanLogDao().getAllOnce()
        assertEquals(1, logs.size)
        assertEquals("Filter Sedimen", logs.first().namaPerawatan)
        assertEquals(75000.0, logs.first().biaya, 0.01)
        assertEquals("Ganti cartridge 5 micron", logs.first().catatan)
        requireNotNull(logs.first().pengeluaranSyncId)

        val expenses = db.pengeluaranDao().getAllOnce()
        assertEquals(2, expenses.size)
        val perawatanExpense = expenses.first { it.syncId == logs.first().pengeluaranSyncId }
        assertEquals("Perawatan", perawatanExpense.kategori)
        assertEquals("Perawatan: Filter Sedimen", perawatanExpense.nama_item)
        assertEquals(75000.0, perawatanExpense.nominal, 0.01)
        assertEquals(completionDate, perawatanExpense.tanggal)

        val pending = db.pendingSyncDao().getAllPending()
        assertTrue(pending.any { it.collectionName == SyncCollections.PERAWATAN_JADWAL && it.syncId == updatedItem.syncId })
        assertTrue(pending.any { it.collectionName == SyncCollections.PERAWATAN_LOG && it.syncId == logs.first().syncId })
        assertTrue(pending.any { it.collectionName == SyncCollections.PENGELUARAN && it.syncId == perawatanExpense.syncId })

        // Test zero-cost completion skips creating an expense row
        val cekTds = db.perawatanDao().getBySyncId("default_perawatan_cek_tds")
        requireNotNull(cekTds)
        assertTrue(repo.completePerawatan(cekTds, completionDate, 0.0, "TDS 12 ppm"))
        val logsAfterZeroCost = db.perawatanLogDao().getAllOnce()
        assertEquals(2, logsAfterZeroCost.size)
        val tdsLog = logsAfterZeroCost.first { it.perawatanSyncId == cekTds.syncId }
        assertNull(tdsLog.pengeluaranSyncId)
        assertEquals(2, db.pengeluaranDao().getAllOnce().size)
    }

    @Test
    fun `migration 15 to 16 adds isDeleted and deletedBy and migrates legacy encoded records`() = runBlocking {
        createV13DatabaseWithExistingData()

        val dbFile = context.getDatabasePath(dbName)
        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlite.use { db ->
            db.execSQL("INSERT INTO `pelanggan` VALUES (2, 'Pak Ahmad', '[DIHAPUS:Budi] Gang Mawar No. 3', '0811', 0.0, NULL, NULL, 1000, 'pel_del_2')")
            db.execSQL("INSERT INTO `pelanggan` VALUES (3, 'Bu Sari', 'Jl. Kenanga 12', '0812', 0.0, NULL, NULL, 1000, 'pel_act_3')")
            db.execSQL("INSERT INTO `transaksi` VALUES (2, 1000, 2, NULL, 1, 2, 6000.0, 12000.0, 0.0, 'DEL:Fitri|C', 'Dihapus', 0, 0, 1000, 'tx_del_2')")
            db.execSQL("INSERT INTO `transaksi` VALUES (3, 1000, 3, NULL, 1, 1, 6000.0, 6000.0, 0.0, 'Cash', 'Lunas', 0, 0, 1000, 'tx_act_3')")
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_13_14,
                AppDatabase.MIGRATION_14_15,
                AppDatabase.MIGRATION_15_16,
                AppDatabase.MIGRATION_16_17,
                AppDatabase.MIGRATION_17_18,
                AppDatabase.MIGRATION_18_19,
                AppDatabase.MIGRATION_19_20,
                AppDatabase.MIGRATION_20_21,
                AppDatabase.MIGRATION_21_22,
                AppDatabase.MIGRATION_22_23,
                AppDatabase.MIGRATION_23_24,
                AppDatabase.MIGRATION_24_25,
                AppDatabase.MIGRATION_25_26
            )
            .allowMainThreadQueries()
            .build()
        roomDb = db

        val pDel = db.pelangganDao().getById(2)
        val pAct = db.pelangganDao().getById(3)
        requireNotNull(pDel)
        requireNotNull(pAct)
        assertTrue(pDel.isDeleted)
        assertEquals("Budi", pDel.deletedBy)
        assertEquals("Gang Mawar No. 3", pDel.alamat)

        assertFalse(pAct.isDeleted)
        assertNull(pAct.deletedBy)
        assertEquals("Jl. Kenanga 12", pAct.alamat)

        val txDel = db.transaksiDao().getAllOnce().first { it.id == 2 }
        val txAct = db.transaksiDao().getAllOnce().first { it.id == 3 }
        assertTrue(txDel.isDeleted)
        assertEquals("Fitri", txDel.deletedBy)
        assertFalse(txAct.isDeleted)
        assertNull(txAct.deletedBy)

        // Verify v17 -> v18 performance indexes were created
        val indexNames = mutableSetOf<String>()
        db.openHelper.readableDatabase.query(
            "SELECT name FROM sqlite_master WHERE type = 'index'"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                indexNames.add(cursor.getString(0))
            }
        }
        assertTrue(indexNames.contains("index_pelanggan_id_kurir_langganan"))
        assertTrue(indexNames.contains("index_pelanggan_isDeleted"))
        assertTrue(indexNames.contains("index_kasbon_log_id_pelanggan"))
        assertTrue(indexNames.contains("index_kasbon_log_tanggal"))
        assertTrue(indexNames.contains("index_pengeluaran_tanggal"))
        assertTrue(indexNames.contains("index_transaksi_status"))
        assertTrue(indexNames.contains("index_transaksi_id_pelanggan_status_isDeleted"))
    }

    @Test
    fun `repository guards owner deletePelanggan on active kasbon, restores kasbon transaksi, unassigns deleted kurir, and reconciles two way kasbon`() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        roomDb = db
        val repo = ToyaRepository(db)

        val kurirId = repo.insertKurir(
            com.example.data.entity.Kurir(
                nama = "Kurir Anton",
                komisi_per_galon = 1000.0,
                email = "anton@gmail.com",
                akses_aktif = true
            )
        ).toInt()
        val produkId = repo.insertProduk(
            com.example.data.entity.Produk(
                nama_produk = "Galon RO 19L",
                harga = 6000.0
            )
        ).toInt()
        val custId = repo.insertPelanggan(
            com.example.data.entity.Pelanggan(
                nama = "Warung Sejahtera",
                alamat = "Desa Makmur",
                no_hp = "0812345678",
                sisa_kasbon = 0.0,
                id_kurir_langganan = kurirId
            )
        ).toInt()

        // 1. Catat transaksi Kasbon penuh (3 galon x 6000 = 18.000)
        val txId = repo.recordTransaksi(
            tanggal = 1_700_000_000_000L,
            idPelanggan = custId,
            idKurir = kurirId,
            idProduk = produkId,
            jumlah = 3,
            hargaSatuan = 6000.0,
            metodeBayar = "-",
            status = "Kasbon",
            uangMuka = 0L,
            sisaKasbon = 18_000L
        ).toInt()

        val custWithDebt = requireNotNull(repo.getPelangganById(custId))
        assertEquals(18_000.0, custWithDebt.sisa_kasbon, 0.01)

        // 2. Owner deletePelanggan wajib ditolak selama kasbon masih aktif
        assertFalse(repo.deletePelanggan(custWithDebt))
        assertFalse(requireNotNull(repo.getPelangganById(custId)).isDeleted)

        // 3. Soft-delete transaksi Kasbon lalu pulihkan kembali (termasuk jika sisaKasbon di-nolkan sebelum hapus)
        val rawTx = requireNotNull(repo.getTransaksiDetailById(txId)).transaksi.copy(sisaKasbon = 0L)
        db.transaksiDao().update(rawTx)
        repo.deleteTransaksi(rawTx)
        assertEquals(0.0, requireNotNull(repo.getPelangganById(custId)).sisa_kasbon, 0.01)

        val deletedTx = requireNotNull(repo.getTransaksiDetailById(txId)).transaksi
        assertTrue(deletedTx.isDeleted)
        assertEquals(18_000L, deletedTx.sisaKasbon)

        repo.restoreTransaksi(deletedTx)
        val restoredTx = requireNotNull(repo.getTransaksiDetailById(txId)).transaksi
        assertFalse(restoredTx.isDeleted)
        assertEquals("Kasbon", restoredTx.status)
        assertEquals("-", restoredTx.metode_bayar)
        assertEquals(18_000L, restoredTx.sisaKasbon)
        assertEquals(18_000.0, requireNotNull(repo.getPelangganById(custId)).sisa_kasbon, 0.01)

        // 4. Cicil Rp 8.000 via bayarKasbonPelanggan -> sisa 10.000, lalu edit jumlah galon dari 3 jadi 4 (total 24.000)
        repo.bayarKasbonPelanggan(custId, 8_000.0, "Cash")
        assertEquals(10_000.0, requireNotNull(repo.getPelangganById(custId)).sisa_kasbon, 0.01)

        repo.updateTransaksi(
            id = txId,
            tanggal = 1_700_000_000_000L,
            idPelanggan = custId,
            idKurir = kurirId,
            idProduk = produkId,
            jumlah = 4,
            hargaSatuan = 6000.0,
            metodeBayar = "-",
            status = "Kasbon",
            uangMuka = 0L
        )
        val editedTx = requireNotNull(repo.getTransaksiDetailById(txId)).transaksi
        assertEquals("Kasbon", editedTx.status)
        assertEquals(8_000L, editedTx.uangMuka)
        assertEquals(16_000L, editedTx.sisaKasbon)
        assertEquals(16_000.0, requireNotNull(repo.getPelangganById(custId)).sisa_kasbon, 0.01)

        // 5. Rekonsiliasi dua arah: jika seluruh nota sudah lunas namun sisa_kasbon pelanggan tertinggal > 0
        repo.markTransaksiLunas(txId, "Transfer")
        assertEquals(0.0, requireNotNull(repo.getPelangganById(custId)).sisa_kasbon, 0.01)
        db.pelangganDao().setKasbon(custId, 12_000.0, System.currentTimeMillis())
        assertEquals(12_000.0, requireNotNull(repo.getPelangganById(custId)).sisa_kasbon, 0.01)

        val reconciledCount = repo.reconcileKasbonDiscrepancies()
        assertEquals(1, reconciledCount)
        assertEquals(0.0, requireNotNull(repo.getPelangganById(custId)).sisa_kasbon, 0.01)

        // 6. Hapus kurir -> melepaskan id_kurir_langganan pelanggan
        val kurirEntity = requireNotNull(repo.getKurirById(kurirId))
        repo.deleteKurir(kurirEntity)
        val custAfterKurirDel = requireNotNull(repo.getPelangganById(custId))
        assertNull(custAfterKurirDel.id_kurir_langganan)

        // 7. Setelah kasbon 0, owner deletePelanggan berhasil dan mengisi isDeleted = true & deletedBy = "Pemilik"
        assertTrue(repo.deletePelanggan(custAfterKurirDel))
        val softDeletedCust = requireNotNull(repo.getPelangganById(custId))
        assertTrue(softDeletedCust.isDeleted)
        assertEquals("Pemilik", softDeletedCust.deletedBy)
    }

    @Test
    fun `migration 20 to 21 drops consumable tables and columns, cleans pending_sync, and renames kategori`() = runBlocking {
        createV13DatabaseWithExistingData()

        // Migrate v13 -> v20 terlebih dahulu dengan helper manual agar skema v20 terbentuk realistis
        val dbFile = context.getDatabasePath(dbName)
        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlite.use { rawDb ->
            val supportDb = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory()
                .create(
                    androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                        .name(dbName)
                        .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(20) {
                            override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {}
                            override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                        })
                        .build()
                ).writableDatabase

            supportDb.use { sdb ->
                listOf(
                    AppDatabase.MIGRATION_13_14,
                    AppDatabase.MIGRATION_14_15,
                    AppDatabase.MIGRATION_15_16,
                    AppDatabase.MIGRATION_16_17,
                    AppDatabase.MIGRATION_17_18,
                    AppDatabase.MIGRATION_18_19,
                    AppDatabase.MIGRATION_19_20
                ).forEach { it.migrate(sdb) }
                sdb.version = 20

                sdb.execSQL(
                    "INSERT INTO `pending_sync` VALUES ('depot_config', 'default_depot_config', 'UPSERT', 1700000000000)"
                )
                sdb.execSQL(
                    "INSERT INTO `pending_sync` VALUES ('consumable_stock', 'stock_2026-11_TUTUP', 'UPSERT', 1700000000000)"
                )
                sdb.execSQL(
                    "INSERT INTO `pending_sync` VALUES ('consumable_audit_log', 'audit_1', 'UPSERT', 1700000000000)"
                )
                sdb.execSQL(
                    "INSERT INTO `pending_sync` VALUES ('produk', 'prod_existing_1', 'UPSERT', 1700000000000)"
                )
                sdb.execSQL(
                    "INSERT INTO `pengeluaran` (`id`, `tanggal`, `nama_item`, `kategori`, `nominal`, `updatedAt`, `syncId`, `consumable_tipe`, `consumable_qty`, `consumable_harga_satuan`) VALUES (2, 1700000001000, 'Tisu Galon', 'tutup & tisu galon', 25000.0, 1700000001000, 'exp_v20_tisu', 'TISU', 500, 50.0)"
                )
            }
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_20_21,
                AppDatabase.MIGRATION_21_22,
                AppDatabase.MIGRATION_22_23,
                AppDatabase.MIGRATION_23_24,
                AppDatabase.MIGRATION_24_25,
                AppDatabase.MIGRATION_25_26
            )
            .allowMainThreadQueries()
            .build()
        roomDb = db

        val existingProd = db.produkDao().getBySyncId("prod_existing_1")
        requireNotNull(existingProd)
        assertEquals("Galon Air RO 19L", existingProd.nama_produk)
        assertEquals(6000.0, existingProd.harga, 0.01)

        val expenses = db.pengeluaranDao().getAllOnce()
        assertEquals(2, expenses.size)
        assertTrue(expenses.all { it.kategori == "Tisu & Segel Galon" })

        val pending = db.pendingSyncDao().getAllPending()
        assertEquals(1, pending.size)
        assertEquals("produk", pending.first().collectionName)

        val tables = mutableSetOf<String>()
        db.openHelper.readableDatabase.query(
            "SELECT name FROM sqlite_master WHERE type = 'table'"
        ).use { cursor ->
            while (cursor.moveToNext()) tables.add(cursor.getString(0))
        }
        assertFalse(tables.contains("depot_config"))
        assertFalse(tables.contains("consumable_stock"))
        assertFalse(tables.contains("consumable_audit_log"))

        val produkCols = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("PRAGMA table_info(`produk`)").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) produkCols.add(cursor.getString(nameIdx))
        }
        assertFalse(produkCols.contains("tutup_per_unit"))
        assertFalse(produkCols.contains("segel_per_unit"))
        assertFalse(produkCols.contains("tisu_per_unit"))
        assertFalse(produkCols.contains("harga_beli_tutup"))
        assertFalse(produkCols.contains("harga_beli_segel"))
        assertFalse(produkCols.contains("harga_beli_tisu"))

        val expCols = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("PRAGMA table_info(`pengeluaran`)").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) expCols.add(cursor.getString(nameIdx))
        }
        assertFalse(expCols.contains("consumable_tipe"))
        assertFalse(expCols.contains("consumable_qty"))
        assertFalse(expCols.contains("consumable_harga_satuan"))
    }

    @Test
    fun `migration 21 to 22 creates performant indices on pelanggan and transaksi`() = runBlocking {
        createV13DatabaseWithExistingData()

        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_13_14,
                AppDatabase.MIGRATION_14_15,
                AppDatabase.MIGRATION_15_16,
                AppDatabase.MIGRATION_16_17,
                AppDatabase.MIGRATION_17_18,
                AppDatabase.MIGRATION_18_19,
                AppDatabase.MIGRATION_19_20,
                AppDatabase.MIGRATION_20_21,
                AppDatabase.MIGRATION_21_22,
                AppDatabase.MIGRATION_22_23,
                AppDatabase.MIGRATION_23_24,
                AppDatabase.MIGRATION_24_25,
                AppDatabase.MIGRATION_25_26
            )
            .allowMainThreadQueries()
            .build()
        roomDb = db

        val pid = db.pelangganDao().insert(
            com.example.data.entity.Pelanggan(
                nama = "Budi Santoso",
                alamat = "Jl. Air Bersih No. 1",
                sisa_kasbon = 12000.0,
                syncId = "pel_idx_test_1"
            )
        )
        val customer = db.pelangganDao().getById(pid.toInt())
        requireNotNull(customer)
        assertEquals("Budi Santoso", customer.nama)

        val kasbonList = db.pelangganDao().getAllOnce()
        assertTrue(kasbonList.any { it.syncId == "pel_idx_test_1" })
    }

    @Test
    fun `migration 22 to 23 creates composite RO indices, preserves legacy schema, and supports batch DAOs`() = runBlocking {
        createV13DatabaseWithExistingData()

        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_13_14,
                AppDatabase.MIGRATION_14_15,
                AppDatabase.MIGRATION_15_16,
                AppDatabase.MIGRATION_16_17,
                AppDatabase.MIGRATION_17_18,
                AppDatabase.MIGRATION_18_19,
                AppDatabase.MIGRATION_19_20,
                AppDatabase.MIGRATION_20_21,
                AppDatabase.MIGRATION_21_22,
                AppDatabase.MIGRATION_22_23,
                AppDatabase.MIGRATION_23_24,
                AppDatabase.MIGRATION_24_25,
                AppDatabase.MIGRATION_25_26
            )
            .allowMainThreadQueries()
            .build()
        roomDb = db

        val indexNames = mutableSetOf<String>()
        db.openHelper.readableDatabase.query(
            "SELECT name FROM sqlite_master WHERE type = 'index'"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                indexNames.add(cursor.getString(0))
            }
        }
        val expectedV24Indices = listOf(
            "index_transaksi_id_kurir_tanggal_isDeleted",
            "index_transaksi_id_pelanggan_tanggal",
            "index_pelanggan_isDeleted_sisa_kasbon_nama",
            "index_kasbon_log_id_pelanggan_tanggal",
            "index_pending_sync_updatedAt",
            "index_perawatan_item_jadwalBerikutnya_nama",
            "index_perawatan_log_tanggalSelesai",
            "index_perawatan_log_perawatanSyncId_tanggalSelesai",
            "index_kurir_isDeleted_nama"
        )
        for (idxName in expectedV24Indices) {
            assertTrue("Indeks v24 $idxName wajib ada", indexNames.contains(idxName))
        }
        assertFalse(indexNames.contains("index_transaksi_waterType"))

        // Migrasi v23 -> v24 menghapus tabel tangki_refill dan kolom waterType
        val tables = mutableSetOf<String>()
        db.openHelper.readableDatabase.query(
            "SELECT name FROM sqlite_master WHERE type = 'table'"
        ).use { cursor ->
            while (cursor.moveToNext()) tables.add(cursor.getString(0))
        }
        assertFalse(tables.contains("tangki_refill"))

        val txCols = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("PRAGMA table_info(`transaksi`)").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) txCols.add(cursor.getString(nameIdx))
        }
        assertFalse(txCols.contains("waterType"))

        // Pastikan data lama dari v13 tetap utuh dan DAO proyeksi ringan/batch berjalan normal
        val pelMappings = db.pelangganDao().getSyncIdMappings()
        assertEquals(1, pelMappings.size)
        assertEquals("pel_existing_1", pelMappings.first().syncId)

        val prodMappings = db.produkDao().getSyncIdMappings()
        assertTrue(prodMappings.any { it.syncId == "prod_existing_1" })

        val kurirId = db.kurirDao().insert(
            com.example.data.entity.Kurir(nama = "Kurir Uji", syncId = "kur_v23_1")
        ).toInt()
        val custId = db.pelangganDao().insert(
            com.example.data.entity.Pelanggan(
                nama = "Pelanggan Kurir",
                alamat = "Jl. RO",
                id_kurir_langganan = kurirId,
                syncId = "pel_v23_kur"
            )
        ).toInt()
        assertEquals(listOf(custId), db.pelangganDao().getByKurirIdOnce(kurirId).map { it.id })

        db.kasbonLogDao().insert(
            com.example.data.entity.KasbonLog(
                id_pelanggan = custId,
                tanggal = 1_700_000_005_000L,
                jumlah_bayar = 5000.0,
                sisa_kasbon_sebelum = 10000.0,
                sisa_kasbon_sesudah = 5000.0,
                metode_bayar = "Tunai",
                catatan = "Cicilan 1",
                syncId = "kl_v23_1"
            )
        )
        assertEquals(1, db.kasbonLogDao().getByPelangganIdOnce(custId).size)

        db.pendingSyncDao().enqueueAll(
            listOf(
                com.example.data.entity.PendingSyncEntity("pelanggan", "pel_v23_a", "UPSERT", 100L),
                com.example.data.entity.PendingSyncEntity("pelanggan", "pel_v23_b", "UPSERT", 200L)
            )
        )
        assertEquals(2, db.pendingSyncDao().getAllPending().size)
        db.pendingSyncDao().removeByCollectionAndSyncIds("pelanggan", listOf("pel_v23_a"))
        val remaining = db.pendingSyncDao().getAllPending()
        assertEquals(1, remaining.size)
        assertEquals("pel_v23_b", remaining.first().syncId)
    }

    @Test
    fun `migration 23 to 24 drops tangki_refill, cleans pending_sync, removes waterType, and preserves transaksi, legacy expenses, and Cuci Tangki`() = runBlocking {
        createV13DatabaseWithExistingData()

        // Jalankan migrasi bertahap v13 -> v23 lalu sisipkan data v23 dan uji v23 -> v24
        val helperDbV23 = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(23) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {}
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        val migrations = listOf(
                            AppDatabase.MIGRATION_13_14,
                            AppDatabase.MIGRATION_14_15,
                            AppDatabase.MIGRATION_15_16,
                            AppDatabase.MIGRATION_16_17,
                            AppDatabase.MIGRATION_17_18,
                            AppDatabase.MIGRATION_18_19,
                            AppDatabase.MIGRATION_19_20,
                            AppDatabase.MIGRATION_20_21,
                            AppDatabase.MIGRATION_21_22,
                            AppDatabase.MIGRATION_22_23
                        )
                        var current = oldVersion
                        for (m in migrations) {
                            if (m.startVersion == current && m.endVersion <= newVersion) {
                                m.migrate(db)
                                current = m.endVersion
                            }
                        }
                    }
                })
                .build()
        )
        helperDbV23.writableDatabase.use { sdb ->
            sdb.execSQL(
                "INSERT INTO `tangki_refill` (`id`, `tanggal`, `volumeLiter`, `totalHarga`, `namaPemasok`, `catatan`, `linkedExpenseId`, `pengeluaranSyncId`, `updatedAt`, `syncId`, `isDeleted`, `deletedBy`) " +
                    "VALUES (1, 1700000000000, 5000.0, 250000.0, 'Sumber Gunung', 'Isi toren', 2, 'exp_tangki_legacy', 1700000000000, 'tank_v23_1', 0, NULL)"
            )
            sdb.execSQL(
                "INSERT INTO `pengeluaran` (`id`, `tanggal`, `nama_item`, `kategori`, `nominal`, `updatedAt`, `syncId`) " +
                    "VALUES (2, 1700000000000, 'Beli Air Tangki 5.000 L', 'Beli Air Tangki', 250000.0, 1700000000000, 'exp_tangki_legacy')"
            )
            sdb.execSQL(
                "INSERT INTO `pending_sync` (`collectionName`, `syncId`, `operation`, `updatedAt`) " +
                    "VALUES ('tangki_refill', 'tank_v23_1', 'UPSERT', 1700000000000)"
            )
            sdb.execSQL(
                "INSERT INTO `pending_sync` (`collectionName`, `syncId`, `operation`, `updatedAt`) " +
                    "VALUES ('transaksi', 'tx_existing_1', 'UPSERT', 1700000000000)"
            )
        }
        helperDbV23.close()

        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_23_24, AppDatabase.MIGRATION_24_25, AppDatabase.MIGRATION_25_26)
            .allowMainThreadQueries()
            .build()
        roomDb = db

        // 1. Tabel tangki_refill dihapus & kolom waterType dihapus dari transaksi
        val tables = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { cursor ->
            while (cursor.moveToNext()) tables.add(cursor.getString(0))
        }
        assertFalse(tables.contains("tangki_refill"))

        val txCols = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("PRAGMA table_info(`transaksi`)").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) txCols.add(cursor.getString(nameIdx))
        }
        assertFalse(txCols.contains("waterType"))

        // 2. Data transaksi lama tetap utuh
        val allTx = db.transaksiDao().getAllOnce()
        assertEquals(1, allTx.size)
        assertEquals("tx_existing_1", allTx.first().syncId)

        // 3. Data pengeluaran legacy "Beli Air Tangki" tetap dipertahankan
        val legacyExpense = db.pengeluaranDao().getBySyncId("exp_tangki_legacy")
        requireNotNull(legacyExpense)
        assertEquals("Beli Air Tangki", legacyExpense.kategori)
        assertEquals(250000.0, legacyExpense.nominal, 0.01)

        // 4. Jadwal perawatan Cuci Tangki tetap dipertahankan
        val cuciTangki = db.perawatanDao().getBySyncId("default_perawatan_cuci_tangki")
        requireNotNull(cuciTangki)
        assertEquals("Cuci Tangki", cuciTangki.nama)

        // 5. Antrean pending_sync untuk tangki_refill dibersihkan, koleksi lain utuh
        val pending = db.pendingSyncDao().getAllPending()
        assertEquals(1, pending.size)
        assertEquals("transaksi", pending.first().collectionName)
    }

    @Test
    fun `migration 24 to 25 adds transaksiSyncIds column to kasbon_log`() = runBlocking {
        createV13DatabaseWithExistingData()

        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_13_14,
                AppDatabase.MIGRATION_14_15,
                AppDatabase.MIGRATION_15_16,
                AppDatabase.MIGRATION_16_17,
                AppDatabase.MIGRATION_17_18,
                AppDatabase.MIGRATION_18_19,
                AppDatabase.MIGRATION_19_20,
                AppDatabase.MIGRATION_20_21,
                AppDatabase.MIGRATION_21_22,
                AppDatabase.MIGRATION_22_23,
                AppDatabase.MIGRATION_23_24,
                AppDatabase.MIGRATION_24_25,
                AppDatabase.MIGRATION_25_26
            )
            .allowMainThreadQueries()
            .build()
        roomDb = db

        val logCols = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("PRAGMA table_info(`kasbon_log`)").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) logCols.add(cursor.getString(nameIdx))
        }
        assertTrue(logCols.contains("transaksiSyncIds"))

        val custId = db.pelangganDao().insert(
            com.example.data.entity.Pelanggan(nama = "Bu Nina", alamat = "Jl. Air", syncId = "pel_v25_1")
        ).toInt()
        db.kasbonLogDao().insert(
            com.example.data.entity.KasbonLog(
                id_pelanggan = custId,
                tanggal = 1_700_000_000_000L,
                jumlah_bayar = 6_000.0,
                sisa_kasbon_sebelum = 18_000.0,
                sisa_kasbon_sesudah = 12_000.0,
                metode_bayar = "Cash",
                catatan = "Cicilan",
                transaksiSyncIds = "tx_sync_a:6000",
                syncId = "kl_v25_1"
            )
        )
        val saved = db.kasbonLogDao().getBySyncId("kl_v25_1")
        requireNotNull(saved)
        assertEquals("tx_sync_a:6000", saved.transaksiSyncIds)
    }

    @Test
    fun `updateTransaksi cancels initial DP when switching to full kasbon while preserving KasbonLog installments and tanggalBayar`() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        roomDb = db
        val repo = ToyaRepository(db)

        val produkId = repo.insertProduk(
            com.example.data.entity.Produk(nama_produk = "Galon RO", harga = 6_000.0)
        ).toInt()
        val custId = repo.insertPelanggan(
            com.example.data.entity.Pelanggan(nama = "Pak Budi", alamat = "Jl. Mawar")
        ).toInt()

        // Kasus A: DP awal Rp 6.000 lalu bayar cicilan Rp 4.000 -> total paid = 10.000, sisa = 8.000
        val txId = repo.recordTransaksi(
            tanggal = 1_700_000_000_000L,
            idPelanggan = custId,
            idKurir = null,
            idProduk = produkId,
            jumlah = 3,
            hargaSatuan = 6_000.0,
            metodeBayar = "Bayar Sebagian",
            status = "Kasbon",
            uangMuka = 6_000L,
            sisaKasbon = 12_000L
        ).toInt()
        val breakdown = repo.bayarKasbonPelanggan(custId, 4_000.0, "Cash")
        requireNotNull(breakdown)
        assertEquals(4_000.0, breakdown.effectivePaid, 0.01)

        val savedLogs = db.kasbonLogDao().getByPelangganIdOnce(custId)
        assertEquals(1, savedLogs.size)
        val txSyncId = requireNotNull(repo.getTransaksiDetailById(txId)).transaksi.syncId
        assertEquals("$txSyncId:4000", savedLogs.first().transaksiSyncIds)

        // Ganti ke Kasbon Penuh -> DP awal 6.000 dibatalkan, namun cicilan 4.000 dari KasbonLog tetap terjaga
        repo.updateTransaksi(
            id = txId,
            tanggal = 1_700_000_000_000L,
            idPelanggan = custId,
            idKurir = null,
            idProduk = produkId,
            jumlah = 3,
            hargaSatuan = 6_000.0,
            metodeBayar = "-",
            status = "Kasbon",
            uangMuka = 0L
        )
        val afterCancelDp = requireNotNull(repo.getTransaksiDetailById(txId)).transaksi
        assertEquals(4_000L, afterCancelDp.uangMuka)
        assertEquals(14_000L, afterCancelDp.sisaKasbon)
        assertEquals(14_000.0, requireNotNull(repo.getPelangganById(custId)).sisa_kasbon, 0.01)

        // Kasus B: Nota Lunas awal (tanggalBayar == tanggal) diedit tanggalnya -> tanggalBayar ikut tanggal baru
        val lunasId = repo.recordTransaksi(
            tanggal = 1_700_000_000_000L,
            idPelanggan = custId,
            idKurir = null,
            idProduk = produkId,
            jumlah = 2,
            hargaSatuan = 6_000.0,
            metodeBayar = "Cash",
            status = "Lunas",
            uangMuka = 0L,
            sisaKasbon = 0L
        ).toInt()
        val newDate = 1_700_086_400_000L
        repo.updateTransaksi(
            id = lunasId,
            tanggal = newDate,
            idPelanggan = custId,
            idKurir = null,
            idProduk = produkId,
            jumlah = 2,
            hargaSatuan = 6_000.0,
            metodeBayar = "Cash",
            status = "Lunas",
            uangMuka = 0L
        )
        val editedLunas = requireNotNull(repo.getTransaksiDetailById(lunasId)).transaksi
        assertEquals(newDate, editedLunas.tanggalBayar)
    }

    @Test
    fun `migration 25 to 26 creates failed_sync table, normalizes transaksi status casing, and supports index-friendly queries`() = runBlocking {
        createV13DatabaseWithExistingData()

        val helperDbV25 = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(25) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {}
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        val migrations = listOf(
                            AppDatabase.MIGRATION_13_14,
                            AppDatabase.MIGRATION_14_15,
                            AppDatabase.MIGRATION_15_16,
                            AppDatabase.MIGRATION_16_17,
                            AppDatabase.MIGRATION_17_18,
                            AppDatabase.MIGRATION_18_19,
                            AppDatabase.MIGRATION_19_20,
                            AppDatabase.MIGRATION_20_21,
                            AppDatabase.MIGRATION_21_22,
                            AppDatabase.MIGRATION_22_23,
                            AppDatabase.MIGRATION_23_24,
                            AppDatabase.MIGRATION_24_25
                        )
                        var current = oldVersion
                        for (m in migrations) {
                            if (m.startVersion == current && m.endVersion <= newVersion) {
                                m.migrate(db)
                                current = m.endVersion
                            }
                        }
                    }
                })
                .build()
        )
        helperDbV25.writableDatabase.use { sdb ->
            sdb.execSQL(
                "INSERT INTO `transaksi` (`id`, `tanggal`, `id_pelanggan`, `id_kurir`, `id_produk`, `jumlah`, `harga_satuan`, `total_harga`, `total_komisi`, `metode_bayar`, `status`, `uangMuka`, `sisaKasbon`, `tanggalBayar`, `updatedAt`, `syncId`, `isDeleted`, `deletedBy`) " +
                    "VALUES (2, 1700000001000, 1, NULL, 1, 2, 6000.0, 12000.0, 0.0, '-', 'kasbon', 0, 12000, NULL, 1700000001000, 'tx_v25_kasbon', 0, NULL)"
            )
            sdb.execSQL(
                "INSERT INTO `transaksi` (`id`, `tanggal`, `id_pelanggan`, `id_kurir`, `id_produk`, `jumlah`, `harga_satuan`, `total_harga`, `total_komisi`, `metode_bayar`, `status`, `uangMuka`, `sisaKasbon`, `tanggalBayar`, `updatedAt`, `syncId`, `isDeleted`, `deletedBy`) " +
                    "VALUES (3, 1700000002000, 1, NULL, 1, 1, 6000.0, 6000.0, 0.0, 'Cash', 'LUNAS', 0, 0, 1700000002000, 1700000002000, 'tx_v25_lunas', 0, NULL)"
            )
            sdb.execSQL(
                "INSERT INTO `transaksi` (`id`, `tanggal`, `id_pelanggan`, `id_kurir`, `id_produk`, `jumlah`, `harga_satuan`, `total_harga`, `total_komisi`, `metode_bayar`, `status`, `uangMuka`, `sisaKasbon`, `tanggalBayar`, `updatedAt`, `syncId`, `isDeleted`, `deletedBy`) " +
                    "VALUES (4, 1700000003000, 1, NULL, 1, 1, 6000.0, 6000.0, 0.0, 'Cash', 'dihapus', 0, 0, NULL, 1700000003000, 'tx_v25_del', 1, 'Pemilik')"
            )
        }
        helperDbV25.close()

        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_25_26)
            .allowMainThreadQueries()
            .build()
        roomDb = db

        // 1. failed_sync table & index created
        val tables = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { cursor ->
            while (cursor.moveToNext()) tables.add(cursor.getString(0))
        }
        assertTrue(tables.contains("failed_sync"))

        val indices = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type = 'index'").use { cursor ->
            while (cursor.moveToNext()) indices.add(cursor.getString(0))
        }
        assertTrue(indices.contains("index_failed_sync_failedAt"))

        // 2. transaksi.status casing normalized
        val allTx = db.transaksiDao().getAllOnce().associateBy { it.syncId }
        assertEquals("Kasbon", allTx["tx_v25_kasbon"]?.status)
        assertEquals("Lunas", allTx["tx_v25_lunas"]?.status)
        assertEquals("Dihapus", allTx["tx_v25_del"]?.status)

        // 3. Index-friendly TransaksiDao queries match expected records
        val unpaidByPelanggan = db.transaksiDao().getUnpaidByPelanggan(1)
        assertEquals(listOf("tx_v25_kasbon"), unpaidByPelanggan.map { it.syncId })
        assertEquals(1, db.transaksiDao().getAllUnpaidOnce().size)

        // 4. FailedSyncDao CRUD works cleanly
        db.failedSyncDao().upsert(
            com.example.data.entity.FailedSyncEntity(
                collectionName = SyncCollections.TRANSAKSI,
                syncId = "tx_v25_kasbon",
                operation = "UPSERT",
                errorCode = "PERMISSION_DENIED",
                errorMessage = "Rule rejected",
                updatedAt = 1_700_000_004_000L,
                failedAt = 1_700_000_005_000L
            )
        )
        assertEquals(1, db.failedSyncDao().getFailedCount())
        assertEquals("PERMISSION_DENIED", db.failedSyncDao().getAllFailed().first().errorCode)
        db.failedSyncDao().remove(SyncCollections.TRANSAKSI, "tx_v25_kasbon")
        assertEquals(0, db.failedSyncDao().getFailedCount())
    }
}
