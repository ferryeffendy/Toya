package com.example.util

import android.content.Context
import android.content.Intent
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * Installer Firebase App Check khusus build `release` berbasis Play Integrity.
 */
internal object AppCheckProviderInstaller {

    @Suppress("UNUSED_PARAMETER")
    fun install(context: Context, firebaseApp: FirebaseApp, intent: Intent?) {
        FirebaseAppCheck.getInstance(firebaseApp).installAppCheckProviderFactory(
            PlayIntegrityAppCheckProviderFactory.getInstance()
        )
    }
}
