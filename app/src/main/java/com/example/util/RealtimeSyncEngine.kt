package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.room.withTransaction
import com.example.BuildConfig
import com.example.R
import com.example.data.database.AppDatabase
import com.example.data.entity.DepotProfile
import com.example.data.entity.PendingSyncEntity
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

class RealtimeSyncEngine(
    private val context: Context,
    private val db: AppDatabase,
    private val firestoreProvider: () -> FirebaseFirestore = {
        val dbId = context.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    },
    val profileStore: DepotProfileStore = DepotProfileStore(context)
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = LegacyStorageMigrator.getMigratedSharedPreferences(
        context = context,
        newPrefsName = PREFS_NAME,
        legacyPrefsName = LEGACY_PREFS_NAME
    )
    private val applyMutex = Mutex()
    private val flushMutex = Mutex()

    private val deltaCursorStore = SyncDeltaCursorStore(prefs)
    private val documentMapper = FirestoreDocumentMapper(db)
    private val pendingSyncSupport = PendingSyncSupport(db, prefs)

    val offlineSessionManager: OfflineSessionManager = OfflineSessionManager(context)

    private val _state = MutableStateFlow(RealtimeSyncState())
    val state: StateFlow<RealtimeSyncState> = _state.asStateFlow()

    private val _offlineMergeMessage = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val offlineMergeMessage: SharedFlow<String> = _offlineMergeMessage.asSharedFlow()

    /**
     * Mengembalikan true apabila mesin sinkronisasi sedang berjalan dalam Mode Offline lokal tanpa akun Google.
     */
    fun isOfflineLocalSession(): Boolean = activeUid == OfflineSessionManager.OFFLINE_LOCAL_UID

    @Volatile
    private var activeUid: String? = null
    @Volatile
    private var activeEmail: String = ""
    @Volatile
    private var activeDisplayName: String = ""
    @Volatile
    private var activeDepotId: String = ""
    @Volatile
    private var activeRole: DepotRole = DepotRole.OWNER
    @Volatile
    private var hasSeededInitialOwnerPush: Boolean = false
    @Volatile
    private var lastDepotMirroredTier: String? = null

    private val membershipAndProfileSync = DepotMembershipAndProfileSync(
        db = db,
        profileStore = profileStore,
        pendingSyncSupport = pendingSyncSupport,
        isOnlineProvider = { checkIsOnline() },
        activeUidProvider = { activeUid },
        activeEmailProvider = { activeEmail },
        activeDisplayNameProvider = { activeDisplayName },
        activeRoleProvider = { activeRole },
        onMirroredTierUpdated = { tier -> lastDepotMirroredTier = tier }
    )
    private val accountDeletionHelper = AccountDeletionHelper(
        membershipAndProfileSync = membershipAndProfileSync,
        pendingSyncSupport = pendingSyncSupport
    )
    private val snapshotApplier = SnapshotApplierAndReconciler(
        db = db,
        documentMapper = documentMapper,
        applyMutex = applyMutex,
        activeRoleProvider = { activeRole }
    )

    private val listenerManager: SyncCollectionListenerManager = SyncCollectionListenerManager(
        scope = scope,
        applyMutex = applyMutex,
        state = _state,
        pendingSyncSupport = pendingSyncSupport,
        activeUidProvider = { activeUid },
        activeDepotIdProvider = { activeDepotId },
        activeRoleProvider = { activeRole },
        isOfflineLocalSession = { isOfflineLocalSession() },
        checkIsOnline = { checkIsOnline() },
        expectedCollectionsForRole = { role -> expectedCollectionsForRole(role) },
        isTerminalBlockingStatus = { status -> isTerminalBlockingStatus(status) },
        friendlyError = { e -> friendlyError(e) },
        getDeltaCursor = { depotId, col -> getDeltaCursor(depotId, col) },
        advanceDeltaCursor = { depotId, col, docs, fromCache, markInit ->
            advanceDeltaCursor(depotId, col, docs, fromCache, markInit)
        },
        applySnapshotsInOrder = { batch, seedDefault ->
            applySnapshotsInOrder(batch, seedDefault)
        },
        applyChangedDocuments = { col, changes ->
            applyChangedDocuments(col, changes)
        },
        hasSeededInitialOwnerPushProvider = { hasSeededInitialOwnerPush },
        onMarkSeededInitialOwnerPush = { hasSeededInitialOwnerPush = true },
        lastOwnerUidKey = KEY_LAST_OWNER_UID,
        onFlushPendingQueue = { flushPendingQueueInternal() },
        onResetAutoRetryCount = { autoRetryCount = 0 },
        onScheduleAutoRetry = { scheduleAutoRetry() }
    )

    private val roleResolver: SyncRoleAndAuthResolver = SyncRoleAndAuthResolver(
        prefs = prefs,
        offlineSessionManager = offlineSessionManager,
        membershipAndProfileSync = membershipAndProfileSync,
        state = _state,
        activeUidProvider = { activeUid },
        activeEmailProvider = { activeEmail },
        activeDisplayNameProvider = { activeDisplayName },
        activeDepotIdProvider = { activeDepotId },
        activeRoleProvider = { activeRole },
        hasActiveCollectionListeners = { listenerManager.collectionListeners.isNotEmpty() },
        checkIsOnline = { checkIsOnline() },
        onSwitchToDepot = { depotId, role, ownerEmail -> switchToDepot(depotId, role, ownerEmail) },
        onTransitionToRevoked = { uid, depotId, ownerEmail -> transitionToRevoked(uid, depotId, ownerEmail) },
        onSetAwaitingRoleConfirmation = {
            listenerManager.detachCollectionListeners()
            activeDepotId = ""
            activeRole = DepotRole.STAFF
        },
        keyConfirmedOwner = { uid -> keyConfirmedOwner(uid) },
        keyLastRole = { uid -> keyLastRole(uid) },
        keyLastDepot = { uid -> keyLastDepot(uid) },
        keyLastOwnerEmail = { uid -> keyLastOwnerEmail(uid) },
        keyLastDepotId = KEY_LAST_DEPOT_ID
    )

    private val flushCoordinator: SyncQueueFlushCoordinator = SyncQueueFlushCoordinator(
        context = context,
        db = db,
        scope = scope,
        flushMutex = flushMutex,
        state = _state,
        profileStore = profileStore,
        documentMapper = documentMapper,
        pendingSyncSupport = pendingSyncSupport,
        membershipAndProfileSync = membershipAndProfileSync,
        firestoreProvider = firestoreProvider,
        checkIsOnline = { checkIsOnline() },
        activeUidProvider = { activeUid },
        activeEmailProvider = { activeEmail },
        activeDepotIdProvider = { activeDepotId },
        activeRoleProvider = { activeRole },
        hasActiveCollectionListeners = { listenerManager.collectionListeners.isNotEmpty() },
        isTerminalBlockingStatus = { status -> isTerminalBlockingStatus(status) },
        collectionDisplayLabel = { col -> collectionDisplayLabel(col) },
        friendlyError = { e -> friendlyError(e) },
        onResetAutoRetryCount = { autoRetryCount = 0 },
        onScheduleAutoRetry = { scheduleAutoRetry() },
        onRecheckStaffConnection = { recheckStaffConnection() }
    )

    private val actionDelegate: RealtimeSyncActionDelegate = RealtimeSyncActionDelegate(
        context = context,
        db = db,
        prefs = prefs,
        profileStore = profileStore,
        offlineSessionManager = offlineSessionManager,
        membershipAndProfileSync = membershipAndProfileSync,
        accountDeletionHelper = accountDeletionHelper,
        roleResolver = roleResolver,
        listenerManager = listenerManager,
        state = _state,
        firestoreProvider = firestoreProvider,
        checkIsOnline = { checkIsOnline() },
        isOfflineLocalSession = { isOfflineLocalSession() },
        keyLastOwnerUid = KEY_LAST_OWNER_UID,
        keyLastDepotId = KEY_LAST_DEPOT_ID
    )

    private var staffLinkListener: ListenerRegistration? = null
    private var userProfileListener: ListenerRegistration? = null
    private var depotDocListener: ListenerRegistration? = null
    private var lastStaffLinkSnapshot: DocumentSnapshot? = null
    private var pendingObserverJob: Job? = null
    private var roleResolveJob: Job? = null
    private var switchDepotJob: Job? = null
    private var userTouchJob: Job? = null
    private var profileSyncJob: Job? = null
    private var flushJob: Job? = null
    private var debouncedPushJob: Job? = null
    private var autoRetryJob: Job? = null
    private var autoRetryCount: Int = 0
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private fun isTerminalBlockingStatus(status: SyncConnectionStatus): Boolean {
        return status == SyncConnectionStatus.REVOKED ||
            status == SyncConnectionStatus.AWAITING_ROLE_CONFIRMATION
    }

    private fun keyConfirmedOwner(uid: String): String = "${KEY_CONFIRMED_OWNER_PREFIX}$uid"
    private fun keyLastRole(uid: String): String = "${KEY_LAST_ROLE_PREFIX}$uid"
    private fun keyLastDepot(uid: String): String = "${KEY_LAST_DEPOT_UID_PREFIX}$uid"
    private fun keyLastOwnerEmail(uid: String): String = "${KEY_LAST_OWNER_EMAIL_PREFIX}$uid"

    /**
     * Memulai Mode Offline lokal tanpa akun Google sehingga seluruh operasional kasir, pelanggan,
     * dan pembukuan tetap berjalan penuh di Room serta ditandai siap digabung saat login Google nanti.
     */
    fun startOfflineLocal(displayName: String? = null) {
        val offlineUid = OfflineSessionManager.OFFLINE_LOCAL_UID
        if (activeUid == offlineUid && activeDepotId == OfflineSessionManager.OFFLINE_LOCAL_DEPOT_ID) {
            offlineSessionManager.setOfflineModeActive(true)
            return
        }
        stop()

        activeUid = offlineUid
        activeEmail = ""
        activeDisplayName = displayName?.trim().orEmpty().ifBlank { "Pemilik Offline" }.take(120)
        activeDepotId = OfflineSessionManager.OFFLINE_LOCAL_DEPOT_ID
        activeRole = DepotRole.OWNER
        hasSeededInitialOwnerPush = false

        val appVersion = BuildConfig.VERSION_NAME.take(40)
        profileStore.loadForUser(
            uid = offlineUid,
            email = "",
            googleDisplayName = activeDisplayName,
            appVersion = appVersion,
            defaultRole = DepotProfile.ROLE_OWNER
        )

        prefs.edit()
            .putString(KEY_LAST_OWNER_UID, offlineUid)
            .putString(KEY_LAST_DEPOT_ID, OfflineSessionManager.OFFLINE_LOCAL_DEPOT_ID)
            .apply()
        offlineSessionManager.setOfflineModeActive(true)
        offlineSessionManager.setHasPendingOfflineMerge(true)
        offlineSessionManager.saveLastSession(
            uid = offlineUid,
            email = "",
            displayName = activeDisplayName,
            isOfflineLocal = true,
            role = DepotRole.OWNER
        )

        val initialOnline = checkIsOnline()
        _state.update {
            it.copy(
                status = SyncConnectionStatus.OFFLINE,
                role = DepotRole.OWNER,
                depotId = OfflineSessionManager.OFFLINE_LOCAL_DEPOT_ID,
                ownerEmail = "",
                isOnline = initialOnline,
                errorMessage = null
            )
        }

        registerNetworkCallback()
        observePendingQueue()

        scope.launch {
            validateAndPruneOfflineQueue()
            if (activeUid != offlineUid) return@launch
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

    /**
     * Memulai sinkronisasi real-time depot sekaligus memuat profil offline dan mencatat pendaftar
     * ke `users/{uid}` di latar belakang tanpa menghambat pengguna masuk ke aplikasi.
     * Jika terdapat sesi Mode Offline sebelumnya, data lokal dipertahankan untuk digabungkan ke akun Google.
     */
    fun start(uid: String, email: String?, displayName: String? = null) {
        val cleanEmail = email?.trim()?.lowercase().orEmpty()
        val cleanDisplayName = displayName?.trim().orEmpty().take(120)
        if (activeUid == uid && activeEmail == cleanEmail && staffLinkListener != null) {
            if (cleanDisplayName.isNotBlank() && activeDisplayName != cleanDisplayName) {
                activeDisplayName = cleanDisplayName
            }
            return
        }
        stop()

        offlineSessionManager.setOfflineModeActive(false)
        activeUid = uid
        activeEmail = cleanEmail
        activeDisplayName = cleanDisplayName
        hasSeededInitialOwnerPush = false

        val appVersion = BuildConfig.VERSION_NAME.take(40)
        val previousOwnerUid = prefs.getString(KEY_LAST_OWNER_UID, null)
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
        _state.update {
            it.copy(
                status = if (initialOnline) SyncConnectionStatus.CONNECTING else SyncConnectionStatus.OFFLINE,
                isOnline = initialOnline
            )
        }

        registerNetworkCallback()
        observePendingQueue()
        attachUserProfileListener(uid)
        userTouchJob?.cancel()
        userTouchJob = scope.launch {
            membershipAndProfileSync.touchUserProfileDocument(
                firestore = firestoreProvider(),
                uid = uid,
                email = cleanEmail,
                googleDisplayName = cleanDisplayName,
                appVersion = appVersion
            )
        }

        scope.launch {
            validateAndPruneOfflineQueue()
            if (activeUid != uid) return@launch

            if (shouldPreserveOfflineMerge) {
                prefs.edit().putString(KEY_LAST_OWNER_UID, uid).apply()
                continueStart(uid, cleanEmail)
            } else if (!previousOwnerUid.isNullOrBlank() && previousOwnerUid != uid) {
                _state.update { it.copy(isSwitchingOwner = true) }
                val wiped = try {
                    clearLocalDataInternal()
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppLogger.e(TAG, "Gagal menghapus data pemilik sebelumnya", e)
                    false
                }
                if (activeUid != uid) return@launch
                if (!wiped) {
                    _state.update {
                        it.copy(
                            isSwitchingOwner = false,
                            status = SyncConnectionStatus.ERROR,
                            errorMessage = "Belum berhasil membersihkan data akun sebelumnya. Coba masuk ulang ya."
                        )
                    }
                    return@launch
                }
                prefs.edit().putString(KEY_LAST_OWNER_UID, uid).apply()
                _state.update { it.copy(isSwitchingOwner = false) }
                continueStart(uid, cleanEmail)
            } else {
                if (previousOwnerUid.isNullOrBlank()) {
                    prefs.edit().putString(KEY_LAST_OWNER_UID, uid).apply()
                }
                continueStart(uid, cleanEmail)
            }
        }
    }

    internal suspend fun validateAndPruneOfflineQueue() {
        pendingSyncSupport.validateAndPruneOfflineQueue()
    }

    internal suspend fun <T> withRetry(
        maxAttempts: Int = 3,
        initialDelay: Long = 1000L,
        block: suspend () -> T
    ): T = pendingSyncSupport.withRetry(maxAttempts, initialDelay, block)

    private fun continueStart(uid: String, cleanEmail: String) {
        if (activeUid != uid) return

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
        staffLinkListener = firestore.document(staffLinkPath)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, staffLinkPath)
                    roleResolveJob?.cancel()
                    roleResolveJob = scope.launch {
                        roleResolver.resolveAndApplyDepotRole(firestore, uid, cleanEmail, null)
                    }
                    return@addSnapshotListener
                }

                lastStaffLinkSnapshot = snapshot
                roleResolveJob?.cancel()
                roleResolveJob = scope.launch {
                    roleResolver.resolveAndApplyDepotRole(firestore, uid, cleanEmail, snapshot)
                }
            }
    }

    private fun transitionToRevoked(uid: String, targetDepotId: String, ownerEmail: String) {
        val wasRevoked = _state.value.status == SyncConnectionStatus.REVOKED
        switchDepotJob?.cancel()
        debouncedPushJob?.cancel()
        flushJob?.cancel()
        autoRetryJob?.cancel()
        profileSyncJob?.cancel()
        depotDocListener?.remove()
        depotDocListener = null
        roleResolver.clearResolvedRoleCache(uid)
        listenerManager.detachCollectionListeners()
        activeDepotId = ""
        activeRole = DepotRole.STAFF
        _state.update {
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
                clearLocalDataInternal(preserveAutoBackupOnPending = false)
                ExportHelper.deleteAutoBackup(context)
            }
        }
    }

    /**
     * Dipanggil saat pengguna mengonfirmasi secara eksplisit bahwa akun ini adalah Pemilik Depot baru.
     */
    fun confirmAsNewOwner() {
        val uid = activeUid ?: return
        prefs.edit().putBoolean(keyConfirmedOwner(uid), true).apply()
        switchToDepot(
            depotId = "depot_$uid",
            role = DepotRole.OWNER,
            ownerEmail = activeEmail
        )
    }

    /**
     * Memeriksa ulang apakah akun karyawan sudah didaftarkan oleh Pemilik Depot di Cloud.
     */
    suspend fun recheckStaffConnection(): Boolean =
        actionDelegate.recheckStaffConnection(
            uid = activeUid,
            cleanEmail = activeEmail,
            lastStaffLinkSnapshot = lastStaffLinkSnapshot,
            onUpdateLastSnapshot = { snap -> lastStaffLinkSnapshot = snap }
        )

    /**
     * Mengubah akun yang sebelumnya terlanjur masuk sebagai Pemilik bayangan menjadi mode Karyawan,
     * menghapus klaim `staff_links` bayangan di Cloud, membersihkan data lokal, dan mencari depot Pemilik asli.
     */
    suspend fun switchToStaffWaitingMode(): Boolean =
        actionDelegate.switchToStaffWaitingMode(
            uid = activeUid,
            onResetLocalRoleState = {
                activeDepotId = ""
                activeRole = DepotRole.STAFF
            },
            onClearLocalDataInternal = { clearLocalDataInternal() },
            onRecheckStaffConnection = { recheckStaffConnection() }
        )

    /**
     * Memaksa pembaruan dokumen depot (`memberEmails`) dan klaim ulang `staff_links`
     * segera setelah Pemilik menambah, mengubah, atau menghapus data kurir.
     */
    suspend fun syncStaffLinksNow() =
        actionDelegate.syncStaffLinksNow(
            uid = activeUid,
            activeRole = activeRole,
            activeDepotId = activeDepotId,
            activeEmail = activeEmail,
            onScheduleFlush = { delayMs -> scheduleFlush(delayMs = delayMs) }
        )

    fun stop() {
        listenerManager.incrementGeneration()
        staffLinkListener?.remove()
        staffLinkListener = null
        userProfileListener?.remove()
        userProfileListener = null
        depotDocListener?.remove()
        depotDocListener = null
        lastStaffLinkSnapshot = null
        roleResolveJob?.cancel()
        roleResolveJob = null
        switchDepotJob?.cancel()
        switchDepotJob = null
        userTouchJob?.cancel()
        userTouchJob = null
        profileSyncJob?.cancel()
        profileSyncJob = null
        listenerManager.detachCollectionListeners()
        pendingObserverJob?.cancel()
        pendingObserverJob = null
        flushJob?.cancel()
        flushJob = null
        debouncedPushJob?.cancel()
        debouncedPushJob = null
        autoRetryJob?.cancel()
        autoRetryJob = null
        autoRetryCount = 0
        flushCoordinator.clearPermissionDeniedAttempts()
        unregisterNetworkCallback()
        activeUid = null
        activeDisplayName = ""
        activeDepotId = ""
        hasSeededInitialOwnerPush = false
        lastDepotMirroredTier = null
        listenerManager.clearCachedSnapshots()
        profileStore.clearActiveSession()
        _state.value = RealtimeSyncState(
            sessionReads = _state.value.sessionReads,
            sessionWrites = _state.value.sessionWrites
        )
    }

    /**
     * Mencoba mengirim seluruh antrean lokal (`pending_sync` + profil) sebelum keluar akun atau pindah peran.
     * Mengembalikan jumlah item antrean yang masih tersisa setelah upaya flush selesai.
     */
    suspend fun flushPendingBeforeSignOut(timeoutMs: Long = 10_000L): Int =
        actionDelegate.flushPendingBeforeSignOut(
            uid = activeUid,
            depotId = activeDepotId,
            activeRole = activeRole,
            timeoutMs = timeoutMs,
            onFlushPendingQueueInternal = { targetDepotId, targetRole ->
                flushPendingQueueInternal(targetDepotId = targetDepotId, targetRole = targetRole)
            }
        )

    /**
     * Menghapus seluruh data lokal. Dipakai saat logout dan saat pemilik akun berganti,
     * supaya data depot lama tidak pernah tercampur dengan depot baru.
     * Sebelum menghapus, otomatis membuat snapshot cadangan JSON lokal bila masih ada antrean tertunda.
     */
    suspend fun clearLocalData() {
        clearLocalDataInternal(preserveAutoBackupOnPending = true)
        offlineSessionManager.clearAll()
        profileStore.clearProfile(OfflineSessionManager.OFFLINE_LOCAL_UID)
        prefs.edit()
            .remove(KEY_LAST_OWNER_UID)
            .remove(KEY_LAST_DEPOT_ID)
            .apply()
        profileStore.clearActiveSession()
        _state.value = RealtimeSyncState(
            sessionReads = _state.value.sessionReads,
            sessionWrites = _state.value.sessionWrites
        )
    }

    /**
     * Menghapus data profil pengguna (`users/{uid}`), tautan staf (`staff_links`), dan dokumen depot beserta
     * seluruh subkoleksinya (bila berperan sebagai Pemilik Depot) di Cloud Firestore secara fail-fast,
     * lalu membersihkan seluruh data lokal hanya apabila penghapusan cloud berhasil sepenuhnya.
     */
    suspend fun deleteCloudAccountAndLocalData(uid: String): Result<Unit> =
        actionDelegate.deleteCloudAccountAndLocalData(
            uid = uid,
            activeEmail = activeEmail,
            activeDepotId = activeDepotId,
            activeRole = activeRole,
            onClearLocalData = { clearLocalData() },
            onStopEngine = { stop() },
            onClearLocalDataInternalNoBackup = { clearLocalDataInternal(preserveAutoBackupOnPending = false) }
        )

    private suspend fun clearLocalDataInternal(preserveAutoBackupOnPending: Boolean = true) {
        RealtimeSyncEngineSupport.clearLocalDataInternal(
            context = context,
            db = db,
            profileStore = profileStore,
            listenerManager = listenerManager,
            clearAllDeltaCursors = { clearAllDeltaCursors() },
            preserveAutoBackupOnPending = preserveAutoBackupOnPending
        )
    }

    fun scheduleFlush(delayMs: Long = 250L) {
        if (activeUid == null || activeDepotId.isBlank() || isOfflineLocalSession()) return
        if (isTerminalBlockingStatus(_state.value.status)) return
        flushJob?.cancel()
        flushJob = scope.launch {
            delay(delayMs)
            flushPendingQueueInternal()
        }
    }

    fun retryPendingQueueNow() {
        autoRetryCount = 0
        autoRetryJob?.cancel()
        _state.update { it.copy(autoRetryAttempt = 0, isAutoRetryScheduled = false, errorMessage = null) }
        scheduleFlush(delayMs = 50L)
    }

    private fun expectedCollectionsForRole(role: DepotRole): List<String> =
        RealtimeSyncEngineSupport.expectedCollectionsForRole(role)

    private fun collectionDisplayLabel(colName: String): String =
        RealtimeSyncEngineSupport.collectionDisplayLabel(context, colName)

    private fun scheduleAutoRetry() {
        if (activeUid == null || activeDepotId.isBlank() || isOfflineLocalSession()) return
        if (isTerminalBlockingStatus(_state.value.status)) return
        val maxAttempts = _state.value.maxAutoRetryAttempts
        if (autoRetryCount >= maxAttempts || autoRetryJob?.isActive == true) return
        autoRetryCount++
        val delayMs = SyncBatchHelper.computeRetryDelayMs(autoRetryCount)
        _state.update {
            it.copy(
                autoRetryAttempt = autoRetryCount,
                isAutoRetryScheduled = true
            )
        }
        autoRetryJob = scope.launch {
            try {
                delay(delayMs)
                val uid = activeUid ?: return@launch
                val depotId = activeDepotId.ifBlank { return@launch }
                if (!checkIsOnline()) return@launch
                val firestore = firestoreProvider()
                if (activeRole == DepotRole.OWNER) {
                    try {
                        withTimeout(10_000L) {
                            membershipAndProfileSync.ensureDepotAndStaffLinks(firestore, depotId, uid, activeEmail)
                        }
                    } catch (e: Exception) {
                        AppLogger.w(TAG, "Auto-retry depot init failed: ${e.message}")
                    }
                }
                val expected = expectedCollectionsForRole(activeRole)
                val needsAttachAll = listenerManager.collectionListeners.isEmpty()
                if (needsAttachAll) {
                    listenerManager.attachDepotListeners(firestore, depotId, activeRole)
                } else if (listenerManager.failedCollections.isNotEmpty()) {
                    val toRetry = listenerManager.failedCollections.filter { it in expected }
                    if (toRetry.isNotEmpty()) {
                        listenerManager.failedCollections.removeAll(toRetry.toSet())
                        listenerManager.attachMissingCollectionListeners(firestore, depotId, activeRole, toRetry)
                    }
                }
                flushPendingQueueInternal()
            } finally {
                _state.update { it.copy(isAutoRetryScheduled = false) }
            }
        }
    }

    private val forceAndMergeCoordinator: SyncForceAndMergeCoordinator by lazy {
        SyncForceAndMergeCoordinator(
            context = context,
            db = db,
            prefs = prefs,
            profileStore = profileStore,
            offlineSessionManager = offlineSessionManager,
            pendingSyncSupport = pendingSyncSupport,
            membershipAndProfileSync = membershipAndProfileSync,
            listenerManager = listenerManager,
            state = _state,
            offlineMergeMessage = _offlineMergeMessage,
            lastOwnerUidKey = KEY_LAST_OWNER_UID,
            checkIsOnline = { checkIsOnline() },
            expectedCollectionsForRole = { role -> expectedCollectionsForRole(role) },
            collectionDisplayLabel = { col -> collectionDisplayLabel(col) },
            friendlyError = { e -> friendlyError(e) },
            flushPendingQueue = { targetDepot, targetRole ->
                flushPendingQueueInternal(targetDepotId = targetDepot, targetRole = targetRole)
            },
            applySnapshotsInOrder = { fullSnapshots, seedDefault, reconcileDeletes ->
                applySnapshotsInOrder(
                    snapshotsByCollection = fullSnapshots,
                    seedDefaultPerawatanIfEmpty = seedDefault,
                    reconcileHardDeletes = reconcileDeletes
                )
            },
            advanceDeltaCursor = { depotId, col, docs, fromCache, markInit ->
                advanceDeltaCursor(depotId, col, docs, fromCache, markInit)
            },
            clearDeltaCursorsForDepot = { depotId -> clearDeltaCursorsForDepot(depotId) },
            hasAnyLocalCoreData = { hasAnyLocalCoreData() },
            onScheduleAutoRetry = { scheduleAutoRetry() }
        )
    }

    suspend fun forceSyncNow(
        pushLocalFirst: Boolean = true,
        forceReenqueueAll: Boolean = false
    ): Result<SyncSummary> {
        val uid = activeUid ?: return Result.failure(IllegalStateException("Belum masuk ke akun Google nih"))
        val depotId = activeDepotId.ifBlank { "depot_$uid" }
        val firestore = firestoreProvider()
        autoRetryCount = 0
        autoRetryJob?.cancel()
        return forceAndMergeCoordinator.executeForceSyncNow(
            firestore = firestore,
            uid = uid,
            depotId = depotId,
            activeRole = activeRole,
            activeEmail = activeEmail,
            pushLocalFirst = pushLocalFirst,
            forceReenqueueAll = forceReenqueueAll
        )
    }

    private fun switchToDepot(
        depotId: String,
        role: DepotRole,
        ownerEmail: String
    ) {
        if (activeDepotId == depotId &&
            activeRole == role &&
            listenerManager.collectionListeners.isNotEmpty() &&
            listenerManager.failedCollections.isEmpty()
        ) {
            return
        }
        switchDepotJob?.cancel()
        profileSyncJob?.cancel()
        depotDocListener?.remove()
        depotDocListener = null
        listenerManager.detachCollectionListeners()
        listenerManager.clearCachedSnapshots()
        hasSeededInitialOwnerPush = false

        val previousDepot = prefs.getString(KEY_LAST_DEPOT_ID, null)
        val previousRole = activeRole
        activeDepotId = depotId
        activeRole = role
        activeUid?.let { uid ->
            val roleStr = if (role == DepotRole.STAFF) DepotProfile.ROLE_STAFF else DepotProfile.ROLE_OWNER
            profileStore.updateRole(uid, roleStr)
        }

        _state.update {
            it.copy(
                status = if (it.isOnline) SyncConnectionStatus.SYNCING else SyncConnectionStatus.OFFLINE,
                role = role,
                depotId = depotId,
                ownerEmail = ownerEmail,
                errorMessage = null
            )
        }

        switchDepotJob = scope.launch {
            val sessionUid = activeUid ?: return@launch
            val shouldContinue = forceAndMergeCoordinator.prepareLocalStorageForDepotSwitch(
                sessionUid = sessionUid,
                depotId = depotId,
                role = role,
                previousDepot = previousDepot,
                previousRole = previousRole,
                isStillActiveSession = { activeUid == sessionUid && activeDepotId == depotId }
            )
            if (!shouldContinue) return@launch
            prefs.edit()
                .putString(KEY_LAST_DEPOT_ID, depotId)
                .putString(KEY_LAST_OWNER_UID, sessionUid)
                .apply()

            val firestore = firestoreProvider()
            val uid = sessionUid

            membershipAndProfileSync.syncResolvedUserRoleInBackground(scope, firestore, uid, role)

            if (role == DepotRole.OWNER) {
                if (activeUid != sessionUid || activeDepotId != depotId) return@launch
                try {
                    withTimeout(10_000L) {
                        membershipAndProfileSync.ensureDepotAndStaffLinks(firestore, depotId, uid, activeEmail)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppLogger.w(TAG, "Deferred depot metadata sync: ${e.message}")
                }
            }

            if (activeUid != sessionUid || activeDepotId != depotId) return@launch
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
            flushPendingQueueInternal()
        }
    }

    private fun observePendingQueue() {
        pendingObserverJob?.cancel()
        pendingObserverJob = RealtimeSyncEngineSupport.launchPendingQueueObserver(
            scope = scope,
            db = db,
            profileStore = profileStore,
            state = _state,
            listenerManager = listenerManager,
            activeRoleProvider = { activeRole },
            activeDepotIdProvider = { activeDepotId },
            isOfflineLocalSession = { isOfflineLocalSession() },
            checkIsOnline = { checkIsOnline() },
            onRequestDebouncedPush = { requestDebouncedPush() }
        )
    }

    fun requestDebouncedPush(delayMillis: Long = 800L) {
        val uid = activeUid ?: return
        if (uid == OfflineSessionManager.OFFLINE_LOCAL_UID) return
        val depotId = activeDepotId.ifBlank { return }
        if (!checkIsOnline()) return
        if (isTerminalBlockingStatus(_state.value.status)) return

        debouncedPushJob?.cancel()
        debouncedPushJob = scope.launch {
            delay(delayMillis)
            if (activeUid == uid && activeDepotId == depotId && checkIsOnline() && !isTerminalBlockingStatus(_state.value.status)) {
                flushPendingQueueInternal()
            }
        }
    }

    private suspend fun applySnapshotsInOrder(
        snapshotsByCollection: Map<String, List<DocumentSnapshot>>,
        seedDefaultPerawatanIfEmpty: Boolean,
        reconcileHardDeletes: Boolean = false
    ) = snapshotApplier.applySnapshotsInOrder(
        snapshotsByCollection = snapshotsByCollection,
        seedDefaultPerawatanIfEmpty = seedDefaultPerawatanIfEmpty,
        reconcileHardDeletes = reconcileHardDeletes
    )

    private suspend fun applyChangedDocuments(colName: String, changes: List<DocumentChange>) =
        snapshotApplier.applyChangedDocuments(colName, changes)

    internal fun extractCloudTimestamp(doc: DocumentSnapshot): Long =
        documentMapper.extractCloudTimestamp(doc)

    private suspend fun flushPendingQueueInternal(
        targetDepotId: String = activeDepotId,
        targetRole: DepotRole = activeRole
    ) = flushCoordinator.flushPendingQueueInternal(targetDepotId, targetRole)

    private fun attachUserProfileListener(uid: String) {
        userProfileListener?.remove()
        val firestore = firestoreProvider()
        userProfileListener = RealtimeSyncEngineSupport.attachUserProfileListener(
            firestore = firestore,
            uid = uid,
            profileStore = profileStore,
            membershipAndProfileSync = membershipAndProfileSync,
            scope = scope,
            activeUidProvider = { activeUid },
            activeRoleProvider = { activeRole },
            activeDepotIdProvider = { activeDepotId },
            lastDepotMirroredTierProvider = { lastDepotMirroredTier },
            checkIsOnline = { checkIsOnline() },
            onReplaceProfileSyncJob = { newJob ->
                profileSyncJob?.cancel()
                profileSyncJob = newJob
            }
        )
    }

    private fun attachDepotDocListener(
        firestore: FirebaseFirestore,
        depotId: String,
        uid: String,
        role: DepotRole
    ) {
        depotDocListener?.remove()
        depotDocListener = RealtimeSyncEngineSupport.attachDepotDocListener(
            firestore = firestore,
            depotId = depotId,
            uid = uid,
            role = role,
            profileStore = profileStore,
            activeUidProvider = { activeUid },
            activeDepotIdProvider = { activeDepotId },
            onUpdateLastDepotMirroredTier = { mirrored -> lastDepotMirroredTier = mirrored }
        )
    }

    suspend fun saveDepotProfile(
        ownerName: String,
        depotName: String,
        phoneNumber: String,
        address: String,
        receiptFooter: String
    ): Result<DepotProfile> =
        actionDelegate.saveDepotProfile(
            uid = activeUid,
            activeRole = activeRole,
            activeDepotId = activeDepotId,
            ownerName = ownerName,
            depotName = depotName,
            phoneNumber = phoneNumber,
            address = address,
            receiptFooter = receiptFooter
        )

    private fun registerNetworkCallback() {
        networkCallback = RealtimeSyncEngineSupport.registerNetworkCallback(
            context = context,
            state = _state,
            isOfflineLocalSession = { isOfflineLocalSession() },
            checkIsOnline = { checkIsOnline() },
            onResetAutoRetryCount = { autoRetryCount = 0 },
            onNetworkAvailableReconnect = {
                if (listenerManager.failedCollections.isNotEmpty() && activeUid != null && activeDepotId.isNotBlank()) {
                    scheduleAutoRetry()
                } else {
                    scheduleFlush(delayMs = 150L)
                }
                val uidNow = activeUid
                if (uidNow != null && activeRole == DepotRole.OWNER && activeDepotId.isNotBlank() && profileStore.hasPendingSync(uidNow)) {
                    profileSyncJob?.cancel()
                    profileSyncJob = scope.launch {
                        runCatching {
                            membershipAndProfileSync.pushProfileToCloudInternal(
                                firestore = firestoreProvider(),
                                uid = uidNow,
                                depotId = activeDepotId,
                                profile = profileStore.currentProfile()
                            )
                        }
                    }
                }
            }
        )
    }

    private fun unregisterNetworkCallback() {
        RealtimeSyncEngineSupport.unregisterNetworkCallback(context, networkCallback)
        networkCallback = null
    }

    private fun checkIsOnline(): Boolean =
        RealtimeSyncEngineSupport.checkIsOnline(context)

    private fun friendlyError(e: Exception): String =
        RealtimeSyncEngineSupport.friendlyError(e)

    internal fun getDeltaCursor(depotId: String, colName: String): Timestamp? =
        deltaCursorStore.getDeltaCursor(depotId, colName)

    internal fun advanceDeltaCursor(
        depotId: String,
        colName: String,
        docs: List<DocumentSnapshot>,
        isFromCache: Boolean,
        markInitializedIfEmpty: Boolean = false
    ) = deltaCursorStore.advanceDeltaCursor(depotId, colName, docs, isFromCache, markInitializedIfEmpty)

    internal fun clearDeltaCursorsForDepot(depotId: String) =
        deltaCursorStore.clearDeltaCursorsForDepot(depotId)

    internal fun clearAllDeltaCursors() =
        deltaCursorStore.clearAllDeltaCursors()

    private suspend fun hasAnyLocalCoreData(): Boolean =
        RealtimeSyncEngineSupport.hasAnyLocalCoreData(db)

    companion object {
        private const val TAG = "RealtimeSyncEngine"
        private const val PREFS_NAME = "toya_sync_prefs"
        private const val LEGACY_PREFS_NAME = "santoya_sync_prefs"
        private const val KEY_LAST_DEPOT_ID = "last_depot_id"
        private const val KEY_LAST_OWNER_UID = "last_owner_uid"
        private const val KEY_CONFIRMED_OWNER_PREFIX = "confirmed_owner_"
        private const val KEY_LAST_ROLE_PREFIX = "last_role_"
        private const val KEY_LAST_DEPOT_UID_PREFIX = "last_depot_uid_"
        private const val KEY_LAST_OWNER_EMAIL_PREFIX = "last_owner_email_"

        internal fun isConfirmedAlreadyPersistedOnCloud(
            pending: PendingSyncEntity?,
            docUpdatedAt: Long,
            cloudUpdatedAt: Long,
            isDocDeleted: Boolean,
            hasPendingLocalWrites: Boolean
        ): Boolean = FirestoreDocumentMapper.isConfirmedAlreadyPersistedOnCloud(
            pending = pending,
            docUpdatedAt = docUpdatedAt,
            cloudUpdatedAt = cloudUpdatedAt,
            isDocDeleted = isDocDeleted,
            hasPendingLocalWrites = hasPendingLocalWrites
        )

        internal fun extractLogicalTimestamp(
            docUpdatedAt: Long?,
            serverUpdatedAtMs: Long?
        ): Long = FirestoreDocumentMapper.extractLogicalTimestamp(docUpdatedAt, serverUpdatedAtMs)
    }
}
