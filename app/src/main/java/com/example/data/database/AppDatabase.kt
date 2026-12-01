package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.FailedSyncDao
import com.example.data.dao.KasbonLogDao
import com.example.data.dao.KurirDao
import com.example.data.dao.PelangganDao
import com.example.data.dao.PendingSyncDao
import com.example.data.dao.PengeluaranDao
import com.example.data.dao.PerawatanDao
import com.example.data.dao.PerawatanLogDao
import com.example.data.dao.ProdukDao
import com.example.data.dao.TransaksiDao
import com.example.data.database.migrations.AppDatabaseMigrations16To25
import com.example.data.database.migrations.AppDatabaseMigrations4To15
import com.example.data.entity.FailedSyncEntity
import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.PendingSyncEntity
import com.example.data.entity.Pengeluaran
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.util.LegacyStorageMigrator
import com.example.util.PerawatanScheduler

@Database(
    entities = [
        Produk::class,
        Kurir::class,
        Pelanggan::class,
        Pengeluaran::class,
        Transaksi::class,
        KasbonLog::class,
        PendingSyncEntity::class,
        FailedSyncEntity::class,
        PerawatanItem::class,
        PerawatanLog::class
    ],
    version = 26,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun produkDao(): ProdukDao
    abstract fun kurirDao(): KurirDao
    abstract fun pelangganDao(): PelangganDao
    abstract fun pengeluaranDao(): PengeluaranDao
    abstract fun transaksiDao(): TransaksiDao
    abstract fun kasbonLogDao(): KasbonLogDao
    abstract fun pendingSyncDao(): PendingSyncDao
    abstract fun failedSyncDao(): FailedSyncDao
    abstract fun perawatanDao(): PerawatanDao
    abstract fun perawatanLogDao(): PerawatanLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_4_5 = AppDatabaseMigrations4To15.MIGRATION_4_5
        val MIGRATION_5_6 = AppDatabaseMigrations4To15.MIGRATION_5_6
        val MIGRATION_6_7 = AppDatabaseMigrations4To15.MIGRATION_6_7
        val MIGRATION_7_8 = AppDatabaseMigrations4To15.MIGRATION_7_8
        val MIGRATION_8_9 = AppDatabaseMigrations4To15.MIGRATION_8_9
        val MIGRATION_9_10 = AppDatabaseMigrations4To15.MIGRATION_9_10
        val MIGRATION_10_11 = AppDatabaseMigrations4To15.MIGRATION_10_11
        val MIGRATION_11_12 = AppDatabaseMigrations4To15.MIGRATION_11_12
        val MIGRATION_12_13 = AppDatabaseMigrations4To15.MIGRATION_12_13
        val MIGRATION_13_14 = AppDatabaseMigrations4To15.MIGRATION_13_14
        val MIGRATION_14_15 = AppDatabaseMigrations4To15.MIGRATION_14_15

        val MIGRATION_15_16 = AppDatabaseMigrations16To25.MIGRATION_15_16
        val MIGRATION_16_17 = AppDatabaseMigrations16To25.MIGRATION_16_17
        val MIGRATION_17_18 = AppDatabaseMigrations16To25.MIGRATION_17_18
        val MIGRATION_18_19 = AppDatabaseMigrations16To25.MIGRATION_18_19
        val MIGRATION_19_20 = AppDatabaseMigrations16To25.MIGRATION_19_20
        val MIGRATION_20_21 = AppDatabaseMigrations16To25.MIGRATION_20_21
        val MIGRATION_21_22 = AppDatabaseMigrations16To25.MIGRATION_21_22
        val MIGRATION_22_23 = AppDatabaseMigrations16To25.MIGRATION_22_23
        val MIGRATION_23_24 = AppDatabaseMigrations16To25.MIGRATION_23_24
        val MIGRATION_24_25 = AppDatabaseMigrations16To25.MIGRATION_24_25
        val MIGRATION_25_26 = AppDatabaseMigrations16To25.MIGRATION_25_26

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                LegacyStorageMigrator.migrateDatabaseIfNeeded(context)
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "toya_database"
                )
                    .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3)
                    .addMigrations(
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14,
                        MIGRATION_14_15,
                        MIGRATION_15_16,
                        MIGRATION_16_17,
                        MIGRATION_17_18,
                        MIGRATION_18_19,
                        MIGRATION_19_20,
                        MIGRATION_20_21,
                        MIGRATION_21_22,
                        MIGRATION_22_23,
                        MIGRATION_23_24,
                        MIGRATION_24_25,
                        MIGRATION_25_26
                    )
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            db.execSQL(
                "INSERT OR IGNORE INTO `produk` (`id`, `nama_produk`, `harga`, `updatedAt`, `syncId`) VALUES (1, 'Galon Air RO 19L', 6000.0, 1, 'default_galon_ro_19l')"
            )
            val now = System.currentTimeMillis()
            PerawatanScheduler.buildDefaultItems(now).forEach { item ->
                db.execSQL(
                    "INSERT OR IGNORE INTO `perawatan_item` (`nama`, `intervalHari`, `terakhirSelesai`, `jadwalBerikutnya`, `updatedAt`, `syncId`) VALUES (?, ?, NULL, ?, ?, ?)",
                    arrayOf<Any>(item.nama, item.intervalHari, item.jadwalBerikutnya, item.updatedAt, item.syncId)
                )
            }
        }
    }
}
