package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Installer Firebase App Check khusus build `debug`.
 * Menyimpan `FIREBASE_APPCHECK_DEBUG_TOKEN` secara sinkron (`commit()`) sebelum memasang
 * [DebugAppCheckProviderFactory] agar token debug selalu terbaca tanpa race condition.
 */
internal object AppCheckProviderInstaller {

    @SuppressLint("ApplySharedPref")
    fun install(context: Context, firebaseApp: FirebaseApp, intent: Intent?) {
        val debugToken = intent?.getStringExtra(AppCheckInitializer.DEBUG_TOKEN_EXTRA)?.trim()
        if (!debugToken.isNullOrEmpty()) {
            val prefs = context.getSharedPreferences(
                "${AppCheckInitializer.DEBUG_STORE_PREFIX}${firebaseApp.persistenceKey}",
                Context.MODE_PRIVATE
            )
            // Wajib commit() sinkron agar DebugAppCheckProviderFactory langsung membaca token terbaru.
            prefs.edit()
                .putString(AppCheckInitializer.DEBUG_SECRET_KEY, debugToken)
                .commit()
        }
        FirebaseAppCheck.getInstance(firebaseApp).installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )
    }
}
