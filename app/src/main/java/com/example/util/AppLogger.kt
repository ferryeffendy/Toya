package com.example.util

import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import kotlinx.coroutines.CancellationException

/**
 * Logger terpusat untuk menggantikan blok catch kosong agar kegagalan non-fatal
 * tercatat di Logcat saat debug dan dilaporkan ke Crashlytics pada build rilis.
 */
object AppLogger {
    fun w(tag: String, message: String, throwable: Throwable? = null) {
        if (throwable is CancellationException) throw throwable
        try {
            if (throwable != null) {
                Log.w(tag, message, throwable)
            } else {
                Log.w(tag, message)
            }
        } catch (_: Throwable) {
            // Abaikan bila dijalankan di JVM test tanpa android.util.Log mock
        }
        recordNonFatal(tag, message, throwable)
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        if (throwable is CancellationException) throw throwable
        try {
            if (throwable != null) {
                Log.e(tag, message, throwable)
            } else {
                Log.e(tag, message)
            }
        } catch (_: Throwable) {
            // Abaikan bila dijalankan di JVM test tanpa android.util.Log mock
        }
        recordNonFatal(tag, message, throwable)
    }

    private fun recordNonFatal(tag: String, message: String, throwable: Throwable?) {
        if (throwable == null) return
        try {
            val crashlytics = FirebaseCrashlytics.getInstance()
            crashlytics.log("[$tag] $message")
            crashlytics.recordException(throwable)
        } catch (_: Throwable) {
            // Abaikan di lingkungan unit test tanpa Firebase initialized
        }
    }
}
