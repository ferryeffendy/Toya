package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.LegacyStorageMigrator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("TOYA", appName)
    assertEquals("TOYA", context.getString(R.string.dashboard_brand_title))
    assertEquals("Antar, Catat, Rawat", context.getString(R.string.dashboard_brand_subtitle))
    assertEquals("Kurir", context.getString(R.string.dashboard_chip_kurir))
    assertEquals("Mesin RO", context.getString(R.string.dashboard_chip_perawatan))
    assertEquals("Produk", context.getString(R.string.dashboard_chip_produk))
    assertEquals("Terhubung", context.getString(R.string.sync_status_live))
    assertEquals("Mode Offline", context.getString(R.string.sync_status_offline))
    assertEquals(
      "2 Pelanggan • 1 terlambat",
      context.getString(R.string.dashboard_crm_alert_single_line, "2 Pelanggan", "1 terlambat")
    )
    assertEquals(
      "Perawatan Mesin RO (1) • 1 hari ini",
      context.getString(R.string.dashboard_perawatan_single_line, "Perawatan Mesin RO (1)", "1 hari ini")
    )
    assertEquals("Menu Utama", context.getString(R.string.dashboard_menu_title))
    assertEquals("12 Pelanggan", context.getString(R.string.dashboard_menu_pelanggan_badge_count, "12"))
    assertEquals("Pelanggan, 12 pelanggan", context.getString(R.string.dashboard_menu_pelanggan_cd, "12"))
  }

  @Test
  fun `security hardening validates syncId courier email csv injection and appcheck token`() {
    // 1. Validasi sanitasi syncId sesuai firestore.rules
    assertEquals("pelanggan_01-abc", com.example.util.ExportHelper.sanitizeSyncId("  pelanggan_01-abc  "))
    assertEquals(null, com.example.util.ExportHelper.sanitizeSyncId("../etc/passwd"))
    assertEquals(null, com.example.util.ExportHelper.sanitizeSyncId("id with spaces"))
    assertEquals(null, com.example.util.ExportHelper.sanitizeSyncId("a".repeat(129)))

    // 2. Pencegahan injeksi email pemilik depot aktif sebagai kurir saat impor JSON
    assertEquals("", com.example.util.ExportHelper.sanitizeImportedCourierEmail("pemilik@depot.id", ownerEmail = "pemilik@depot.id"))
    assertEquals("", com.example.util.ExportHelper.sanitizeImportedCourierEmail("bukan-email-valid"))
    assertEquals("kurir01@depot.id", com.example.util.ExportHelper.sanitizeImportedCourierEmail("  Kurir01@depot.id ", ownerEmail = "pemilik@depot.id"))

    // 3. Proteksi CSV Formula / Spreadsheet Injection
    assertEquals("'=SUM(A1:A10)", com.example.util.LaporanFinanceCalculator.escapeCsvField("=SUM(A1:A10)"))
    assertEquals("\"'=CMD|'/C calc'!A0,1\"", com.example.util.LaporanFinanceCalculator.escapeCsvField("=CMD|'/C calc'!A0,1"))
    assertEquals("'+62812345", com.example.util.LaporanFinanceCalculator.escapeCsvField("+62812345"))
    assertEquals("'@import", com.example.util.LaporanFinanceCalculator.escapeCsvField("@import"))
    assertEquals("-", com.example.util.LaporanFinanceCalculator.escapeCsvField("-"))
    assertEquals("-15000", com.example.util.LaporanFinanceCalculator.escapeCsvField("-15000"))

    // 4. Validasi format UUID ketat pada token debug App Check
    assertEquals(true, com.example.util.isValidAppCheckDebugToken("550e8400-e29b-41d4-a716-446655440000"))
    assertEquals(false, com.example.util.isValidAppCheckDebugToken("token-palsu-bukan-uuid"))
    assertEquals(false, com.example.util.isValidAppCheckDebugToken(""))
  }

  @Test
  fun `legacyStorageMigrator copies database and journal files only when new database is absent`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val suffix = UUID.randomUUID().toString().take(8)
    val legacyDbName = "legacy_db_$suffix"
    val newDbName = "toya_db_$suffix"

    val legacyMain = context.getDatabasePath(legacyDbName)
    legacyMain.parentFile?.mkdirs()
    val legacyWal = File("${legacyMain.absolutePath}-wal")
    val legacyShm = File("${legacyMain.absolutePath}-shm")

    try {
      legacyMain.writeText("legacy-sqlite-data")
      legacyWal.writeText("legacy-wal-data")
      legacyShm.writeText("legacy-shm-data")

      LegacyStorageMigrator.migrateDatabaseIfNeeded(
        context = context,
        legacyDbName = legacyDbName,
        newDbName = newDbName
      )

      val newMain = context.getDatabasePath(newDbName)
      val newWal = File("${newMain.absolutePath}-wal")
      val newShm = File("${newMain.absolutePath}-shm")
      assertTrue(newMain.exists())
      assertEquals("legacy-sqlite-data", newMain.readText())
      assertTrue(newWal.exists())
      assertEquals("legacy-wal-data", newWal.readText())
      assertTrue(newShm.exists())
      assertEquals("legacy-shm-data", newShm.readText())

      // Jika database baru sudah terisi, migrasi ulang tidak menimpa data baru
      newMain.writeText("fresh-toya-data")
      LegacyStorageMigrator.migrateDatabaseIfNeeded(
        context = context,
        legacyDbName = legacyDbName,
        newDbName = newDbName
      )
      assertEquals("fresh-toya-data", newMain.readText())
    } finally {
      listOf(
        legacyMain,
        legacyWal,
        legacyShm,
        context.getDatabasePath(newDbName),
        File("${context.getDatabasePath(newDbName).absolutePath}-wal"),
        File("${context.getDatabasePath(newDbName).absolutePath}-shm")
      ).forEach { it.delete() }
    }
  }

  @Test
  fun `legacyStorageMigrator copies shared preferences and preserves existing target entries`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val suffix = UUID.randomUUID().toString().take(8)
    val legacyPrefsName = "legacy_prefs_$suffix"
    val newPrefsName = "toya_prefs_$suffix"

    val legacyPrefs = context.getSharedPreferences(legacyPrefsName, Context.MODE_PRIVATE)
    legacyPrefs.edit()
      .putString("depot_name", "Depot Tirta")
      .putBoolean("is_active", true)
      .putInt("interval_days", 14)
      .putLong("last_sync", 1700000000000L)
      .putFloat("tank_liters", 2500.5f)
      .putStringSet("tags", setOf("ro", "mineral"))
      .commit()

    val migrated = LegacyStorageMigrator.getMigratedSharedPreferences(
      context = context,
      newPrefsName = newPrefsName,
      legacyPrefsName = legacyPrefsName
    )

    assertEquals("Depot Tirta", migrated.getString("depot_name", null))
    assertTrue(migrated.getBoolean("is_active", false))
    assertEquals(14, migrated.getInt("interval_days", 0))
    assertEquals(1700000000000L, migrated.getLong("last_sync", 0L))
    assertEquals(2500.5f, migrated.getFloat("tank_liters", 0f), 0.01f)
    assertEquals(setOf("ro", "mineral"), migrated.getStringSet("tags", emptySet()))

    // Target yang sudah terisi tidak boleh tertimpa nilai lama
    migrated.edit().putString("depot_name", "TOYA Baru").commit()
    val reOpened = LegacyStorageMigrator.getMigratedSharedPreferences(
      context = context,
      newPrefsName = newPrefsName,
      legacyPrefsName = legacyPrefsName
    )
    assertEquals("TOYA Baru", reOpened.getString("depot_name", null))
    assertFalse(reOpened.getString("depot_name", null) == "Depot Tirta")

    legacyPrefs.edit().clear().commit()
    reOpened.edit().clear().commit()
  }
}
