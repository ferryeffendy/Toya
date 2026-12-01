package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Base64
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Helper terpusat untuk alur masuk Google menggunakan Jetpack Credential Manager
 * (`GetSignInWithGoogleOption`), dipakai bersama oleh layar login, pengaturan, dan panel sinkronisasi.
 */
object GoogleSignInHelper {

    internal data class NoncePair(
        val rawNonce: String,
        val hashedNonce: String
    )

    internal fun generateNoncePair(): NoncePair {
        val rawBytes = ByteArray(32)
        SecureRandom().nextBytes(rawBytes)
        val rawNonce = rawBytes.joinToString(separator = "") { "%02x".format(it) }
        val hashedNonce = sha256Hex(rawNonce)
        return NoncePair(rawNonce = rawNonce, hashedNonce = hashedNonce)
    }

    internal fun generateHashedNonce(): String = generateNoncePair().hashedNonce

    internal fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString(separator = "") { "%02x".format(it) }
    }

    /**
     * Memverifikasi klaim `nonce` pada payload JWT ID Token Google terhadap [expectedHashedNonce]
     * secara constant-time untuk mencegah serangan replay token sebelum menautkan sesi ke Firebase Auth.
     */
    internal fun verifyIdTokenNonce(idToken: String, expectedHashedNonce: String): Boolean {
        if (idToken.isBlank() || expectedHashedNonce.isBlank()) return false
        val parts = idToken.split('.')
        if (parts.size != 3 || parts[1].isBlank()) return false
        return try {
            val payloadBytes = Base64.decode(
                parts[1],
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
            val payloadJson = JSONObject(String(payloadBytes, StandardCharsets.UTF_8))
            val tokenNonce = payloadJson.optString("nonce", "")
            if (tokenNonce.isBlank()) return false
            MessageDigest.isEqual(
                tokenNonce.toByteArray(StandardCharsets.UTF_8),
                expectedHashedNonce.toByteArray(StandardCharsets.UTF_8)
            )
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Memicu proses autentikasi Google interaktif dan menautkannya ke Firebase Auth.
     */
    fun signIn(
        context: Context,
        credentialManager: CredentialManager,
        coroutineScope: CoroutineScope,
        onLoadingChange: (Boolean) -> Unit,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val appContext = context.applicationContext
        val firebaseReady = try {
            FirebaseApp.getApps(appContext).isNotEmpty() || FirebaseApp.initializeApp(appContext) != null
        } catch (e: Exception) {
            Log.e("Auth", "FirebaseApp gagal diinisialisasi: ${e.message}", e)
            false
        }
        if (!firebaseReady) {
            Log.e("Auth", "FirebaseApp belum siap pada build ini")
            onError(context.getString(R.string.auth_err_not_ready))
            return
        }

        val clientId = try {
            context.getString(R.string.default_web_client_id).trim()
        } catch (e: Exception) {
            Log.e("Auth", "Resource default_web_client_id tidak ditemukan: ${e.message}", e)
            ""
        }
        if (clientId.isBlank() ||
            clientId.startsWith("000000000000") ||
            clientId.contains("dummy", ignoreCase = true)
        ) {
            Log.e("Auth", "default_web_client_id tidak valid atau masih dummy pada build APK ini")
            onError(context.getString(R.string.auth_err_not_ready))
            return
        }

        val activity = findActivity(context)
        if (activity == null) {
            onError(context.getString(R.string.auth_err_generic_detail, "NoActivity"))
            return
        }

        val noncePair = generateNoncePair()
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId)
            .setNonce(noncePair.hashedNonce)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

        coroutineScope.launch {
            onLoadingChange(true)
            try {
                val result = credentialManager.getCredential(activity, request)
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    if (!verifyIdTokenNonce(googleIdToken, noncePair.hashedNonce)) {
                        Log.w("Auth", "Verifikasi nonce Google ID Token gagal; proses login dibatalkan")
                        onError(context.getString(R.string.auth_err_google_unreadable))
                        return@launch
                    }
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    withTimeout(20_000L) {
                        Firebase.auth.signInWithCredential(authCredential).await()
                    }
                    onSuccess()
                } else {
                    onError(context.getString(R.string.auth_err_google_unreadable))
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w("Auth", "Google Sign-In dibatalkan atau ditolak Play Services: ${e.message}", e)
            } catch (e: TimeoutCancellationException) {
                Log.w("Auth", "Google Sign-In timeout saat menautkan ke Firebase", e)
                onError(context.getString(R.string.auth_err_timeout))
            } catch (e: CancellationException) {
                throw e
            } catch (e: NoCredentialException) {
                Log.w("Auth", "Tidak ada kredensial Google tersedia: ${e.message}", e)
                onError(context.getString(R.string.auth_err_no_credential))
            } catch (e: GetCredentialProviderConfigurationException) {
                Log.e("Auth", "Konfigurasi provider Credential Manager bermasalah", e)
                onError(context.getString(R.string.auth_err_provider_unavailable))
            } catch (e: GetCredentialUnsupportedException) {
                Log.e("Auth", "Credential Manager tidak didukung perangkat", e)
                onError(context.getString(R.string.auth_err_provider_unavailable))
            } catch (e: FirebaseAuthException) {
                Log.e("Auth", "Firebase Auth gagal (${e.errorCode}): ${e.message}", e)
                val code = e.errorCode.ifBlank { "FirebaseAuth" }
                onError(context.getString(R.string.auth_err_generic_detail, code))
            } catch (e: GetCredentialException) {
                Log.e("Auth", "Credential Manager gagal (${e.type}): ${e.message}", e)
                val msg = when {
                    e.message?.contains("network", ignoreCase = true) == true ->
                        context.getString(R.string.error_network_disconnected)
                    else -> {
                        val hint = e.javaClass.simpleName.ifBlank { "CredentialError" }
                        context.getString(R.string.auth_err_generic_detail, hint)
                    }
                }
                onError(msg)
            } catch (e: Exception) {
                Log.e("Auth", "Google Sign-In gagal", e)
                val msg = when {
                    e.message?.contains("network", ignoreCase = true) == true ->
                        context.getString(R.string.error_network_disconnected)
                    else -> {
                        val hint = e.javaClass.simpleName.ifBlank { "Error" }
                        context.getString(R.string.auth_err_generic_detail, hint)
                    }
                }
                onError(msg)
            } finally {
                onLoadingChange(false)
            }
        }
    }

    private tailrec fun findActivity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }
}
