package com.example.util

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig
import com.example.data.database.AppDatabase
import com.example.data.entity.DepotProfile
import com.example.data.entity.PendingSyncEntity
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/**
 * State sesi mutable bersama antara [RealtimeSyncEngine] dan [RealtimeSyncSessionCoordinator].
 */
internal class RealtimeSyncSessionState {
    @Volatile
    var activeUid: String? = null

    @Volatile
    var activeEmail: String = ""

    @Volatile
    var activeDisplayName: String = ""

    @Volatile
    var activeDepotId: String = ""

    @Volatile
    var activeRole: DepotRole = DepotRole.OWNER

    @Volatile
    var hasSeededInitialOwnerPush: Boolean = false

    @Volatile
    var lastDepotMirroredTier: String? = null

    var staffLinkListener: ListenerRegistration? = null
    var userProfileListener: ListenerRegistration? = null
    var depotDocListener: ListenerRegistration? = null
    var lastStaffLinkSnapshot: DocumentSnapshot? = null
    var pendingObserverJob: Job? = null
    var roleResolveJob: Job? = null
    var switchDepotJob: Job? = null
    var userTouchJob: Job? = null
    var profileSyncJob: Job? = null
    var flushJob: Job? = null
    var debouncedPushJob: Job? = null
    var autoRetryJob: Job? = null
    var autoRetryCount: Int = 0
}

/**
 * Mengoordinasikan siklus hidup sesi sinkronisasi (offline local, login Google, perpindahan depot,
 * status revoked, auto-retry, serta retry/dismiss item dead-letter `failed_sync`).
 */
internal class RealtimeSyncSessionCoordinator(
    private val context: Context,
    private val db: AppDatabase,
    private val prefs: SharedPreferences,
    private val scope: CoroutineScope,
    private val session: RealtimeSyncSessionState,
    private val state: MutableStateFlow<RealtimeSyncState>,
    private val profileStore: DepotProfileStore,
    private val offlineSessionManager: OfflineSessionManager,
    private val pendingSyncSupport: PendingSyncSupport,
    private val membershipAndProfileSync: DepotMembershipAndProfileSync,
    private val listenerManager: SyncCollectionListenerManager,
    private val roleResolver: SyncRoleAndAuthResolver,
    private val forceAndMergeCoordinatorProvider: () -> SyncForceAndMergeCoordinator,
    private val firestoreProvider: () -> FirebaseFirestore,
    private val checkIsOnline: () -> Boolean,
    private val isOfflineLocalSession: () -> Boolean,
    private val isTerminalBlockingStatus: (SyncConnectionStatus) -> Boolean,
    private val expectedCollectionsForRole: (DepotRole) -> List<String>,
    private val onStopEngine: () -> Unit,
    private val onRegisterNetworkCallback: () -> Unit,
    private val onObservePendingQueue: () -> Unit,
    private val onClearLocalDataInternal: suspend (Boolean) -> Unit,
    private val onFlushPendingQueueInternal: suspend () -> Unit,
    private val onScheduleFlush: (Long) -> Unit,
    private val onClearPermissionDeniedAttempts: () -> Unit,
    private val keyLastOwnerUid: String,
    private val keyLastDepotId: String
) {
    fun startOfflineLocal(displayName: String? = null) {
        val offlineUid = OfflineSessionManager.OFFLINE_LOCAL_UID
        if (session.activeUid == offlineUid && session.activeDepotId == OfflineSessionManager.OFFLINE_LOCAL_DEPOT_ID) {
            offlineSessionManager.setOfflineModeActive(true)
            return
        }
        onStopEngine()

        session.activeUid = offlineUid
        session.activeEmail = ""
        session.activeDisplayName = displayName?.trim().orEmpty().ifBlank { "Pemilik Offline" }.take(120)
        session.activeDepotId = OfflineSessionManager.OFFLINE_LOCAL_DEPOT_ID
        session.activeRole = DepotRole.OWNER
        session.hasSeededInitialOwnerPush = false

        val appVersion = BuildConfig.VERSION_NAME.take(40)
        profileStore.loadForUser(
            uid = offlineUid,
            email = "",
            googleDisplayName = session.activeDisplayName,
            appVersion = appVersion,
            defaultRole = DepotProfile.ROLE_OWNER
        )

        prefs.edit()
            .putString(keyLastOwnerUid, offlineUid)
            .putString(keyLastDepotId, OfflineSessionManager.OFFLINE_LOCAL_DEPOT_ID)
            .apply()
        offlineSessionManager.setOfflineModeActive(true)
        offlineSessionManager.setHasPendingOfflineMerge(true)
        offlineSessionManager.saveLastSession(
            uid = offlineUid,
            email = "",
            displayName = session.activeDisplayName,
            isOfflineLocal = true,
            role = DepotRole.OWNER
        )

        val initialOnline = checkIsOnline()
        state.update {
            it.copy(
                status = SyncConnectionStatus.OFFLINE,
                role = DepotRole.OWNER,
                depotId = OfflineSessionManager.OFFLINE_LOCAL_DEPOT_ID,
                ownerEmail = "",
                isOnline = initialOnline,
                errorMessage = null
            )
        }

        onRegisterNetworkCallback()
        onObservePendingQueue()

        scope.launch {
            pendingSyncSupport.validateAndPruneOfflineQueue()
            if (session.activeUid != offlineUid) return@launch
            try {
                if (db.perawatanDao().count() == 0) {
                    db.perawatanDao().insertAllIgnore(PerawatanScheduler.buildDefaultItems())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "Gagal menyiapkan jadwal perawatan default offline: ${e.message}")
            }
        }
    }

    fun start(uid: String, email: String?, displayName: String? = null) {
        val cleanEmail = email?.trim()?.lowercase().orEmpty()
        val cleanDisplayName = displayName?.trim().orEmpty().take(120)
        if (session.activeUid == uid && session.activeEmail == cleanEmail && session.staffLinkListener != null) {
            if (cleanDisplayName.isNotBlank() && session.activeDisplayName != cleanDisplayName) {
                session.activeDisplayName = cleanDisplayName
            }
            return
        }
        onStopEngine()

        offlineSessionManager.setOfflineModeActive(false)
        session.activeUid = uid
        session.activeEmail = cleanEmail
        session.activeDisplayName = cleanDisplayName
        session.hasSeededInitialOwnerPush = false

        val appVersion = BuildConfig.VERSION_NAME.take(40)
        val previousOwnerUid = prefs.getString(keyLastOwnerUid, null)
        val shouldPreserveOfflineMerge = offlineSessionManager.shouldPreserveLocalDataOnGoogleSignIn(
            newUid = uid,
            previousOwnerUid = previousOwnerUid
        )

        if (shouldPreserveOfflineMerge) {
            profileStore.mergeFromOfflineProfile(
                offlineUid = OfflineSessionManager.OFFLINE_LOCAL_UID,
                targetUid = uid,
                email = cleanEmail,
                googleDisplayName = cleanDisplayName,
                appVersion = appVersion
            )
        } else {
            profileStore.loadForUser(
                uid = uid,
                email = cleanEmail,
                googleDisplayName = cleanDisplayName,
                appVersion = appVersion
            )
        }

        val initialOnline = checkIsOnline()
        state.update {
            it.copy(
                status = if (initialOnline) SyncConnectionStatus.CONNECTING else SyncConnectionStatus.OFFLINE,
                isOnline = initialOnline
            )
        }

        onRegisterNetworkCallback()
        onObservePendingQueue()
        attachUserProfileListener(uid)
        session.userTouchJob?.cancel()
        session.userTouchJob = scope.launch {
            membershipAndProfileSync.touchUserProfileDocument(
                firestore = firestoreProvider(),
                uid = uid,
                email = cleanEmail,
                googleDisplayName = cleanDisplayName,
                appVersion = appVersion
            )
        }

        scope.launch {
            pendingSyncSupport.validateAndPruneOfflineQueue()
            if (session.activeUid != uid) return@launch

            if (shouldPreserveOfflineMerge) {
                prefs.edit().putString(keyLastOwnerUid, uid).apply()
                continueStart(uid, cleanEmail)
            } else if (!previousOwnerUid.isNullOrBlank() && previousOwnerUid != uid) {
                state.update { it.copy(isSwitchingOwner = true) }
                val wiped = try {
                    onClearLocalDataInternal(true)
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppLogger.e(TAG, "Gagal menghapus data pemilik sebelumnya", e)
                    false
                }
                if (session.activeUid != uid) return@launch
                if (!wiped) {
                    state.update {
                        it.copy(
                            isSwitchingOwner = false,
                            status = SyncConnectionStatus.ERROR,
                            errorMessage = "Belum berhasil membersihkan data akun sebelumnya. Coba masuk ulang ya."
                        )
                    }
                    return@launch
                }
                prefs.edit().putString(keyLastOwnerUid, uid).apply()
                state.update { it.copy(isSwitchingOwner = false) }
                continueStart(uid, cleanEmail)
            } else {
                if (previousOwnerUid.isNullOrBlank()) {
                    prefs.edit().putString(keyLastOwnerUid, uid).apply()
                }
                continueStart(uid, cleanEmail)
            }
        }
    }

    private fun continueStart(uid: String, cleanEmail: String) {
        if (session.activeUid != uid) return

        if (cleanEmail.isBlank() || !membershipAndProfileSync.isValidEmailKey(cleanEmail)) {
            switchToDepot(
                depotId = "depot_$uid",
                role = DepotRole.OWNER,
                ownerEmail = cleanEmail
            )
            return
        }

        val firestore = firestoreProvider()
        val staffLinkPath = "staff_links/$cleanEmail"
        session.staffLinkListener = firestore.document(staffLinkPath)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, staffLinkPath)
                    session.roleResolveJob?.cancel()
                    session.roleResolveJob = scope.launch {
                        roleResolver.resolveAndApplyDepotRole(firestore, uid, cleanEmail, null)
                    }
                    return@addSnapshotListener
                }

                session.lastStaffLinkSnapshot = snapshot
                session.roleResolveJob?.cancel()
                session.roleResolveJob = scope.launch {
                    roleResolver.resolveAndApplyDepotRole(firestore, uid, cleanEmail, snapshot)
                }
            }
    }

    fun transitionToRevoked(uid: String, targetDepotId: String, ownerEmail: String) {
        val wasRevoked = state.value.status == SyncConnectionStatus.REVOKED
        session.switchDepotJob?.cancel()
        session.debouncedPushJob?.cancel()
        session.flushJob?.cancel()
        session.autoRetryJob?.cancel()
        session.profileSyncJob?.cancel()
        session.depotDocListener?.remove()
        session.depotDocListener = null
        roleResolver.clearResolvedRoleCache(uid)
        listenerManager.detachCollectionListeners()
        session.activeDepotId = ""
        session.activeRole = DepotRole.STAFF
        state.update {
            it.copy(
                status = SyncConnectionStatus.REVOKED,
                role = DepotRole.STAFF,
                depotId = targetDepotId,
                ownerEmail = ownerEmail,
                isAutoRetryScheduled = false,
                syncStageLabel = null,
                syncProgressFraction = null,
                errorMessage = "Akses akun karyawan dinonaktifkan oleh pemilik"
            )
        }
        if (!wasRevoked) {
            scope.launch {
                onClearLocalDataInternal(false)
                ExportHelper.deleteAutoBackup(context)
            }
        }
    }

    fun switchToDepot(
        depotId: String,
        role: DepotRole,
        ownerEmail: String
    ) {
        if (session.activeDepotId == depotId &&
            session.activeRole == role &&
            listenerManager.collectionListeners.isNotEmpty() &&
            listenerManager.failedCollections.isEmpty()
        ) {
            return
        }
        session.switchDepotJob?.cancel()
        session.profileSyncJob?.cancel()
        session.depotDocListener?.remove()
        session.depotDocListener = null
        listenerManager.detachCollectionListeners()
        listenerManager.clearCachedSnapshots()
        session.hasSeededInitialOwnerPush = false

        val previousDepot = prefs.getString(keyLastDepotId, null)
        val previousRole = session.activeRole
        session.activeDepotId = depotId
        session.activeRole = role
        session.activeUid?.let { uid ->
            val roleStr = if (role == DepotRole.STAFF) DepotProfile.ROLE_STAFF else DepotProfile.ROLE_OWNER
            profileStore.updateRole(uid, roleStr)
        }

        state.update {
            it.copy(
                status = if (it.isOnline) SyncConnectionStatus.SYNCING else SyncConnectionStatus.OFFLINE,
                role = role,
                depotId = depotId,
                ownerEmail = ownerEmail,
                errorMessage = null
            )
        }

        session.switchDepotJob = scope.launch {
            val sessionUid = session.activeUid ?: return@launch
            val shouldContinue = forceAndMergeCoordinatorProvider().prepareLocalStorageForDepotSwitch(
                sessionUid = sessionUid,
                depotId = depotId,
                role = role,
                previousDepot = previousDepot,
                previousRole = previousRole,
                isStillActiveSession = { session.activeUid == sessionUid && session.activeDepotId == depotId }
            )
            if (!shouldContinue) return@launch
            prefs.edit()
                .putString(keyLastDepotId, depotId)
                .putString(keyLastOwnerUid, sessionUid)
                .apply()

            val firestore = firestoreProvider()
            val uid = sessionUid

            membershipAndProfileSync.syncResolvedUserRoleInBackground(scope, firestore, uid, role)

            if (role == DepotRole.OWNER) {
                if (session.activeUid != sessionUid || session.activeDepotId != depotId) return@launch
                try {
                    withTimeout(10_000L) {
                        membershipAndProfileSync.ensureDepotAndStaffLinks(firestore, depotId, uid, session.activeEmail)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppLogger.w(TAG, "Deferred depot metadata sync: ${e.message}")
                }
            }

            if (session.activeUid != sessionUid || session.activeDepotId != depotId) return@launch
            attachDepotDocListener(firestore, depotId, uid, role)
            listenerManager.attachDepotListeners(firestore, depotId, role)
            if (role == DepotRole.OWNER && profileStore.hasPendingSync(uid) && checkIsOnline()) {
                try {
                    membershipAndProfileSync.pushProfileToCloudInternal(
                        firestore = firestore,
                        uid = uid,
                        depotId = depotId,
                        profile = profileStore.currentProfile()
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppLogger.w(TAG, "Pending profile flush deferred: ${e.message}")
                }
            }
            onFlushPendingQueueInternal()
        }
    }

    fun scheduleAutoRetry() {
        if (session.activeUid == null || session.activeDepotId.isBlank() || isOfflineLocalSession()) return
        if (isTerminalBlockingStatus(state.value.status)) return
        val maxAttempts = state.value.maxAutoRetryAttempts
        if (session.autoRetryCount >= maxAttempts || session.autoRetryJob?.isActive == true) return
        session.autoRetryCount++
        val delayMs = SyncBatchHelper.computeRetryDelayMs(session.autoRetryCount)
        state.update {
            it.copy(
                autoRetryAttempt = session.autoRetryCount,
                isAutoRetryScheduled = true
            )
        }
        session.autoRetryJob = scope.launch {
            try {
                delay(delayMs)
                val uid = session.activeUid ?: return@launch
                val depotId = session.activeDepotId.ifBlank { return@launch }
                if (!checkIsOnline()) return@launch
                val firestore = firestoreProvider()
                if (session.activeRole == DepotRole.OWNER) {
                    try {
                        withTimeout(10_000L) {
                            membershipAndProfileSync.ensureDepotAndStaffLinks(firestore, depotId, uid, session.activeEmail)
                        }
                    } catch (e: Exception) {
                        AppLogger.w(TAG, "Auto-retry depot init failed: ${e.message}")
                    }
                }
                val expected = expectedCollectionsForRole(session.activeRole)
                val needsAttachAll = listenerManager.collectionListeners.isEmpty()
                if (needsAttachAll) {
                    listenerManager.attachDepotListeners(firestore, depotId, session.activeRole)
                } else if (listenerManager.failedCollections.isNotEmpty()) {
                    val toRetry = listenerManager.failedCollections.filter { it in expected }
                    if (toRetry.isNotEmpty()) {
                        listenerManager.failedCollections.removeAll(toRetry.toSet())
                        listenerManager.attachMissingCollectionListeners(firestore, depotId, session.activeRole, toRetry)
                    }
                }
                onFlushPendingQueueInternal()
            } finally {
                state.update { it.copy(isAutoRetryScheduled = false) }
            }
        }
    }

    suspend fun retryFailedSyncItems(): Int {
        val failedItems = db.failedSyncDao().getAllFailed()
        if (failedItems.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val reEnqueued = failedItems.mapIndexed { idx, item ->
            PendingSyncEntity(
                collectionName = item.collectionName,
                syncId = item.syncId,
                operation = item.operation,
                updatedAt = maxOf(item.updatedAt, now + idx)
            )
        }
        db.pendingSyncDao().enqueueAll(reEnqueued)
        db.failedSyncDao().deleteAll()
        onClearPermissionDeniedAttempts()
        onScheduleFlush(100L)
        return reEnqueued.size
    }

    suspend fun dismissFailedSyncItems(): Int {
        val count = db.failedSyncDao().getFailedCount()
        if (count == 0) return 0
        db.failedSyncDao().deleteAll()
        onClearPermissionDeniedAttempts()
        state.update {
            val nextStatus = if (it.status == SyncConnectionStatus.ERROR &&
                it.pendingCount == 0 &&
                it.isOnline &&
                listenerManager.collectionListeners.isNotEmpty()
            ) {
                SyncConnectionStatus.LIVE
            } else {
                it.status
            }
            it.copy(
                failedCount = 0,
                failedByCollection = emptyMap(),
                status = nextStatus,
                errorMessage = if (nextStatus == SyncConnectionStatus.LIVE) null else it.errorMessage
            )
        }
        return count
    }

    private fun attachUserProfileListener(uid: String) {
        session.userProfileListener?.remove()
        val firestore = firestoreProvider()
        session.userProfileListener = RealtimeSyncEngineSupport.attachUserProfileListener(
            firestore = firestore,
            uid = uid,
            profileStore = profileStore,
            membershipAndProfileSync = membershipAndProfileSync,
            scope = scope,
            activeUidProvider = { session.activeUid },
            activeRoleProvider = { session.activeRole },
            activeDepotIdProvider = { session.activeDepotId },
            lastDepotMirroredTierProvider = { session.lastDepotMirroredTier },
            checkIsOnline = checkIsOnline,
            onReplaceProfileSyncJob = { newJob ->
                session.profileSyncJob?.cancel()
                session.profileSyncJob = newJob
            }
        )
    }

    private fun attachDepotDocListener(
        firestore: FirebaseFirestore,
        depotId: String,
        uid: String,
        role: DepotRole
    ) {
        session.depotDocListener?.remove()
        session.depotDocListener = RealtimeSyncEngineSupport.attachDepotDocListener(
            firestore = firestore,
            depotId = depotId,
            uid = uid,
            role = role,
            profileStore = profileStore,
            activeUidProvider = { session.activeUid },
            activeDepotIdProvider = { session.activeDepotId },
            onUpdateLastDepotMirroredTier = { mirrored -> session.lastDepotMirroredTier = mirrored }
        )
    }

    companion object {
        private const val TAG = "RealtimeSyncSession"
    }
}
