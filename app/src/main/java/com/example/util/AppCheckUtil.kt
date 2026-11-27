package com.example.util

import android.content.Context
import com.example.R

private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val REAL_DEVICE_APPCHECK_COOLDOWN_MS = 10 * 60 * 1000L
private val UUID_TOKEN_REGEX = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

@Volatile
private var activeProviderMode: AppCheckProviderMode? = null

@Volatile
private var lastRealDeviceAttestationFailureAtMillis: Long = 0L

internal fun isRealDeviceAppCheckInCooldown(nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (activeProviderMode == AppCheckProviderMode.DEBUG_INTENT) return false
    val failedAt = lastRealDeviceAttestationFailureAtMillis
    return failedAt > 0L && (nowMillis - failedAt) in 0L..REAL_DEVICE_APPCHECK_COOLDOWN_MS
}

internal fun markRealDeviceAppCheckCooldown(nowMillis: Long = System.currentTimeMillis()) {
    if (activeProviderMode != AppCheckProviderMode.DEBUG_INTENT) {
        lastRealDeviceAttestationFailureAtMillis = nowMillis
    }
}

internal fun resetRealDeviceAppCheckCooldown() {
    lastRealDeviceAttestationFailureAtMillis = 0L
}

class AppCheckAttestationException(
    message: String,
    val providerDiagnostics: String,
    cause: Throwable? = null
) : IllegalStateException(message, cause)

internal enum class AppCheckProviderMode {
    DEBUG_INTENT,
    RECAPTCHA,
    PLAY_INTEGRITY,
    DEBUG_FALLBACK
}

internal fun isValidAppCheckDebugToken(token: String?): Boolean {
    val clean = token?.trim().orEmpty()
    return clean.length == 36 && UUID_TOKEN_REGEX.matches(clean)
}

internal fun isPlausibleAppCheckJwt(token: String?): Boolean {
    val clean = token?.trim().orEmpty()
    if (clean.length < 40) return false
    if (clean.startsWith("eyJlcnJvciI")) return false
    val segments = clean.split('.')
    return segments.size == 3 && segments.all { it.isNotBlank() }
}

fun isAppCheckServerError(throwable: Throwable?): Boolean {
    if (throwable == null) return false
    val chain = generateSequence(throwable) { it.cause }
    return chain.any { err ->
        val msg = err.message.orEmpty()
        msg.contains("App Check", ignoreCase = true) ||
            msg.contains("AppCheck", ignoreCase = true) ||
            msg.contains("attestation", ignoreCase = true) ||
            msg.contains("token is invalid", ignoreCase = true) ||
            (msg.contains("403") && (msg.contains("token", ignoreCase = true) || msg.contains("forbidden", ignoreCase = true)))
    }
}

internal fun resolveAppCheckProviderMode(
    isDebugBuild: Boolean,
    hasIntentDebugToken: Boolean,
    hasVerifiedIntentStoredToken: Boolean,
    hasRecaptchaSiteKey: Boolean,
    preferredRealDeviceMode: AppCheckProviderMode? = null
): AppCheckProviderMode {
    if (isDebugBuild && (hasIntentDebugToken || hasVerifiedIntentStoredToken)) {
        return AppCheckProviderMode.DEBUG_INTENT
    }
    if (preferredRealDeviceMode == AppCheckProviderMode.PLAY_INTEGRITY) {
        return AppCheckProviderMode.PLAY_INTEGRITY
    }
    if (preferredRealDeviceMode == AppCheckProviderMode.RECAPTCHA && hasRecaptchaSiteKey) {
        return AppCheckProviderMode.RECAPTCHA
    }
    return if (hasRecaptchaSiteKey) {
        AppCheckProviderMode.RECAPTCHA
    } else {
        AppCheckProviderMode.PLAY_INTEGRITY
    }
}

internal fun resolveRealDeviceProviderOrder(
    preferredMode: AppCheckProviderMode?,
    hasRecaptchaSiteKey: Boolean
): List<AppCheckProviderMode> {
    if (!hasRecaptchaSiteKey) {
        return listOf(AppCheckProviderMode.PLAY_INTEGRITY)
    }
    return if (preferredMode == AppCheckProviderMode.PLAY_INTEGRITY) {
        listOf(AppCheckProviderMode.PLAY_INTEGRITY, AppCheckProviderMode.RECAPTCHA)
    } else {
        listOf(AppCheckProviderMode.RECAPTCHA, AppCheckProviderMode.PLAY_INTEGRITY)
    }
}

internal fun resolveRecaptchaSiteKey(context: Context): String {
    val direct = runCatching {
        context.getString(R.string.recaptcha_site_key).trim()
    }.getOrDefault("")
    if (direct.isNotBlank()) return direct

    val resId = runCatching {
        context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
    }.getOrDefault(0)
    if (resId != 0) {
        return runCatching { context.getString(resId).trim() }.getOrDefault("")
    }
    return ""
}
