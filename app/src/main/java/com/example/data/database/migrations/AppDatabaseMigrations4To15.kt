package com.example.data.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.util.PerawatanScheduler

internal object AppDatabaseMigrations4To15 {
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE transaksi ADD COLUMN uangMuka INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE transaksi ADD COLUMN sisaKasbon INTEGER NOT NULL DEFAULT 0")
            db.execSQL(
                "UPDATE transaksi SET sisaKasbon = CAST(total_harga AS INTEGER) WHERE LOWER(status) = 'kasbon' AND sisaKasbon = 0"
            )
        }
    }

    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE pelanggan ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE transaksi ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE produk ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE kurir ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE pengeluaran ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            val now = System.currentTimeMillis()
            db.execSQL("UPDATE pelanggan SET updatedAt = $now WHERE updatedAt = 0")
            db.execSQL("UPDATE transaksi SET updatedAt = $now WHERE updatedAt = 0")
            db.execSQL("UPDATE produk SET updatedAt = $now WHERE updatedAt = 0")
            db.execSQL("UPDATE kurir SET updatedAt = $now WHERE updatedAt = 0")
            db.execSQL("UPDATE pengeluaran SET updatedAt = $now WHERE updatedAt = 0")
        }
    }

    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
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
                    `updatedAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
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
                    `uangMuka` INTEGER NOT NULL DEFAULT 0,
                    `sisaKasbon` INTEGER NOT NULL DEFAULT 0,
                    `updatedAt` INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
            db.execSQL("INSERT OR IGNORE INTO `transaksi_new` SELECT `id`, `tanggal`, `id_pelanggan`, `id_kurir`, `id_produk`, `jumlah`, `harga_satuan`, `total_harga`, `total_komisi`, `metode_bayar`, `status`, `uangMuka`, `sisaKasbon`, `updatedAt` FROM `transaksi`")
            db.execSQL("DROP TABLE `transaksi`")
            db.execSQL("ALTER TABLE `transaksi_new` RENAME TO `transaksi`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_id_pelanggan` ON `transaksi` (`id_pelanggan`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_id_kurir` ON `transaksi` (`id_kurir`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_id_produk` ON `transaksi` (`id_produk`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaksi_tanggal` ON `transaksi` (`tanggal`)")
        }
    }

    val MIGRATION_8_9 = object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `kurir` ADD COLUMN `email` TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE `kurir` ADD COLUMN `akses_aktif` INTEGER NOT NULL DEFAULT 1")
        }
    }

    val MIGRATION_9_10 = object : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `kurir` ADD COLUMN `skema_komisi` TEXT NOT NULL DEFAULT 'TETAP'")
            db.execSQL("ALTER TABLE `kurir` ADD COLUMN `aturan_komisi` TEXT NOT NULL DEFAULT ''")
        }
    }

    val MIGRATION_10_11 = object : Migration(10, 11) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `kurir` ADD COLUMN `password` TEXT NOT NULL DEFAULT ''")
        }
    }

    val MIGRATION_11_12 = object : Migration(11, 12) {
        override fun migrate(db: SupportSQLiteDatabase) {
            val tables = listOf("produk", "kurir", "pelanggan", "pengeluaran", "transaksi", "kasbon_log")
            tables.forEach { table ->
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE `$table` SET `syncId` = 'legacy_${table}_' || `id` WHERE `syncId` = ''")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_${table}_syncId` ON `$table` (`syncId`)")
            }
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
        }
    }

    val MIGRATION_12_13 = object : Migration(12, 13) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `kurir` ADD COLUMN `isDeleted` INTEGER NOT NULL DEFAULT 0")
        }
    }

    val MIGRATION_13_14 = object : Migration(13, 14) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `perawatan_item` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `nama` TEXT NOT NULL,
                    `intervalHari` INTEGER NOT NULL,
                    `terakhirSelesai` INTEGER,
                    `jadwalBerikutnya` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `syncId` TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_perawatan_item_syncId` ON `perawatan_item` (`syncId`)")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `perawatan_log` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `perawatanSyncId` TEXT NOT NULL,
                    `namaPerawatan` TEXT NOT NULL,
                    `tanggalSelesai` INTEGER NOT NULL,
                    `biaya` REAL NOT NULL,
                    `catatan` TEXT NOT NULL,
                    `pengeluaranSyncId` TEXT,
                    `updatedAt` INTEGER NOT NULL,
                    `syncId` TEXT NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_perawatan_log_syncId` ON `perawatan_log` (`syncId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_perawatan_log_perawatanSyncId` ON `perawatan_log` (`perawatanSyncId`)")

            val now = System.currentTimeMillis()
            PerawatanScheduler.buildDefaultItems(now).forEach { item ->
                db.execSQL(
                    "INSERT OR IGNORE INTO `perawatan_item` (`nama`, `intervalHari`, `terakhirSelesai`, `jadwalBerikutnya`, `updatedAt`, `syncId`) VALUES (?, ?, NULL, ?, ?, ?)",
                    arrayOf<Any>(item.nama, item.intervalHari, item.jadwalBerikutnya, item.updatedAt, item.syncId)
                )
            }
        }
    }

    val MIGRATION_14_15 = object : Migration(14, 15) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `transaksi` ADD COLUMN `tanggalBayar` INTEGER")
            db.execSQL("UPDATE `transaksi` SET `tanggalBayar` = `tanggal` WHERE LOWER(`status`) = 'lunas'")
        }
    }
}
