package com.example.util

import com.google.firebase.auth.FirebaseUser

/**
 * Konfigurasi otorisasi sisi klien untuk Panel Super Admin (read-only).
 * Otorisasi server sesungguhnya tetap ditegakkan secara ketat oleh `isSuperAdmin()` di `firestore.rules`.
 */
object SuperAdminConfig {
    const val SUPER_ADMIN_EMAIL = "ferryeffendy@gmail.com"

    /**
     * Memastikan email cocok secara case-insensitive dan sudah terverifikasi oleh provider Google.
     */
    fun isSuperAdminEmail(email: String?, emailVerified: Boolean = true): Boolean {
        if (!emailVerified || email.isNullOrBlank()) return false
        return email.trim().equals(SUPER_ADMIN_EMAIL, ignoreCase = true)
    }

    /**
     * Memeriksa apakah [FirebaseUser] yang sedang login berhak membuka Panel Super Admin.
     */
    fun isSuperAdminUser(user: FirebaseUser?): Boolean {
        if (user == null) return false
        return isSuperAdminEmail(email = user.email, emailVerified = user.isEmailVerified)
    }
}
