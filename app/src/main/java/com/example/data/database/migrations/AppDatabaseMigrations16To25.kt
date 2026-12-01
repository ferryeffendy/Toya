package com.example.data.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal object AppDatabaseMigrations16To25 {
    val MIGRATION_15_16 = object : Migration(15, 16) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `pelanggan` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE `pelanggan` ADD COLUMN `deletedBy` TEXT DEFAULT NULL")
            db.execSQL(
                """
                UPDATE `pelanggan`
                SET `isDeleted` = 1,
                    `deletedBy` = CASE
                        WHEN INSTR(`alamat`, '[DIHAPUS:') > 0
                             AND INSTR(`alamat`, ']') > INSTR(`alamat`, '[DIHAPUS:') + 9
                             AND TRIM(SUBSTR(`alamat`, INSTR(`alamat`, '[DIHAPUS:') + 9, INSTR(`alamat`, ']') - (INSTR(`alamat`, '[DIHAPUS:') + 9))) != '' THEN
                            TRIM(SUBSTR(`alamat`, INSTR(`alamat`, '[DIHAPUS:') + 9, INSTR(`alamat`, ']') - (INSTR(`alamat`, '[DIHAPUS:') + 9)))
                        ELSE 'Karyawan'
                    END,
                    `alamat` = CASE
                        WHEN INSTR(`alamat`, ']') > INSTR(`alamat`, '[DIHAPUS:') THEN
                            TRIM(SUBSTR(`alamat`, INSTR(`alamat`, ']') + 1))
                        ELSE `alamat`
                    END
                WHERE INSTR(`alamat`, '[DIHAPUS:') > 0
                  AND INSTR(`alamat`, ']') > INSTR(`alamat`, '[DIHAPUS:')
                """.trimIndent()
            )

            db.execSQL("ALTER TABLE `transaksi` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE `transaksi` ADD COLUMN `deletedBy` TEXT DEFAULT NULL")
            db.execSQL(
                """
                UPDATE `transaksi`
                SET `isDeleted` = 1,
                    `deletedBy` = CASE
                        WHEN `metode_bayar` LIKE 'DEL:%|%'
                             AND INSTR(`metode_bayar`, 'DEL:') = 1
                             AND INSTR(`metode_bayar`, '|') > 5
                             AND TRIM(SUBSTR(`metode_bayar`, 5, INSTR(`metode_bayar`, '|') - 5)) != '' THEN
                            TRIM(SUBSTR(`metode_bayar`, 5, INSTR(`metode_bayar`, '|') - 5))
                        WHEN `metode_bayar` LIKE 'DEL:%'
                             AND INSTR(`metode_bayar`, 'DEL:') = 1
                             AND LENGTH(`metode_bayar`) > 4
                             AND INSTR(`metode_bayar`, '|') = 0
                             AND TRIM(SUBSTR(`metode_bayar`, 5)) != '' THEN
                            TRIM(SUBSTR(`metode_bayar`, 5))
                        ELSE 'Karyawan'
                    END
                WHERE LOWER(`status`) = 'dihapus'
                  AND (
                      (`metode_bayar` LIKE 'DEL:%|%' AND INSTR(`metode_bayar`, '|') > 5)
                      OR (`metode_bayar` LIKE 'DEL:%' AND LENGTH(`metode_bayar`) > 4)
                  )
                """.trimIndent()
            )
        }
    }

    val MIGRATION_16_17 = object : Migration(16, 17) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `transaksi` ADD COLUMN `waterType` TEXT NOT NULL DEFAULT 'RO'")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `tangki_refill` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `tanggal` INTEGER NOT NULL,
                    `volumeLiter` REAL NOT NULL,
                    `totalHarga` REAL NOT NULL,
                    `namaPemasok` TEXT NOT NULL DEFAULT '',
                    `catatan` TEXT NOT NULL DEFAULT '',
                    `linkedExpenseId` INTEGER,
                    `pengeluaranSyncId` TEXT,
                    `updatedAt` INTEGER NOT NULL,
                    `syncId` TEXT NOT NULL,
                    `isDeleted` INTEGER NOT NULL DEFAULT 0,
                    `deletedBy` TEXT
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tangki_refill_tanggal` ON `tangki_refill` (`tanggal`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tangki_refill_syncId` ON `tangki_refill` (`syncId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tangki_refill_linkedExpenseId` ON `tangki_refill` (`linkedExpenseId`)")
            db.execSQL(
                "INSERT OR IGNORE INTO `produk` (`id`, `nama_produk`, `harga`, `updatedAt`, `syncId`) VALUES (2, 'Galon Air Mineral 19L', 5000.0, 1, 'default_galon_mineral_19l')"
            )
        }
    }

    val MIGRATION_17_18 = object : Migration(17, 18) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pelanggan_id_kurir_langganan` ON `pelanggan` (`id_kurir_langganan`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pelanggan_isDeleted` ON `pelanggan` (`isDeleted`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_kasbon_log_id_pelanggan` ON `kasbon_log` (`id_pelanggan`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_kasbon_log_tanggal` ON `kasbon_log` (`tanggal`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pengeluaran_tanggal` ON `pengeluaran` (`tanggal`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_status` ON `transaksi` (`status`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_id_pelanggan_status_isDeleted` ON `transaksi` (`id_pelanggan`, `status`, `isDeleted`)")
        }
    }

    val MIGRATION_18_19 = object : Migration(18, 19) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `produk` ADD COLUMN `tutup_per_unit` INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE `produk` ADD COLUMN `segel_per_unit` INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE `produk` ADD COLUMN `harga_beli_tutup` REAL NOT NULL DEFAULT 0.0")
            db.execSQL("ALTER TABLE `produk` ADD COLUMN `harga_beli_segel` REAL NOT NULL DEFAULT 0.0")

            db.execSQL("ALTER TABLE `pengeluaran` ADD COLUMN `consumable_tipe` TEXT DEFAULT NULL")
            db.execSQL("ALTER TABLE `pengeluaran` ADD COLUMN `consumable_qty` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE `pengeluaran` ADD COLUMN `consumable_harga_satuan` REAL NOT NULL DEFAULT 0.0")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `depot_config` (
                    `id` INTEGER NOT NULL,
                    `tracking_start_date` INTEGER,
                    `updatedAt` INTEGER NOT NULL,
                    `syncId` TEXT NOT NULL,
                    `isDeleted` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_depot_config_syncId` ON `depot_config` (`syncId`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `consumable_stock` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `periode` TEXT NOT NULL,
                    `tipe` TEXT NOT NULL,
                    `stok_awal` INTEGER NOT NULL,
                    `pembelian` INTEGER NOT NULL,
                    `terpakai_oto` INTEGER NOT NULL,
                    `adjustment_manual` INTEGER NOT NULL,
                    `stok_akhir` INTEGER NOT NULL,
                    `harga_beli_satuan` REAL NOT NULL,
                    `created_by` TEXT NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `syncId` TEXT NOT NULL,
                    `isDeleted` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_consumable_stock_periode_tipe` ON `consumable_stock` (`periode`, `tipe`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_consumable_stock_syncId` ON `consumable_stock` (`syncId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_consumable_stock_periode` ON `consumable_stock` (`periode`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `consumable_audit_log` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `stock_id` INTEGER NOT NULL,
                    `stock_sync_id` TEXT NOT NULL,
                    `periode` TEXT NOT NULL,
                    `tipe_item` TEXT NOT NULL,
                    `tipe_adjustment` TEXT NOT NULL,
                    `jumlah` INTEGER NOT NULL,
                    `catatan` TEXT NOT NULL,
                    `created_by` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `syncId` TEXT NOT NULL,
                    `isDeleted` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_consumable_audit_log_stock_id` ON `consumable_audit_log` (`stock_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_consumable_audit_log_stock_sync_id` ON `consumable_audit_log` (`stock_sync_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_consumable_audit_log_created_at` ON `consumable_audit_log` (`created_at`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_consumable_audit_log_syncId` ON `consumable_audit_log` (`syncId`)")
        }
    }

    val MIGRATION_19_20 = object : Migration(19, 20) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `produk` ADD COLUMN `tisu_per_unit` INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE `produk` ADD COLUMN `harga_beli_tisu` REAL NOT NULL DEFAULT 0.0")
        }
    }

    val MIGRATION_20_21 = object : Migration(20, 21) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "DELETE FROM `pending_sync` WHERE `collectionName` IN ('depot_config', 'consumable_stock', 'consumable_audit_log')"
            )
            db.execSQL("DROP TABLE IF EXISTS `consumable_audit_log`")
            db.execSQL("DROP TABLE IF EXISTS `consumable_stock`")
            db.execSQL("DROP TABLE IF EXISTS `depot_config`")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `produk_new` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `nama_produk` TEXT NOT NULL,
                    `harga` REAL NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `syncId` TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                "INSERT INTO `produk_new` (`id`, `nama_produk`, `harga`, `updatedAt`, `syncId`) SELECT `id`, `nama_produk`, `harga`, `updatedAt`, `syncId` FROM `produk`"
            )
            db.execSQL("DROP TABLE `produk`")
            db.execSQL("ALTER TABLE `produk_new` RENAME TO `produk`")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_produk_syncId` ON `produk` (`syncId`)")

            db.execSQL(
                "UPDATE `pengeluaran` SET `kategori` = 'Tisu & Segel Galon' WHERE LOWER(TRIM(`kategori`)) = 'tutup & tisu galon'"
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `pengeluaran_new` (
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
            db.execSQL(
                "INSERT INTO `pengeluaran_new` (`id`, `tanggal`, `nama_item`, `kategori`, `nominal`, `updatedAt`, `syncId`) SELECT `id`, `tanggal`, `nama_item`, `kategori`, `nominal`, `updatedAt`, `syncId` FROM `pengeluaran`"
            )
            db.execSQL("DROP TABLE `pengeluaran`")
            db.execSQL("ALTER TABLE `pengeluaran_new` RENAME TO `pengeluaran`")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_pengeluaran_syncId` ON `pengeluaran` (`syncId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pengeluaran_tanggal` ON `pengeluaran` (`tanggal`)")
        }
    }

    val MIGRATION_21_22 = object : Migration(21, 22) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pelanggan_nama` ON `pelanggan` (`nama`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pelanggan_sisa_kasbon` ON `pelanggan` (`sisa_kasbon`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_tanggal_status_isDeleted` ON `transaksi` (`tanggal`, `status`, `isDeleted`)")
        }
    }

    val MIGRATION_22_23 = object : Migration(22, 23) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_id_kurir_tanggal_isDeleted` ON `transaksi` (`id_kurir`, `tanggal`, `isDeleted`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_id_pelanggan_tanggal` ON `transaksi` (`id_pelanggan`, `tanggal`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pelanggan_isDeleted_sisa_kasbon_nama` ON `pelanggan` (`isDeleted`, `sisa_kasbon`, `nama`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_kasbon_log_id_pelanggan_tanggal` ON `kasbon_log` (`id_pelanggan`, `tanggal`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pending_sync_updatedAt` ON `pending_sync` (`updatedAt`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_perawatan_item_jadwalBerikutnya_nama` ON `perawatan_item` (`jadwalBerikutnya`, `nama`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_perawatan_log_tanggalSelesai` ON `perawatan_log` (`tanggalSelesai`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_perawatan_log_perawatanSyncId_tanggalSelesai` ON `perawatan_log` (`perawatanSyncId`, `tanggalSelesai`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_kurir_isDeleted_nama` ON `kurir` (`isDeleted`, `nama`)")
        }
    }

    val MIGRATION_23_24 = object : Migration(23, 24) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DELETE FROM `pending_sync` WHERE `collectionName` = 'tangki_refill'")
            db.execSQL("DROP TABLE IF EXISTS `tangki_refill`")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `transaksi_new` (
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
                    `tanggalBayar` INTEGER,
                    `updatedAt` INTEGER NOT NULL,
                    `syncId` TEXT NOT NULL,
                    `isDeleted` INTEGER NOT NULL,
                    `deletedBy` TEXT
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO `transaksi_new` (
                    `id`, `tanggal`, `id_pelanggan`, `id_kurir`, `id_produk`,
                    `jumlah`, `harga_satuan`, `total_harga`, `total_komisi`,
                    `metode_bayar`, `status`, `uangMuka`, `sisaKasbon`, `tanggalBayar`,
                    `updatedAt`, `syncId`, `isDeleted`, `deletedBy`
                )
                SELECT
                    `id`, `tanggal`, `id_pelanggan`, `id_kurir`, `id_produk`,
                    `jumlah`, `harga_satuan`, `total_harga`, `total_komisi`,
                    `metode_bayar`, `status`, `uangMuka`, `sisaKasbon`, `tanggalBayar`,
                    `updatedAt`, `syncId`, `isDeleted`, `deletedBy`
                FROM `transaksi`
                """.trimIndent()
            )
            db.execSQL("DROP TABLE `transaksi`")
            db.execSQL("ALTER TABLE `transaksi_new` RENAME TO `transaksi`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_id_pelanggan` ON `transaksi` (`id_pelanggan`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_id_kurir` ON `transaksi` (`id_kurir`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_id_produk` ON `transaksi` (`id_produk`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_tanggal` ON `transaksi` (`tanggal`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_status` ON `transaksi` (`status`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_id_pelanggan_status_isDeleted` ON `transaksi` (`id_pelanggan`, `status`, `isDeleted`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_tanggal_status_isDeleted` ON `transaksi` (`tanggal`, `status`, `isDeleted`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_id_kurir_tanggal_isDeleted` ON `transaksi` (`id_kurir`, `tanggal`, `isDeleted`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_id_pelanggan_tanggal` ON `transaksi` (`id_pelanggan`, `tanggal`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_transaksi_syncId` ON `transaksi` (`syncId`)")
        }
    }

    val MIGRATION_24_25 = object : Migration(24, 25) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `kasbon_log` ADD COLUMN `transaksiSyncIds` TEXT NOT NULL DEFAULT ''")
        }
    }

    val MIGRATION_25_26 = object : Migration(25, 26) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `failed_sync` (
                    `collectionName` TEXT NOT NULL,
                    `syncId` TEXT NOT NULL,
                    `operation` TEXT NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `failedAt` INTEGER NOT NULL,
                    `errorCode` TEXT NOT NULL,
                    `errorMessage` TEXT NOT NULL,
                    `attempts` INTEGER NOT NULL,
                    PRIMARY KEY(`collectionName`, `syncId`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_failed_sync_failedAt` ON `failed_sync` (`failedAt`)")
            db.execSQL("UPDATE `transaksi` SET `status` = 'Kasbon' WHERE LOWER(`status`) = 'kasbon' AND `status` != 'Kasbon'")
            db.execSQL("UPDATE `transaksi` SET `status` = 'Lunas' WHERE LOWER(`status`) = 'lunas' AND `status` != 'Lunas'")
            db.execSQL("UPDATE `transaksi` SET `status` = 'Dihapus' WHERE LOWER(`status`) = 'dihapus' AND `status` != 'Dihapus'")
        }
    }
}
