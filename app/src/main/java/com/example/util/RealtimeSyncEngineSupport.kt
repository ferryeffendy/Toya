package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.room.withTransaction
import com.example.R
import com.example.data.database.AppDatabase
import com.example.data.entity.DepotProfile
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Modul pendukung infrastruktur jaringan, pemantauan antrean `pending_sync`, listener profil/depot,
 * pembersihan database lokal, dan pemetaan label koleksi untuk [RealtimeSyncEngine].
 */
internal object RealtimeSyncEngineSupport {

    fun isTerminalBlockingStatus(status: SyncConnectionStatus): Boolean {
        return status == SyncConnectionStatus.REVOKED ||
            status == SyncConnectionStatus.AWAITING_ROLE_CONFIRMATION
    }

    fun expectedCollectionsForRole(role: DepotRole): List<String> = buildList {
        add(SyncCollections.PRODUK)
        add(SyncCollections.KURIR)
        add(SyncCollections.PELANGGAN)
        add(SyncCollections.TRANSAKSI)
        add(SyncCollections.KASBON_LOGS)
        if (role == DepotRole.OWNER) {
            add(SyncCollections.PENGELUARAN)
            add(SyncCollections.PERAWATAN_JADWAL)
            add(SyncCollections.PERAWATAN_LOG)
        }
    }

    fun collectionDisplayLabel(context: Context, colName: String): String {
        return when (colName) {
            SyncCollections.PELANGGAN -> context.getString(R.string.sync_col_pelanggan)
            SyncCollections.TRANSAKSI -> context.getString(R.string.sync_col_transaksi)
            SyncCollections.KASBON_LOGS -> context.getString(R.string.sync_col_kasbon_logs)
            SyncCollections.PRODUK -> context.getString(R.string.sync_col_produk)
            SyncCollections.KURIR -> context.getString(R.string.sync_col_kurir)
            SyncCollections.PENGELUARAN -> context.getString(R.string.sync_col_pengeluaran)
            SyncCollections.PERAWATAN_JADWAL -> context.getString(R.string.sync_col_perawatan_jadwal)
            SyncCollections.PERAWATAN_LOG -> context.getString(R.string.sync_col_perawatan_log)
            SyncCollections.PROFIL -> context.getString(R.string.sync_col_profil)
            else -> colName
        }
    }

    fun friendlyError(e: Exception): String {
        val msg = e.message.orEmpty()
        return when {
            msg.contains("PERMISSION_DENIED", ignoreCase = true) ->
                "Akses ditolak nih. Coba konfirmasi ke Pemilik Depot ya."
            msg.contains("UNAVAILABLE", ignoreCase = true) ||
                msg.contains("timed out", ignoreCase = true) ||
                msg.contains("network", ignoreCase = true) ->
                "Koneksi internet lagi putus. Coba beberapa saat lagi ya."
            else -> "Belum bisa menyimpan ke cloud. Cek koneksi internet ya."
        }
    }

    fun checkIsOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun hasAnyLocalCoreData(db: AppDatabase): Boolean {
        return db.produkDao().count() > 0 ||
            db.pelangganDao().count() > 0 ||
            db.transaksiDao().getAllOnce().isNotEmpty()
    }

    suspend fun clearLocalDataInternal(
        context: Context,
        db: AppDatabase,
        profileStore: DepotProfileStore,
        listenerManager: SyncCollectionListenerManager,
        clearAllDeltaCursors: () -> Unit,
        preserveAutoBackupOnPending: Boolean = true
    ) {
        if (preserveAutoBackupOnPending) {
            try {
                val pendingCount = db.pendingSyncDao().getQueueSize()
                if (pendingCount > 0) {
                    ExportHelper.createAutoBackupFromDatabase(
                        context = context,
                        db = db,
                        depotProfile = profileStore.currentProfile()
                    )
                }
            } catch (e: Exception) {
                AppLogger.w("RealtimeSyncEngine", "Auto-backup snapshot before clear skipped: ${e.message}")
            }
        }
        db.withTransaction {
            db.perawatanLogDao().deleteAll()
            db.perawatanDao().deleteAll()
            db.pengeluaranDao().deleteAll()
            db.transaksiDao().deleteAll()
            db.kasbonLogDao().deleteAll()
            db.pelangganDao().deleteAll()
            db.kurirDao().deleteAll()
            db.produkDao().deleteAll()
            db.pendingSyncDao().deleteAll()
            db.failedSyncDao().deleteAll()
        }
        listenerManager.clearCachedSnapshots()
        clearAllDeltaCursors()
    }

    fun launchPendingQueueObserver(
        scope: CoroutineScope,
        db: AppDatabase,
        profileStore: DepotProfileStore,
        state: MutableStateFlow<RealtimeSyncState>,
        listenerManager: SyncCollectionListenerManager,
        activeRoleProvider: () -> DepotRole,
        activeDepotIdProvider: () -> String,
        isOfflineLocalSession: () -> Boolean,
        checkIsOnline: () -> Boolean,
        onRequestDebouncedPush: () -> Unit
    ): Job = scope.launch {
        combine(
            db.pendingSyncDao().observeAllPending(),
            db.failedSyncDao().observeAllFailed(),
            profileStore.pendingSyncFlow
        ) { pendingItems, failedItems, hasProfilePending ->
            val role = activeRoleProvider()
            val breakdown = LinkedHashMap<String, Int>()
            for (item in pendingItems) {
                breakdown[item.collectionName] = (breakdown[item.collectionName] ?: 0) + 1
            }
            if (hasProfilePending && role == DepotRole.OWNER) {
                breakdown[SyncCollections.PROFIL] = 1
            }
            val failedBreakdown = LinkedHashMap<String, Int>()
            for (item in failedItems) {
                failedBreakdown[item.collectionName] = (failedBreakdown[item.collectionName] ?: 0) + 1
            }
            val totalCount = pendingItems.size + (if (hasProfilePending && role == DepotRole.OWNER) 1 else 0)
            Triple(totalCount, breakdown.toMap(), failedItems.size to failedBreakdown.toMap())
        }.collect { (count, breakdown, failedPair) ->
            val (failedCount, failedBreakdown) = failedPair
            val isOnline = checkIsOnline()
            val isOfflineLocal = isOfflineLocalSession()
            val depotId = activeDepotIdProvider()
            val role = activeRoleProvider()
            val expectedCols = if (depotId.isBlank() || isOfflineLocal) 0 else expectedCollectionsForRole(role).size
            state.update {
                val nextStatus = when {
                    isOfflineLocal -> SyncConnectionStatus.OFFLINE
                    isTerminalBlockingStatus(it.status) -> it.status
                    !isOnline -> SyncConnectionStatus.OFFLINE
                    count > 0 -> SyncConnectionStatus.SYNCING
                    failedCount > 0 -> SyncConnectionStatus.ERROR
                    depotId.isNotBlank() && listenerManager.collectionListeners.isNotEmpty() -> SyncConnectionStatus.LIVE
                    else -> it.status
                }
                it.copy(
                    pendingCount = count,
                    pendingByCollection = breakdown,
                    failedCount = failedCount,
                    failedByCollection = failedBreakdown,
                    isOnline = isOnline,
                    status = nextStatus,
                    activeListenerCount = listenerManager.collectionListeners.size,
                    expectedListenerCount = expectedCols
                )
            }
            if (count > 0 && isOnline && !isOfflineLocal && depotId.isNotBlank() && !isTerminalBlockingStatus(state.value.status)) {
                onRequestDebouncedPush()
            }
        }
    }

    fun attachUserProfileListener(
        firestore: FirebaseFirestore,
        uid: String,
        profileStore: DepotProfileStore,
        membershipAndProfileSync: DepotMembershipAndProfileSync,
        scope: CoroutineScope,
        activeUidProvider: () -> String?,
        activeRoleProvider: () -> DepotRole,
        activeDepotIdProvider: () -> String,
        lastDepotMirroredTierProvider: () -> String?,
        checkIsOnline: () -> Boolean,
        onReplaceProfileSyncJob: (Job) -> Unit
    ): ListenerRegistration {
        return firestore.collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, "users/$uid")
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists() && activeUidProvider() == uid) {
                    val data = snapshot.data ?: return@addSnapshotListener
                    val updated = profileStore.applyRemoteUserProfile(uid, data)
                    val targetDepot = activeDepotIdProvider()
                    val lastMirroredTier = lastDepotMirroredTierProvider()
                    if (activeRoleProvider() == DepotRole.OWNER &&
                        targetDepot.isNotBlank() &&
                        !snapshot.metadata.hasPendingWrites() &&
                        lastMirroredTier != null &&
                        lastMirroredTier != updated.subscriptionTier &&
                        checkIsOnline()
                    ) {
                        val job = scope.launch {
                            runCatching {
                                membershipAndProfileSync.mirrorTierToDepot(firestore, targetDepot, updated.subscriptionTier)
                            }
                        }
                        onReplaceProfileSyncJob(job)
                    }
                }
            }
    }

    fun attachDepotDocListener(
        firestore: FirebaseFirestore,
        depotId: String,
        uid: String,
        role: DepotRole,
        profileStore: DepotProfileStore,
        activeUidProvider: () -> String?,
        activeDepotIdProvider: () -> String,
        onUpdateLastDepotMirroredTier: (String?) -> Unit
    ): ListenerRegistration {
        val roleStr = if (role == DepotRole.STAFF) DepotProfile.ROLE_STAFF else DepotProfile.ROLE_OWNER
        return firestore.collection("depots").document(depotId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, "depots/$depotId")
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists() && activeUidProvider() == uid && activeDepotIdProvider() == depotId) {
                    val data = snapshot.data ?: return@addSnapshotListener
                    val mirroredTier = (data["subscriptionTier"] as? String)
                        ?.trim()
                        ?.uppercase()
                        ?.let { if (it == DepotProfile.TIER_PRO) DepotProfile.TIER_PRO else DepotProfile.TIER_FREE }
                    onUpdateLastDepotMirroredTier(mirroredTier)
                    profileStore.applyRemoteDepotProfile(uid, roleStr, data)
                }
            }
    }

    fun registerNetworkCallback(
        context: Context,
        state: MutableStateFlow<RealtimeSyncState>,
        isOfflineLocalSession: () -> Boolean,
        checkIsOnline: () -> Boolean,
        onResetAutoRetryCount: () -> Unit,
        onNetworkAvailableReconnect: () -> Unit
    ): ConnectivityManager.NetworkCallback? {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                onResetAutoRetryCount()
                if (isOfflineLocalSession()) {
                    state.update {
                        it.copy(
                            isOnline = true,
                            status = SyncConnectionStatus.OFFLINE
                        )
                    }
                    return
                }
                state.update {
                    it.copy(
                        isOnline = true,
                        status = if (isTerminalBlockingStatus(it.status)) {
                            it.status
                        } else if (it.pendingCount > 0) {
                            SyncConnectionStatus.SYNCING
                        } else {
                            SyncConnectionStatus.LIVE
                        }
                    )
                }
                onNetworkAvailableReconnect()
            }

            override fun onLost(network: Network) {
                val stillOnline = checkIsOnline()
                state.update {
                    it.copy(
                        isOnline = stillOnline,
                        status = if (isOfflineLocalSession()) {
                            SyncConnectionStatus.OFFLINE
                        } else if (isTerminalBlockingStatus(it.status)) {
                            it.status
                        } else if (!stillOnline) {
                            SyncConnectionStatus.OFFLINE
                        } else {
                            it.status
                        }
                    )
                }
            }
        }
        return try {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(req, callback)
            callback
        } catch (_: Exception) {
            null
        }
    }

    fun unregisterNetworkCallback(
        context: Context,
        callback: ConnectivityManager.NetworkCallback?
    ) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        callback?.let { cb ->
            try {
                cm.unregisterNetworkCallback(cb)
            } catch (_: Exception) {
            }
        }
    }
}
