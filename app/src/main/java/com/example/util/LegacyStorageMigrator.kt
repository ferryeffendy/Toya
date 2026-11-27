package com.example.util

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import java.io.File

/**
 * Helper migrasi non-destruktif untuk memindahkan database SQLite Room dan SharedPreferences
 * dari penamaan lama (`santoya_*`) ke penamaan baru (`toya_*`) agar data offline pengguna
 * tetap aman saat memperbarui aplikasi.
 */
object LegacyStorageMigrator {

    private const val TAG = "LegacyStorageMigrator"

    /**
     * Menyalin berkas database Room lama beserta berkas jurnal (`-wal`, `-shm`) ke nama baru
     * apabila database baru belum ada di perangkat dan database lama masih tersedia.
     */
    fun migrateDatabaseIfNeeded(
        context: Context,
        legacyDbName: String = "santoya_ro_database",
        newDbName: String = "toya_database"
    ) {
        if (legacyDbName == newDbName) return
        val appContext = context.applicationContext
        val newDbFile = appContext.getDatabasePath(newDbName)
        val legacyDbFile = appContext.getDatabasePath(legacyDbName)
        if (newDbFile.exists() || !legacyDbFile.exists()) return

        try {
            newDbFile.parentFile?.mkdirs()
            val suffixes = listOf("", "-wal", "-shm", "-journal")
            for (suffix in suffixes) {
                val src = File("${legacyDbFile.absolutePath}$suffix")
                val dst = File("${newDbFile.absolutePath}$suffix")
                if (src.exists() && !dst.exists()) {
                    src.copyTo(dst, overwrite = false)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Gagal menyalin database lama $legacyDbName ke $newDbName: ${e.message}")
        }
    }

    /**
     * Membuka [SharedPreferences] dengan nama baru [newPrefsName], dan jika masih kosong,
     * menyalin seluruh entri dari [legacyPrefsName] satu kali secara sinkron.
     */
    fun getMigratedSharedPreferences(
        context: Context,
        newPrefsName: String,
        legacyPrefsName: String
    ): SharedPreferences {
        val appContext = context.applicationContext
        val newPrefs = appContext.getSharedPreferences(newPrefsName, Context.MODE_PRIVATE)
        if (newPrefsName == legacyPrefsName || newPrefs.all.isNotEmpty()) {
            return newPrefs
        }

        val legacyPrefs = appContext.getSharedPreferences(legacyPrefsName, Context.MODE_PRIVATE)
        val legacyEntries = legacyPrefs.all
        if (legacyEntries.isEmpty()) {
            return newPrefs
        }

        val editor = newPrefs.edit()
        for ((key, value) in legacyEntries) {
            when (value) {
                is String -> editor.putString(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is Set<*> -> {
                    @Suppress("UNCHECKED_CAST")
                    val strSet = value.filterIsInstance<String>().toSet()
                    editor.putStringSet(key, strSet)
                }
            }
        }
        editor.commit()
        return newPrefs
    }
}
