package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import com.example.R
import com.example.data.database.AppDatabase
import com.example.data.entity.DepotProfile
import com.example.data.entity.PendingSyncEntity
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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

    private val session = RealtimeSyncSessionState()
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
    fun isOfflineLocalSession(): Boolean = session.activeUid == OfflineSessionManager.OFFLINE_LOCAL_UID

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private val membershipAndProfileSync = DepotMembershipAndProfileSync(
        db = db,
        profileStore = profileStore,
        pendingSyncSupport = pendingSyncSupport,
        isOnlineProvider = { checkIsOnline() },
        activeUidProvider = { session.activeUid },
        activeEmailProvider = { session.activeEmail },
        activeDisplayNameProvider = { session.activeDisplayName },
        activeRoleProvider = { session.activeRole },
        onMirroredTierUpdated = { tier -> session.lastDepotMirroredTier = tier }
    )
    private val accountDeletionHelper = AccountDeletionHelper(
        membershipAndProfileSync = membershipAndProfileSync,
        pendingSyncSupport = pendingSyncSupport
    )
    private val snapshotApplier = SnapshotApplierAndReconciler(
        db = db,
        documentMapper = documentMapper,
        applyMutex = applyMutex,
        activeRoleProvider = { session.activeRole }
    )

    private val listenerManager: SyncCollectionListenerManager = SyncCollectionListenerManager(
        scope = scope,
        applyMutex = applyMutex,
        state = _state,
        pendingSyncSupport = pendingSyncSupport,
        activeUidProvider = { session.activeUid },
        activeDepotIdProvider = { session.activeDepotId },
        activeRoleProvider = { session.activeRole },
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
        hasSeededInitialOwnerPushProvider = { session.hasSeededInitialOwnerPush },
        onMarkSeededInitialOwnerPush = { session.hasSeededInitialOwnerPush = true },
        lastOwnerUidKey = KEY_LAST_OWNER_UID,
        onFlushPendingQueue = { flushPendingQueueInternal() },
        onResetAutoRetryCount = { session.autoRetryCount = 0 },
        onScheduleAutoRetry = { sessionCoordinator.scheduleAutoRetry() }
    )

    private val roleResolver: SyncRoleAndAuthResolver = SyncRoleAndAuthResolver(
        prefs = prefs,
        offlineSessionManager = offlineSessionManager,
        membershipAndProfileSync = membershipAndProfileSync,
        state = _state,
        activeUidProvider = { session.activeUid },
        activeEmailProvider = { session.activeEmail },
        activeDisplayNameProvider = { session.activeDisplayName },
        activeDepotIdProvider = { session.activeDepotId },
        activeRoleProvider = { session.activeRole },
        hasActiveCollectionListeners = { listenerManager.collectionListeners.isNotEmpty() },
        checkIsOnline = { checkIsOnline() },
        onSwitchToDepot = { depotId, role, ownerEmail ->
            sessionCoordinator.switchToDepot(depotId, role, ownerEmail)
        },
        onTransitionToRevoked = { uid, depotId, ownerEmail ->
            sessionCoordinator.transitionToRevoked(uid, depotId, ownerEmail)
        },
        onSetAwaitingRoleConfirmation = {
            listenerManager.detachCollectionListeners()
            session.activeDepotId = ""
            session.activeRole = DepotRole.STAFF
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
        activeUidProvider = { session.activeUid },
        activeEmailProvider = { session.activeEmail },
        activeDepotIdProvider = { session.activeDepotId },
        activeRoleProvider = { session.activeRole },
        hasActiveCollectionListeners = { listenerManager.collectionListeners.isNotEmpty() },
        isTerminalBlockingStatus = { status -> isTerminalBlockingStatus(status) },
        collectionDisplayLabel = { col -> collectionDisplayLabel(col) },
        friendlyError = { e -> friendlyError(e) },
        onResetAutoRetryCount = { session.autoRetryCount = 0 },
        onScheduleAutoRetry = { sessionCoordinator.scheduleAutoRetry() },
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
            onScheduleAutoRetry = { sessionCoordinator.scheduleAutoRetry() }
        )
    }

    private val sessionCoordinator: RealtimeSyncSessionCoordinator by lazy {
        RealtimeSyncSessionCoordinator(
            context = context,
            db = db,
            prefs = prefs,
            scope = scope,
            session = session,
            state = _state,
            profileStore = profileStore,
            offlineSessionManager = offlineSessionManager,
            pendingSyncSupport = pendingSyncSupport,
            membershipAndProfileSync = membershipAndProfileSync,
            listenerManager = listenerManager,
            roleResolver = roleResolver,
            forceAndMergeCoordinatorProvider = { forceAndMergeCoordinator },
            firestoreProvider = firestoreProvider,
            checkIsOnline = { checkIsOnline() },
            isOfflineLocalSession = { isOfflineLocalSession() },
            isTerminalBlockingStatus = { status -> isTerminalBlockingStatus(status) },
            expectedCollectionsForRole = { role -> expectedCollectionsForRole(role) },
            onStopEngine = { stop() },
            onRegisterNetworkCallback = { registerNetworkCallback() },
            onObservePendingQueue = { observePendingQueue() },
            onClearLocalDataInternal = { preserve -> clearLocalDataInternal(preserve) },
            onFlushPendingQueueInternal = { flushPendingQueueInternal() },
            onScheduleFlush = { delayMs -> scheduleFlush(delayMs) },
            onClearPermissionDeniedAttempts = { flushCoordinator.clearPermissionDeniedAttempts() },
            keyLastOwnerUid = KEY_LAST_OWNER_UID,
            keyLastDepotId = KEY_LAST_DEPOT_ID
        )
    }

    private fun isTerminalBlockingStatus(status: SyncConnectionStatus): Boolean =
        RealtimeSyncEngineSupport.isTerminalBlockingStatus(status)

    private fun keyConfirmedOwner(uid: String): String = "${KEY_CONFIRMED_OWNER_PREFIX}$uid"
    private fun keyLastRole(uid: String): String = "${KEY_LAST_ROLE_PREFIX}$uid"
    private fun keyLastDepot(uid: String): String = "${KEY_LAST_DEPOT_UID_PREFIX}$uid"
    private fun keyLastOwnerEmail(uid: String): String = "${KEY_LAST_OWNER_EMAIL_PREFIX}$uid"

    /**
     * Memulai Mode Offline lokal tanpa akun Google sehingga seluruh operasional kasir, pelanggan,
     * dan pembukuan tetap berjalan penuh di Room serta ditandai siap digabung saat login Google nanti.
     */
    fun startOfflineLocal(displayName: String? = null) =
        sessionCoordinator.startOfflineLocal(displayName)

    /**
     * Memulai sinkronisasi real-time depot sekaligus memuat profil offline dan mencatat pendaftar
     * ke `users/{uid}` di latar belakang tanpa menghambat pengguna masuk ke aplikasi.
     * Jika terdapat sesi Mode Offline sebelumnya, data lokal dipertahankan untuk digabungkan ke akun Google.
     */
    fun start(uid: String, email: String?, displayName: String? = null) =
        sessionCoordinator.start(uid, email, displayName)

    internal suspend fun validateAndPruneOfflineQueue() {
        pendingSyncSupport.validateAndPruneOfflineQueue()
    }

    internal suspend fun <T> withRetry(
        maxAttempts: Int = 3,
        initialDelay: Long = 1000L,
        block: suspend () -> T
    ): T = pendingSyncSupport.withRetry(maxAttempts, initialDelay, block)

    /**
     * Dipanggil saat pengguna mengonfirmasi secara eksplisit bahwa akun ini adalah Pemilik Depot baru.
     */
    fun confirmAsNewOwner() {
        val uid = session.activeUid ?: return
        prefs.edit().putBoolean(keyConfirmedOwner(uid), true).apply()
        sessionCoordinator.switchToDepot(
            depotId = "depot_$uid",
            role = DepotRole.OWNER,
            ownerEmail = session.activeEmail
        )
    }

    /**
     * Memeriksa ulang apakah akun karyawan sudah didaftarkan oleh Pemilik Depot di Cloud.
     */
    suspend fun recheckStaffConnection(): Boolean =
        actionDelegate.recheckStaffConnection(
            uid = session.activeUid,
            cleanEmail = session.activeEmail,
            lastStaffLinkSnapshot = session.lastStaffLinkSnapshot,
            onUpdateLastSnapshot = { snap -> session.lastStaffLinkSnapshot = snap }
        )

    /**
     * Mengubah akun yang sebelumnya terlanjur masuk sebagai Pemilik bayangan menjadi mode Karyawan,
     * menghapus klaim `staff_links` bayangan di Cloud, membersihkan data lokal, dan mencari depot Pemilik asli.
     */
    suspend fun switchToStaffWaitingMode(): Boolean =
        actionDelegate.switchToStaffWaitingMode(
            uid = session.activeUid,
            onResetLocalRoleState = {
                session.activeDepotId = ""
                session.activeRole = DepotRole.STAFF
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
            uid = session.activeUid,
            activeRole = session.activeRole,
            activeDepotId = session.activeDepotId,
            activeEmail = session.activeEmail,
            onScheduleFlush = { delayMs -> scheduleFlush(delayMs = delayMs) }
        )

    fun stop() {
        listenerManager.incrementGeneration()
        session.staffLinkListener?.remove()
        session.staffLinkListener = null
        session.userProfileListener?.remove()
        session.userProfileListener = null
        session.depotDocListener?.remove()
        session.depotDocListener = null
        session.lastStaffLinkSnapshot = null
        session.roleResolveJob?.cancel()
        session.roleResolveJob = null
        session.switchDepotJob?.cancel()
        session.switchDepotJob = null
        session.userTouchJob?.cancel()
        session.userTouchJob = null
        session.profileSyncJob?.cancel()
        session.profileSyncJob = null
        listenerManager.detachCollectionListeners()
        session.pendingObserverJob?.cancel()
        session.pendingObserverJob = null
        session.flushJob?.cancel()
        session.flushJob = null
        session.debouncedPushJob?.cancel()
        session.debouncedPushJob = null
        session.autoRetryJob?.cancel()
        session.autoRetryJob = null
        session.autoRetryCount = 0
        flushCoordinator.clearPermissionDeniedAttempts()
        unregisterNetworkCallback()
        session.activeUid = null
        session.activeDisplayName = ""
        session.activeDepotId = ""
        session.hasSeededInitialOwnerPush = false
        session.lastDepotMirroredTier = null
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
            uid = session.activeUid,
            depotId = session.activeDepotId,
            activeRole = session.activeRole,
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
            activeEmail = session.activeEmail,
            activeDepotId = session.activeDepotId,
            activeRole = session.activeRole,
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
        if (session.activeUid == null || session.activeDepotId.isBlank() || isOfflineLocalSession()) return
        if (isTerminalBlockingStatus(_state.value.status)) return
        session.flushJob?.cancel()
        session.flushJob = scope.launch {
            delay(delayMs)
            flushPendingQueueInternal()
        }
    }

    fun retryPendingQueueNow() {
        session.autoRetryCount = 0
        session.autoRetryJob?.cancel()
        _state.update { it.copy(autoRetryAttempt = 0, isAutoRetryScheduled = false, errorMessage = null) }
        scheduleFlush(delayMs = 50L)
    }

    suspend fun forceSyncNow(
        pushLocalFirst: Boolean = true,
        forceReenqueueAll: Boolean = false
    ): Result<SyncSummary> {
        val uid = session.activeUid ?: return Result.failure(IllegalStateException("Belum masuk ke akun Google nih"))
        val depotId = session.activeDepotId.ifBlank { "depot_$uid" }
        val firestore = firestoreProvider()
        session.autoRetryCount = 0
        session.autoRetryJob?.cancel()
        return forceAndMergeCoordinator.executeForceSyncNow(
            firestore = firestore,
            uid = uid,
            depotId = depotId,
            activeRole = session.activeRole,
            activeEmail = session.activeEmail,
            pushLocalFirst = pushLocalFirst,
            forceReenqueueAll = forceReenqueueAll
        )
    }

    private fun observePendingQueue() {
        session.pendingObserverJob?.cancel()
        session.pendingObserverJob = RealtimeSyncEngineSupport.launchPendingQueueObserver(
            scope = scope,
            db = db,
            profileStore = profileStore,
            state = _state,
            listenerManager = listenerManager,
            activeRoleProvider = { session.activeRole },
            activeDepotIdProvider = { session.activeDepotId },
            isOfflineLocalSession = { isOfflineLocalSession() },
            checkIsOnline = { checkIsOnline() },
            onRequestDebouncedPush = { requestDebouncedPush() }
        )
    }

    fun requestDebouncedPush(delayMillis: Long = 800L) {
        val uid = session.activeUid ?: return
        if (uid == OfflineSessionManager.OFFLINE_LOCAL_UID) return
        val depotId = session.activeDepotId.ifBlank { return }
        if (!checkIsOnline()) return
        if (isTerminalBlockingStatus(_state.value.status)) return

        session.debouncedPushJob?.cancel()
        session.debouncedPushJob = scope.launch {
            delay(delayMillis)
            if (session.activeUid == uid &&
                session.activeDepotId == depotId &&
                checkIsOnline() &&
                !isTerminalBlockingStatus(_state.value.status)
            ) {
                flushPendingQueueInternal()
            }
        }
    }

    /**
     * Memindahkan seluruh item dari tabel dead-letter `failed_sync` kembali ke `pending_sync`
     * lalu memicu pengiriman ulang segera.
     */
    suspend fun retryFailedSyncItems(): Int = sessionCoordinator.retryFailedSyncItems()

    /**
     * Menghapus daftar item gagal yang sudah dikonfirmasi pengguna dari tabel `failed_sync`.
     */
    suspend fun dismissFailedSyncItems(): Int = sessionCoordinator.dismissFailedSyncItems()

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
        targetDepotId: String = session.activeDepotId,
        targetRole: DepotRole = session.activeRole
    ) = flushCoordinator.flushPendingQueueInternal(targetDepotId, targetRole)

    suspend fun saveDepotProfile(
        ownerName: String,
        depotName: String,
        phoneNumber: String,
        address: String,
        receiptFooter: String
    ): Result<DepotProfile> =
        actionDelegate.saveDepotProfile(
            uid = session.activeUid,
            activeRole = session.activeRole,
            activeDepotId = session.activeDepotId,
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
            onResetAutoRetryCount = { session.autoRetryCount = 0 },
            onNetworkAvailableReconnect = {
                if (listenerManager.failedCollections.isNotEmpty() &&
                    session.activeUid != null &&
                    session.activeDepotId.isNotBlank()
                ) {
                    sessionCoordinator.scheduleAutoRetry()
                } else {
                    scheduleFlush(delayMs = 150L)
                }
                val uidNow = session.activeUid
                if (uidNow != null &&
                    session.activeRole == DepotRole.OWNER &&
                    session.activeDepotId.isNotBlank() &&
                    profileStore.hasPendingSync(uidNow)
                ) {
                    session.profileSyncJob?.cancel()
                    session.profileSyncJob = scope.launch {
                        runCatching {
                            membershipAndProfileSync.pushProfileToCloudInternal(
                                firestore = firestoreProvider(),
                                uid = uidNow,
                                depotId = session.activeDepotId,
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

    private fun expectedCollectionsForRole(role: DepotRole): List<String> =
        RealtimeSyncEngineSupport.expectedCollectionsForRole(role)

    private fun collectionDisplayLabel(colName: String): String =
        RealtimeSyncEngineSupport.collectionDisplayLabel(context, colName)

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
