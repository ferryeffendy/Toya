package com.example.util

import android.content.Context
import android.content.Intent
import com.google.firebase.FirebaseApp

/**
 * Menginisialisasi Firebase App Check secara aman sebelum operasi Firestore/Auth berjalan:
 * - Build `release`: memasang Play Integrity provider (tanpa kode debug di APK/AAB rilis).
 * - Build `debug`: memasang Debug provider dan mendukung injeksi token uji lewat Intent extra.
 */
object AppCheckInitializer {
    private const val TAG = "AppCheckInit"

    const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
    const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
    const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

    fun configureAppCheck(context: Context, intent: Intent?): Boolean {
        return try {
            val app = FirebaseApp.getApps(context).firstOrNull()
                ?: FirebaseApp.initializeApp(context)
                ?: return false
            AppCheckProviderInstaller.install(context, app, intent)
            true
        } catch (e: Exception) {
            AppLogger.w(TAG, "Gagal menginisialisasi Firebase App Check: ${e.message}")
            false
        }
    }
}
