package com.example.util

/**
 * Kontrak untuk seluruh entitas Room yang disinkronkan dua arah dengan Firestore.
 */
interface SyncableEntity {
    val updatedAt: Long
    val syncId: String
}

/**
 * Penentu resolusi konflik sinkronisasi dua arah menggunakan strategi Last-Write-Wins
 * berbasis timestamp [SyncableEntity.updatedAt].
 */
object SyncConflictResolver {
    /** Batas toleransi clock-skew ke masa depan (5 menit) agar perangkat berjam salah tidak mengunci pembaruan sah. */
    const val DEFAULT_MAX_FUTURE_SKEW_MS = 5 * 60 * 1_000L

    /**
     * Memilih entitas dengan pembaruan terbaru antara [local] dan [remote].
     * Jika timestamp sama, [local] dipertahankan.
     */
    fun <T : SyncableEntity> resolve(local: T, remote: T): T {
        return if (local.updatedAt >= remote.updatedAt) local else remote
    }

    /**
     * Resolusi Last-Write-Wins dengan proteksi clock-skew ke masa depan:
     * timestamp yang melampaui [nowMs] + [maxFutureSkewMs] dijepit ke batas atas sah
     * sehingga perangkat dengan jam terlalu maju tidak secara permanen mengalahkan pembaruan baru.
     */
    fun <T : SyncableEntity> resolveWithClockSkewGuard(
        local: T,
        remote: T,
        nowMs: Long = System.currentTimeMillis(),
        maxFutureSkewMs: Long = DEFAULT_MAX_FUTURE_SKEW_MS
    ): T {
        val maxAllowed = nowMs + maxFutureSkewMs.coerceAtLeast(0L)
        val safeLocalTs = local.updatedAt.coerceAtMost(maxAllowed)
        val safeRemoteTs = remote.updatedAt.coerceAtMost(maxAllowed)
        return if (safeLocalTs >= safeRemoteTs) local else remote
    }

    /**
     * Menghasilkan timestamp pembaruan yang dijamin monotonik naik terhadap [previousUpdatedAt]
     * meskipun jam perangkat sempat mundur (NTP adjustment).
     */
    fun nextMonotonicTimestamp(
        previousUpdatedAt: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Long {
        return maxOf(nowMs, previousUpdatedAt + 1L)
    }
}
