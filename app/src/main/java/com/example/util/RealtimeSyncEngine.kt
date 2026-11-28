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
import com.google.firebase.firestore.FirebaseFirestoreException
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
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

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

    private var staffLinkListener: ListenerRegistration? = null
    private var userProfileListener: ListenerRegistration? = null
    private var depotDocListener: ListenerRegistration? = null
    private var lastStaffLinkSnapshot: DocumentSnapshot? = null
    private val collectionListeners = ConcurrentHashMap<String, ListenerRegistration>()
    private val failedCollections = ConcurrentHashMap.newKeySet<String>()
    private val permissionDeniedAttempts = ConcurrentHashMap<String, Int>()
    private val attachGeneration = AtomicInteger(0)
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

    private val cachedSnapshots = mutableMapOf<String, List<DocumentSnapshot>>()
    private val receivedInitialCollections = mutableSetOf<String>()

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
                        resolveAndApplyDepotRole(firestore, uid, cleanEmail, null)
                    }
                    return@addSnapshotListener
                }

                lastStaffLinkSnapshot = snapshot
                roleResolveJob?.cancel()
                roleResolveJob = scope.launch {
                    resolveAndApplyDepotRole(firestore, uid, cleanEmail, snapshot)
                }
            }
    }

    private suspend fun resolveAndApplyDepotRole(
        firestore: FirebaseFirestore,
        uid: String,
        cleanEmail: String,
        snapshot: DocumentSnapshot?
    ): Boolean {
        if (activeUid != uid) return false

        val targetDepotId = snapshot?.getString("depotId").orEmpty()
        val linkOwnerUid = snapshot?.getString("ownerUid").orEmpty()
        val linkOwnerEmail = snapshot?.getString("ownerEmail").orEmpty()
        val isActive = snapshot?.getBoolean("active") == true
        val hasExternalStaffLink = snapshot != null &&
            snapshot.exists() &&
            targetDepotId.isNotBlank() &&
            linkOwnerUid != uid

        if (hasExternalStaffLink &&
            isActive &&
            activeRole == DepotRole.STAFF &&
            activeDepotId == targetDepotId &&
            collectionListeners.isNotEmpty()
        ) {
            saveResolvedRoleCache(uid, targetDepotId, DepotRole.STAFF, linkOwnerEmail)
            return true
        }

        val isOnlineNow = checkIsOnline()
        val memberDepots = if (cleanEmail.isNotBlank() && isOnlineNow) {
            try {
                val snap = withTimeout(6_000L) {
                    firestore.collection("depots")
                        .whereArrayContains("memberEmails", cleanEmail)
                        .get()
                        .await()
                }
                snap.documents.filter { doc ->
                    val dOwnerUid = doc.getString("ownerUid").orEmpty()
                    dOwnerUid.isNotBlank() && dOwnerUid != uid
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "Query memberEmails gagal: ${e.message}")
                emptyList()
            }
        } else {
            emptyList()
        }

        val allStaffEmailsAcrossDepots = memberDepots
            .flatMap { doc ->
                (doc.get("memberEmails") as? List<*>)
                    ?.mapNotNull { (it as? String)?.trim()?.lowercase() }
                    .orEmpty()
            }
            .toSet()

        val nonShadowDepots = memberDepots.filter { doc ->
            val docOwnerEmail = doc.getString("ownerEmail")?.trim()?.lowercase().orEmpty()
            docOwnerEmail.isBlank() || docOwnerEmail !in allStaffEmailsAcrossDepots
        }.ifEmpty { memberDepots }

        val authoritativeDepotDoc = nonShadowDepots.maxByOrNull { doc ->
            doc.getTimestamp("updatedAt")?.toDate()?.time ?: 0L
        }

        if (activeUid != uid) return false

        if (authoritativeDepotDoc != null) {
            val authDepotId = authoritativeDepotDoc.getString("depotId").orEmpty()
                .ifBlank { authoritativeDepotDoc.id }
            val authOwnerEmail = authoritativeDepotDoc.getString("ownerEmail").orEmpty()

            if (hasExternalStaffLink && targetDepotId == authDepotId && !isActive) {
                transitionToRevoked(uid, authDepotId, authOwnerEmail)
                return true
            }

            prefs.edit().remove(keyConfirmedOwner(uid)).apply()
            membershipAndProfileSync.cleanupShadowStaffLinks(firestore, uid)
            saveResolvedRoleCache(uid, authDepotId, DepotRole.STAFF, authOwnerEmail)
            switchToDepot(
                depotId = authDepotId,
                role = DepotRole.STAFF,
                ownerEmail = authOwnerEmail
            )
            return true
        }

        if (hasExternalStaffLink) {
            if (isActive) {
                prefs.edit().remove(keyConfirmedOwner(uid)).apply()
                membershipAndProfileSync.cleanupShadowStaffLinks(firestore, uid)
                saveResolvedRoleCache(uid, targetDepotId, DepotRole.STAFF, linkOwnerEmail)
                switchToDepot(
                    depotId = targetDepotId,
                    role = DepotRole.STAFF,
                    ownerEmail = linkOwnerEmail
                )
            } else {
                transitionToRevoked(uid, targetDepotId, linkOwnerEmail)
            }
            return true
        }

        val isConfirmedOwner = prefs.getBoolean(keyConfirmedOwner(uid), false)
        if (isConfirmedOwner) {
            saveResolvedRoleCache(uid, "depot_$uid", DepotRole.OWNER, cleanEmail)
            switchToDepot(
                depotId = "depot_$uid",
                role = DepotRole.OWNER,
                ownerEmail = cleanEmail
            )
            return true
        }

        val ownDepotExists = if (isOnlineNow) {
            try {
                val ownDoc = withTimeout(5_000L) {
                    firestore.collection("depots").document("depot_$uid").get().await()
                }
                ownDoc.exists()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "Gagal memeriksa kepemilikan depot online, memakai cache lokal: ${e.message}")
                prefs.getString(KEY_LAST_DEPOT_ID, null) == "depot_$uid"
            }
        } else {
            prefs.getString(KEY_LAST_DEPOT_ID, null) == "depot_$uid"
        }

        if (ownDepotExists) {
            saveResolvedRoleCache(uid, "depot_$uid", DepotRole.OWNER, cleanEmail)
            switchToDepot(
                depotId = "depot_$uid",
                role = DepotRole.OWNER,
                ownerEmail = cleanEmail
            )
            return true
        }

        val cachedDepot = prefs.getString(keyLastDepot(uid), null).orEmpty()
        val cachedRoleName = prefs.getString(keyLastRole(uid), null)
        val cachedOwnerEmail = prefs.getString(keyLastOwnerEmail(uid), null).orEmpty()
        if (!isOnlineNow) {
            if (cachedDepot.isNotBlank() &&
                cachedRoleName == DepotRole.STAFF.name &&
                cachedDepot != "depot_$uid"
            ) {
                switchToDepot(
                    depotId = cachedDepot,
                    role = DepotRole.STAFF,
                    ownerEmail = cachedOwnerEmail
                )
                return true
            }
        } else if (cachedDepot.isNotBlank() &&
            cachedRoleName == DepotRole.STAFF.name &&
            cachedDepot != "depot_$uid"
        ) {
            transitionToRevoked(uid, cachedDepot, cachedOwnerEmail)
            return true
        }

        detachCollectionListeners()
        activeDepotId = ""
        activeRole = DepotRole.STAFF
        _state.update {
            it.copy(
                status = SyncConnectionStatus.AWAITING_ROLE_CONFIRMATION,
                role = DepotRole.STAFF,
                depotId = "",
                ownerEmail = "",
                errorMessage = null
            )
        }
        return false
    }

    private fun saveResolvedRoleCache(
        uid: String,
        depotId: String,
        role: DepotRole,
        ownerEmail: String
    ) {
        val editor = prefs.edit()
            .putString(keyLastDepot(uid), depotId)
            .putString(keyLastRole(uid), role.name)
            .putString(keyLastOwnerEmail(uid), ownerEmail)
        if (role == DepotRole.OWNER) {
            editor.putBoolean(keyConfirmedOwner(uid), true)
        } else {
            editor.remove(keyConfirmedOwner(uid))
        }
        editor.apply()
        offlineSessionManager.saveLastSession(
            uid = uid,
            email = activeEmail,
            displayName = activeDisplayName,
            isOfflineLocal = false,
            role = role
        )
    }

    private fun clearResolvedRoleCache(uid: String) {
        prefs.edit()
            .remove(keyConfirmedOwner(uid))
            .remove(keyLastDepot(uid))
            .remove(keyLastRole(uid))
            .remove(keyLastOwnerEmail(uid))
            .apply()
    }

    private fun transitionToRevoked(uid: String, targetDepotId: String, ownerEmail: String) {
        val wasRevoked = _state.value.status == SyncConnectionStatus.REVOKED
        clearResolvedRoleCache(uid)
        detachCollectionListeners()
        activeDepotId = ""
        activeRole = DepotRole.STAFF
        _state.update {
            it.copy(
                status = SyncConnectionStatus.REVOKED,
                role = DepotRole.STAFF,
                depotId = targetDepotId,
                ownerEmail = ownerEmail,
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
    suspend fun recheckStaffConnection(): Boolean {
        val uid = activeUid ?: return false
        val cleanEmail = activeEmail
        val firestore = firestoreProvider()
        val freshLinkSnap = if (cleanEmail.isNotBlank() && membershipAndProfileSync.isValidEmailKey(cleanEmail) && checkIsOnline()) {
            try {
                val doc = withTimeout(5_000L) {
                    firestore.collection("staff_links").document(cleanEmail).get().await()
                }
                lastStaffLinkSnapshot = doc
                doc
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "Gagal refresh staff_links online, memakai snapshot terakhir: ${e.message}")
                lastStaffLinkSnapshot
            }
        } else {
            lastStaffLinkSnapshot
        }
        return resolveAndApplyDepotRole(firestore, uid, cleanEmail, freshLinkSnap)
    }

    /**
     * Mengubah akun yang sebelumnya terlanjur masuk sebagai Pemilik bayangan menjadi mode Karyawan,
     * menghapus klaim `staff_links` bayangan di Cloud, membersihkan data lokal, dan mencari depot Pemilik asli.
     */
    suspend fun switchToStaffWaitingMode(): Boolean {
        val uid = activeUid ?: return false
        clearResolvedRoleCache(uid)
        prefs.edit().remove(KEY_LAST_DEPOT_ID).apply()
        detachCollectionListeners()
        activeDepotId = ""
        activeRole = DepotRole.STAFF
        val firestore = firestoreProvider()
        membershipAndProfileSync.cleanupShadowStaffLinks(firestore, uid)
        clearLocalDataInternal()
        val linked = recheckStaffConnection()
        if (!linked) {
            _state.update {
                it.copy(
                    status = SyncConnectionStatus.AWAITING_ROLE_CONFIRMATION,
                    role = DepotRole.STAFF,
                    depotId = "",
                    ownerEmail = "",
                    errorMessage = null
                )
            }
        }
        return linked
    }

    /**
     * Memaksa pembaruan dokumen depot (`memberEmails`) dan klaim ulang `staff_links`
     * segera setelah Pemilik menambah, mengubah, atau menghapus data kurir.
     */
    suspend fun syncStaffLinksNow() {
        val uid = activeUid ?: return
        if (activeRole != DepotRole.OWNER) return
        val depotId = activeDepotId.ifBlank { "depot_$uid" }
        if (!checkIsOnline()) {
            scheduleFlush(delayMs = 150L)
            return
        }
        val firestore = firestoreProvider()
        try {
            withTimeout(10_000L) {
                membershipAndProfileSync.ensureDepotAndStaffLinks(firestore, depotId, uid, activeEmail)
            }
        } catch (e: Exception) {
            AppLogger.w(TAG, "Immediate staff_links sync deferred: ${e.message}")
        }
        scheduleFlush(delayMs = 100L)
    }

    fun stop() {
        attachGeneration.incrementAndGet()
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
        detachCollectionListeners()
        pendingObserverJob?.cancel()
        pendingObserverJob = null
        flushJob?.cancel()
        flushJob = null
        debouncedPushJob?.cancel()
        debouncedPushJob = null
        autoRetryJob?.cancel()
        autoRetryJob = null
        autoRetryCount = 0
        permissionDeniedAttempts.clear()
        unregisterNetworkCallback()
        activeUid = null
        activeDisplayName = ""
        activeDepotId = ""
        hasSeededInitialOwnerPush = false
        lastDepotMirroredTier = null
        cachedSnapshots.clear()
        receivedInitialCollections.clear()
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
    suspend fun flushPendingBeforeSignOut(timeoutMs: Long = 10_000L): Int {
        val uid = activeUid
        val depotId = activeDepotId
        if (!uid.isNullOrBlank() && depotId.isNotBlank() && !isOfflineLocalSession() && checkIsOnline()) {
            try {
                withTimeout(timeoutMs) {
                    flushPendingQueueInternal(
                        targetDepotId = depotId,
                        targetRole = activeRole
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "Pre-signout flush incomplete: ${e.message}")
            }
        }
        val remainingDbQueue = try {
            db.pendingSyncDao().getQueueSize()
        } catch (_: Exception) {
            0
        }
        val remainingProfileQueue = if (!uid.isNullOrBlank() &&
            !isOfflineLocalSession() &&
            activeRole == DepotRole.OWNER &&
            profileStore.hasPendingSync(uid)
        ) {
            1
        } else {
            0
        }
        return remainingDbQueue + remainingProfileQueue
    }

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
    suspend fun deleteCloudAccountAndLocalData(uid: String): Result<Unit> {
        if (uid.isBlank() || uid == OfflineSessionManager.OFFLINE_LOCAL_UID) {
            clearLocalData()
            return Result.success(Unit)
        }
        if (!checkIsOnline()) {
            return Result.failure(IllegalStateException("Offline"))
        }
        val firestore = firestoreProvider()
        val depotId = activeDepotId.ifBlank { "depot_$uid" }
        return try {
            accountDeletionHelper.deleteCloudAccountResources(
                firestore = firestore,
                uid = uid,
                email = activeEmail,
                depotId = depotId,
                role = activeRole
            )
            clearResolvedRoleCache(uid)
            stop()
            clearLocalDataInternal(preserveAutoBackupOnPending = false)
            ExportHelper.deleteAutoBackup(context)
            offlineSessionManager.clearAll()
            profileStore.clearProfile(uid)
            profileStore.clearProfile(OfflineSessionManager.OFFLINE_LOCAL_UID)
            prefs.edit()
                .remove(KEY_LAST_OWNER_UID)
                .remove(KEY_LAST_DEPOT_ID)
                .apply()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w(TAG, "deleteCloudAccountAndLocalData gagal: ${e.message}")
            Result.failure(e)
        }
    }

    private suspend fun clearLocalDataInternal(preserveAutoBackupOnPending: Boolean = true) {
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
                AppLogger.w(TAG, "Auto-backup snapshot before clear skipped: ${e.message}")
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
        }
        cachedSnapshots.clear()
        receivedInitialCollections.clear()
        clearAllDeltaCursors()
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

    /**
     * Memicu pengiriman antrean tertunda secara instan (misal saat pengguna menekan tombol Coba Sekarang).
     */
    fun retryPendingQueueNow() {
        autoRetryCount = 0
        autoRetryJob?.cancel()
        _state.update { it.copy(autoRetryAttempt = 0, isAutoRetryScheduled = false, errorMessage = null) }
        scheduleFlush(delayMs = 50L)
    }

    private fun expectedCollectionsForRole(role: DepotRole): List<String> = buildList {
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

    private fun collectionDisplayLabel(colName: String): String {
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

    private fun updateListenerHealthState() {
        val expected = if (activeDepotId.isBlank() || isOfflineLocalSession()) {
            0
        } else {
            expectedCollectionsForRole(activeRole).size
        }
        val active = collectionListeners.size
        _state.update {
            it.copy(
                activeListenerCount = active,
                expectedListenerCount = expected
            )
        }
    }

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
                val needsAttachAll = collectionListeners.isEmpty()
                if (needsAttachAll) {
                    attachDepotListeners(firestore, depotId, activeRole)
                } else if (failedCollections.isNotEmpty()) {
                    val toRetry = failedCollections.filter { it in expected }
                    if (toRetry.isNotEmpty()) {
                        failedCollections.removeAll(toRetry.toSet())
                        attachMissingCollectionListeners(firestore, depotId, activeRole, toRetry)
                    }
                }
                flushPendingQueueInternal()
            } finally {
                _state.update { it.copy(isAutoRetryScheduled = false) }
            }
        }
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
        return try {
            _state.update {
                it.copy(
                    status = SyncConnectionStatus.SYNCING,
                    errorMessage = null,
                    autoRetryAttempt = 0,
                    isAutoRetryScheduled = false,
                    syncStageLabel = context.getString(R.string.sync_stage_verifying_access),
                    syncProgressFraction = 0.08f
                )
            }
            if (activeRole == DepotRole.OWNER) {
                membershipAndProfileSync.ensureDepotAndStaffLinks(firestore, depotId, uid, activeEmail)
            }
            if (forceReenqueueAll && pushLocalFirst) {
                _state.update {
                    it.copy(
                        syncStageLabel = context.getString(R.string.sync_stage_reenqueue_local),
                        syncProgressFraction = 0.16f
                    )
                }
                pendingSyncSupport.enqueueAllRoleScopedLocalRecords(uid, activeRole, activeEmail, profileStore)
            }
            val initialPendingToPush = db.pendingSyncDao().getQueueSize()
            if (pushLocalFirst) {
                flushPendingQueueInternal()
            }

            val depotRef = firestore.collection("depots").document(depotId)
            val cols = expectedCollectionsForRole(activeRole)

            withTimeout(30_000L) {
                val fullSnapshots = mutableMapOf<String, List<DocumentSnapshot>>()
                for ((idx, col) in cols.withIndex()) {
                    val stepFraction = 0.25f + (0.55f * ((idx + 1).toFloat() / cols.size.coerceAtLeast(1)))
                    _state.update {
                        it.copy(
                            syncStageLabel = context.getString(
                                R.string.sync_stage_pulling_collection,
                                collectionDisplayLabel(col),
                                idx + 1,
                                cols.size
                            ),
                            syncProgressFraction = stepFraction
                        )
                    }
                    val snap = depotRef.collection(col).get().await()
                    fullSnapshots[col] = snap.documents
                }
                _state.update {
                    it.copy(
                        syncStageLabel = context.getString(R.string.sync_stage_reconciling),
                        syncProgressFraction = 0.88f
                    )
                }
                applySnapshotsInOrder(
                    snapshotsByCollection = fullSnapshots,
                    seedDefaultPerawatanIfEmpty = activeRole == DepotRole.OWNER,
                    reconcileHardDeletes = !pushLocalFirst
                )
                if (activeRole == DepotRole.OWNER && pushLocalFirst) {
                    pendingSyncSupport.enqueueMissingLocalRecordsForOwner(
                        activeUid = activeUid,
                        lastOwnerUidKey = KEY_LAST_OWNER_UID,
                        sourceSnapshots = fullSnapshots,
                        allowedCollections = null
                    )
                    flushPendingQueueInternal()
                }
                for (col in cols) {
                    advanceDeltaCursor(
                        depotId = depotId,
                        colName = col,
                        docs = fullSnapshots[col].orEmpty(),
                        isFromCache = false,
                        markInitializedIfEmpty = true
                    )
                }
            }

            if (failedCollections.isNotEmpty() || collectionListeners.size < cols.size) {
                val missing = cols.filter { !collectionListeners.containsKey(it) }
                if (missing.isNotEmpty()) {
                    failedCollections.removeAll(missing.toSet())
                    attachMissingCollectionListeners(firestore, depotId, activeRole, missing)
                }
            }
            updateListenerHealthState()

            val pCount = db.pelangganDao().count()
            val prCount = db.produkDao().count()
            val kCount = db.kurirDao().count()
            val txCount = db.transaksiDao().getAllOnce().size
            val expCount = db.pengeluaranDao().getAllOnce().size
            val kasbonLogCount = db.kasbonLogDao().getAllOnce().size
            val perawatanCount = db.perawatanDao().count() + db.perawatanLogDao().getAllOnce().size

            val remainingPending = db.pendingSyncDao().getQueueSize()
            _state.update {
                it.copy(
                    status = when {
                        !it.isOnline -> SyncConnectionStatus.OFFLINE
                        remainingPending > 0 -> SyncConnectionStatus.SYNCING
                        else -> SyncConnectionStatus.LIVE
                    },
                    pendingCount = remainingPending,
                    lastSyncedAt = System.currentTimeMillis(),
                    errorMessage = null,
                    syncStageLabel = null,
                    syncProgressFraction = null,
                    activeListenerCount = collectionListeners.size,
                    expectedListenerCount = cols.size
                )
            }
            Result.success(
                SyncSummary(
                    pelangganCount = pCount,
                    produkCount = prCount,
                    kurirCount = kCount,
                    transaksiCount = txCount,
                    pengeluaranCount = expCount,
                    kasbonLogCount = kasbonLogCount,
                    perawatanCount = perawatanCount,
                    pushedCount = initialPendingToPush,
                    message = "Data online berhasil diperbarui"
                )
            )
        } catch (e: CancellationException) {
            _state.update { it.copy(syncStageLabel = null, syncProgressFraction = null) }
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "depots/$depotId")
            val isOnline = checkIsOnline()
            _state.update {
                it.copy(
                    status = if (!isOnline) SyncConnectionStatus.OFFLINE else SyncConnectionStatus.ERROR,
                    isOnline = isOnline,
                    errorMessage = friendlyError(e),
                    syncStageLabel = null,
                    syncProgressFraction = null
                )
            }
            if (isOnline) {
                scheduleAutoRetry()
            }
            Result.failure(Exception(friendlyError(e), e))
        }
    }

    private fun switchToDepot(
        depotId: String,
        role: DepotRole,
        ownerEmail: String
    ) {
        if (activeDepotId == depotId &&
            activeRole == role &&
            collectionListeners.isNotEmpty() &&
            failedCollections.isEmpty()
        ) {
            return
        }
        switchDepotJob?.cancel()
        profileSyncJob?.cancel()
        depotDocListener?.remove()
        depotDocListener = null
        detachCollectionListeners()
        cachedSnapshots.clear()
        receivedInitialCollections.clear()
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
            val isMergingFromOffline = offlineSessionManager.hasPendingOfflineMerge() &&
                sessionUid != OfflineSessionManager.OFFLINE_LOCAL_UID
            if (isMergingFromOffline) {
                if (role == DepotRole.OWNER) {
                    val hadLocalData = hasAnyLocalCoreData() || db.pendingSyncDao().getQueueSize() > 0
                    clearDeltaCursorsForDepot(depotId)
                    previousDepot?.let { clearDeltaCursorsForDepot(it) }
                    pendingSyncSupport.enqueueAllLocalRecordsForOfflineMerge()
                    offlineSessionManager.setHasPendingOfflineMerge(false)
                    profileStore.clearProfile(OfflineSessionManager.OFFLINE_LOCAL_UID)
                    if (hadLocalData) {
                        _offlineMergeMessage.tryEmit(
                            context.getString(R.string.offline_merge_success)
                        )
                    }
                } else {
                    pendingSyncSupport.sanitizeOwnerOnlyDataForStaffMerge()
                    offlineSessionManager.setHasPendingOfflineMerge(false)
                    profileStore.clearProfile(OfflineSessionManager.OFFLINE_LOCAL_UID)
                    _offlineMergeMessage.tryEmit(
                        context.getString(R.string.offline_merge_staff_notice)
                    )
                }
            } else if (previousDepot != depotId) {
                val lastOwnerUid = prefs.getString(KEY_LAST_OWNER_UID, null)
                if (previousDepot != null &&
                    previousDepot != OfflineSessionManager.OFFLINE_LOCAL_DEPOT_ID &&
                    lastOwnerUid == sessionUid &&
                    checkIsOnline()
                ) {
                    try {
                        withTimeout(8_000L) {
                            flushPendingQueueInternal(
                                targetDepotId = previousDepot,
                                targetRole = previousRole
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        AppLogger.w(TAG, "Best-effort flush before switching depot skipped: ${e.message}")
                    }
                }
                if (activeUid != sessionUid || activeDepotId != depotId) return@launch
                if (previousDepot != null || role == DepotRole.STAFF) {
                    try {
                        if (db.pendingSyncDao().getQueueSize() > 0) {
                            ExportHelper.createAutoBackupFromDatabase(
                                context = context,
                                db = db,
                                depotProfile = profileStore.currentProfile()
                            )
                        }
                    } catch (e: Exception) {
                        AppLogger.w(TAG, "Auto-backup before depot switch skipped: ${e.message}")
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
                    }
                    cachedSnapshots.clear()
                    receivedInitialCollections.clear()
                    clearDeltaCursorsForDepot(depotId)
                    previousDepot?.let { clearDeltaCursorsForDepot(it) }
                }
            } else if (role == DepotRole.STAFF) {
                db.withTransaction {
                    db.pengeluaranDao().deleteAll()
                    db.perawatanLogDao().deleteAll()
                    db.perawatanDao().deleteAll()
                }
            }
            if (!hasAnyLocalCoreData()) {
                clearDeltaCursorsForDepot(depotId)
            }
            if (activeUid != sessionUid || activeDepotId != depotId) return@launch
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
            attachDepotListeners(firestore, depotId, role)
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

    private fun attachDepotListeners(
        firestore: FirebaseFirestore,
        depotId: String,
        role: DepotRole
    ) {
        val collections = expectedCollectionsForRole(role)
        val generation = attachGeneration.incrementAndGet()
        val depotRef = firestore.collection("depots").document(depotId)
        val bootstrapCollections = mutableSetOf<String>()
        var initialBatchDispatched = false
        val pendingCursorAdvance = mutableMapOf<String, List<DocumentSnapshot>>()

        collections.forEach { colName ->
            val path = "depots/$depotId/$colName"
            val cursor = getDeltaCursor(depotId, colName)
            if (cursor == null) {
                bootstrapCollections.add(colName)
            }
            val query = if (cursor != null) {
                depotRef.collection(colName).whereGreaterThan("serverUpdatedAt", cursor)
            } else {
                depotRef.collection(colName)
            }
            var isInitialSnapshotForCol = true
            val registration = query.addSnapshotListener { snapshot, error ->
                if (attachGeneration.get() != generation || activeDepotId != depotId) return@addSnapshotListener

                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    collectionListeners.remove(colName)?.remove()
                    failedCollections.add(colName)
                    val isOnline = checkIsOnline()
                    _state.update {
                        it.copy(
                            status = if (!isOnline) SyncConnectionStatus.OFFLINE else SyncConnectionStatus.ERROR,
                            isOnline = isOnline,
                            errorMessage = friendlyError(error)
                        )
                    }
                    scope.launch {
                        if (attachGeneration.get() != generation || activeDepotId != depotId) return@launch
                        var batchToApply: Map<String, List<DocumentSnapshot>>? = null
                        var shouldFlushBatch = false
                        applyMutex.withLock {
                            if (attachGeneration.get() != generation || activeDepotId != depotId) return@withLock
                            if (isInitialSnapshotForCol) {
                                isInitialSnapshotForCol = false
                                receivedInitialCollections.add(colName)
                            }
                            if (!initialBatchDispatched && receivedInitialCollections.containsAll(collections)) {
                                initialBatchDispatched = true
                                shouldFlushBatch = true
                                batchToApply = cachedSnapshots.toMap()
                                cachedSnapshots.clear()
                            }
                        }
                        val batch = batchToApply
                        if (shouldFlushBatch && !batch.isNullOrEmpty()) {
                            applySnapshotsInOrder(
                                snapshotsByCollection = batch,
                                seedDefaultPerawatanIfEmpty = role == DepotRole.OWNER &&
                                    SyncCollections.PERAWATAN_JADWAL in bootstrapCollections &&
                                    SyncCollections.PERAWATAN_JADWAL !in failedCollections &&
                                    batch.containsKey(SyncCollections.PERAWATAN_JADWAL)
                            )
                        }
                    }
                    if (isOnline) {
                        scheduleAutoRetry()
                    }
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val isFromCache = snapshot.metadata.isFromCache
                    if (isInitialSnapshotForCol) {
                        isInitialSnapshotForCol = false
                    }

                    scope.launch {
                        if (attachGeneration.get() != generation || activeDepotId != depotId) return@launch
                        autoRetryCount = 0
                        failedCollections.remove(colName)
                        var batchToApply: Map<String, List<DocumentSnapshot>>? = null
                        var allInitialArrived = false
                        var bufferedBeforeBatch = false

                        applyMutex.withLock {
                            if (attachGeneration.get() != generation || activeDepotId != depotId) return@withLock
                            if (!initialBatchDispatched) {
                                cachedSnapshots[colName] = snapshot.documents
                                if (!isFromCache) {
                                    pendingCursorAdvance[colName] = snapshot.documents
                                }
                                receivedInitialCollections.add(colName)
                                if (receivedInitialCollections.containsAll(collections)) {
                                    initialBatchDispatched = true
                                    allInitialArrived = true
                                    batchToApply = cachedSnapshots.toMap()
                                    cachedSnapshots.clear()
                                } else {
                                    bufferedBeforeBatch = true
                                }
                            }
                        }

                        if (bufferedBeforeBatch) {
                            return@launch
                        }

                        if (allInitialArrived) {
                            val resolvedBatch = batchToApply.orEmpty()
                            applySnapshotsInOrder(
                                snapshotsByCollection = resolvedBatch,
                                seedDefaultPerawatanIfEmpty = role == DepotRole.OWNER &&
                                    SyncCollections.PERAWATAN_JADWAL in bootstrapCollections &&
                                    SyncCollections.PERAWATAN_JADWAL !in failedCollections &&
                                    resolvedBatch.containsKey(SyncCollections.PERAWATAN_JADWAL)
                            )
                            if (attachGeneration.get() != generation || activeDepotId != depotId) return@launch
                            pendingCursorAdvance.forEach { (readyCol, readyDocs) ->
                                advanceDeltaCursor(
                                    depotId = depotId,
                                    colName = readyCol,
                                    docs = readyDocs,
                                    isFromCache = false,
                                    markInitializedIfEmpty = (getDeltaCursor(depotId, readyCol) == null)
                                )
                            }
                            pendingCursorAdvance.clear()

                            if (role == DepotRole.OWNER && !hasSeededInitialOwnerPush) {
                                hasSeededInitialOwnerPush = true
                                if (bootstrapCollections.isNotEmpty()) {
                                    pendingSyncSupport.enqueueMissingLocalRecordsForOwner(
                                        activeUid = activeUid,
                                        lastOwnerUidKey = KEY_LAST_OWNER_UID,
                                        sourceSnapshots = resolvedBatch,
                                        allowedCollections = bootstrapCollections
                                    )
                                }
                                flushPendingQueueInternal()
                            }
                        } else {
                            applyChangedDocuments(colName, snapshot.documentChanges)
                            if (!isFromCache) {
                                advanceDeltaCursor(
                                    depotId = depotId,
                                    colName = colName,
                                    docs = snapshot.documents,
                                    isFromCache = false,
                                    markInitializedIfEmpty = (cursor == null)
                                )
                            }
                        }

                        _state.update {
                            val onlineNow = checkIsOnline()
                            it.copy(
                                status = when {
                                    isTerminalBlockingStatus(it.status) -> it.status
                                    !onlineNow -> SyncConnectionStatus.OFFLINE
                                    it.pendingCount > 0 -> SyncConnectionStatus.SYNCING
                                    else -> SyncConnectionStatus.LIVE
                                },
                                isOnline = onlineNow,
                                lastSyncedAt = System.currentTimeMillis(),
                                errorMessage = null,
                                activeListenerCount = collectionListeners.size,
                                expectedListenerCount = collections.size
                            )
                        }
                    }
                }
            }
            collectionListeners[colName]?.remove()
            collectionListeners[colName] = registration
        }
        updateListenerHealthState()
    }

    private fun attachMissingCollectionListeners(
        firestore: FirebaseFirestore,
        depotId: String,
        role: DepotRole,
        targetCollections: List<String>
    ) {
        val generation = attachGeneration.get()
        val depotRef = firestore.collection("depots").document(depotId)
        val expectedColsCount = expectedCollectionsForRole(role).size
        targetCollections.forEach { colName ->
            if (collectionListeners.containsKey(colName)) return@forEach
            val path = "depots/$depotId/$colName"
            val cursor = getDeltaCursor(depotId, colName)
            val query = if (cursor != null) {
                depotRef.collection(colName).whereGreaterThan("serverUpdatedAt", cursor)
            } else {
                depotRef.collection(colName)
            }
            var isInitialForRecovery = true
            val registration = query.addSnapshotListener { snapshot, error ->
                if (attachGeneration.get() != generation || activeDepotId != depotId) return@addSnapshotListener
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    collectionListeners.remove(colName)?.remove()
                    failedCollections.add(colName)
                    updateListenerHealthState()
                    if (checkIsOnline()) scheduleAutoRetry()
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val isFromCache = snapshot.metadata.isFromCache
                    scope.launch {
                        if (attachGeneration.get() != generation || activeDepotId != depotId) return@launch
                        failedCollections.remove(colName)
                        if (isInitialForRecovery) {
                            isInitialForRecovery = false
                            applySnapshotsInOrder(
                                snapshotsByCollection = mapOf(colName to snapshot.documents),
                                seedDefaultPerawatanIfEmpty = false
                            )
                        } else {
                            applyChangedDocuments(colName, snapshot.documentChanges)
                        }
                        if (!isFromCache) {
                            advanceDeltaCursor(
                                depotId = depotId,
                                colName = colName,
                                docs = snapshot.documents,
                                isFromCache = false,
                                markInitializedIfEmpty = (cursor == null)
                            )
                        }
                        _state.update {
                            val onlineNow = checkIsOnline()
                            it.copy(
                                status = when {
                                    isTerminalBlockingStatus(it.status) -> it.status
                                    !onlineNow -> SyncConnectionStatus.OFFLINE
                                    it.pendingCount > 0 -> SyncConnectionStatus.SYNCING
                                    else -> SyncConnectionStatus.LIVE
                                },
                                isOnline = onlineNow,
                                lastSyncedAt = System.currentTimeMillis(),
                                errorMessage = null,
                                activeListenerCount = collectionListeners.size,
                                expectedListenerCount = expectedColsCount
                            )
                        }
                    }
                }
            }
            collectionListeners[colName]?.remove()
            collectionListeners[colName] = registration
        }
        updateListenerHealthState()
    }

    private fun detachCollectionListeners() {
        attachGeneration.incrementAndGet()
        collectionListeners.values.forEach { it.remove() }
        collectionListeners.clear()
        failedCollections.clear()
        updateListenerHealthState()
    }

    private fun observePendingQueue() {
        pendingObserverJob?.cancel()
        pendingObserverJob = scope.launch {
            kotlinx.coroutines.flow.combine(
                db.pendingSyncDao().observeAllPending(),
                profileStore.pendingSyncFlow
            ) { pendingItems, hasProfilePending ->
                val breakdown = LinkedHashMap<String, Int>()
                for (item in pendingItems) {
                    breakdown[item.collectionName] = (breakdown[item.collectionName] ?: 0) + 1
                }
                if (hasProfilePending && activeRole == DepotRole.OWNER) {
                    breakdown[SyncCollections.PROFIL] = 1
                }
                val totalCount = pendingItems.size + (if (hasProfilePending && activeRole == DepotRole.OWNER) 1 else 0)
                totalCount to breakdown.toMap()
            }.collect { (count, breakdown) ->
                val isOnline = checkIsOnline()
                val isOfflineLocal = isOfflineLocalSession()
                val expectedCols = if (activeDepotId.isBlank() || isOfflineLocal) 0 else expectedCollectionsForRole(activeRole).size
                _state.update {
                    val nextStatus = when {
                        isOfflineLocal -> SyncConnectionStatus.OFFLINE
                        isTerminalBlockingStatus(it.status) -> it.status
                        !isOnline -> SyncConnectionStatus.OFFLINE
                        count > 0 -> SyncConnectionStatus.SYNCING
                        activeDepotId.isNotBlank() && collectionListeners.isNotEmpty() -> SyncConnectionStatus.LIVE
                        else -> it.status
                    }
                    it.copy(
                        pendingCount = count,
                        pendingByCollection = breakdown,
                        isOnline = isOnline,
                        status = nextStatus,
                        activeListenerCount = collectionListeners.size,
                        expectedListenerCount = expectedCols
                    )
                }
                if (count > 0 && isOnline && !isOfflineLocal && activeDepotId.isNotBlank() && !isTerminalBlockingStatus(_state.value.status)) {
                    requestDebouncedPush()
                }
            }
        }
    }

    /**
     * Memicu pengiriman antrean pending_sync ke cloud Firestore secara asinkron dengan debounce.
     * Mencegah pemanggilan jaringan berlebih saat mutasi data kasir berlangsung secara beruntun.
     */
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
    ) {
        val uid = activeUid ?: return
        if (uid == OfflineSessionManager.OFFLINE_LOCAL_UID) return
        val depotId = targetDepotId.ifBlank { return }
        if (isTerminalBlockingStatus(_state.value.status)) return
        if (!checkIsOnline()) {
            _state.update { it.copy(isOnline = false, status = SyncConnectionStatus.OFFLINE) }
            return
        }

        flushMutex.withLock {
            if (targetRole == DepotRole.OWNER && profileStore.hasPendingSync(uid)) {
                try {
                    membershipAndProfileSync.pushProfileToCloudInternal(
                        firestore = firestoreProvider(),
                        uid = uid,
                        depotId = depotId,
                        profile = profileStore.currentProfile()
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppLogger.w(TAG, "Pending profile flush failed: ${e.message}")
                }
            }

            val allPending = db.pendingSyncDao().getAllPending()
            if (allPending.isEmpty()) {
                _state.update {
                    it.copy(
                        isOnline = true,
                        status = if (collectionListeners.isNotEmpty()) SyncConnectionStatus.LIVE else it.status
                    )
                }
                return
            }

            _state.update { it.copy(status = SyncConnectionStatus.SYNCING, errorMessage = null) }
            val firestore = firestoreProvider()
            val depotRef = firestore.collection("depots").document(depotId)

            val ordered = SyncBatchHelper.sortByPriority(allPending)

            var touchedKurir = false
            var anyWriteSucceeded = false
            var hitTransientError = false
            var lastError: Exception? = null
            var lastPermissionError: Exception? = null
            val skippedPermissionItems = mutableListOf<String>()

            val startedAsActiveDepot = (targetDepotId == activeDepotId)
            val totalToFlush = ordered.size.coerceAtLeast(1)

            val allowedOrdered = mutableListOf<PendingSyncEntity>()
            val staffBlockedItems = mutableListOf<PendingSyncEntity>()
            for (item in ordered) {
                if (targetRole == DepotRole.STAFF && SyncBatchHelper.isOwnerOnlyCollection(item.collectionName)) {
                    staffBlockedItems.add(item)
                } else {
                    allowedOrdered.add(item)
                }
            }
            if (staffBlockedItems.isNotEmpty()) {
                pendingSyncSupport.removePendingInBatches(staffBlockedItems)
            }

            suspend fun flushSingleItem(
                item: PendingSyncEntity,
                precomputedPayload: Map<String, Any?>? = null
            ): Boolean {
                val itemKey = "${item.collectionName}:${item.syncId}"
                val path = "depots/$depotId/${item.collectionName}/${item.syncId}"
                return try {
                    val payload = precomputedPayload ?: documentMapper.buildDocumentPayload(item)
                    if (payload == null) {
                        db.pendingSyncDao().removeIfNotNewer(item.collectionName, item.syncId, item.updatedAt)
                        permissionDeniedAttempts.remove(itemKey)
                        return true
                    }

                    withTimeout(20_000L) {
                        withRetry {
                            depotRef.collection(item.collectionName)
                                .document(item.syncId)
                                .set(payload)
                                .await()
                        }
                    }
                    db.pendingSyncDao().removeIfNotNewer(item.collectionName, item.syncId, item.updatedAt)
                    permissionDeniedAttempts.remove(itemKey)
                    anyWriteSucceeded = true

                    if (item.collectionName == SyncCollections.KURIR) {
                        touchedKurir = true
                    }
                    true
                } catch (e: CancellationException) {
                    _state.update { it.copy(syncStageLabel = null, syncProgressFraction = null) }
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.WRITE, path)
                    val code = pendingSyncSupport.unwrapFirestoreException(e)?.code
                    if (code == FirebaseFirestoreException.Code.INVALID_ARGUMENT ||
                        code == FirebaseFirestoreException.Code.OUT_OF_RANGE ||
                        code == FirebaseFirestoreException.Code.DATA_LOSS
                    ) {
                        db.pendingSyncDao().removeIfNotNewer(item.collectionName, item.syncId, item.updatedAt)
                        permissionDeniedAttempts.remove(itemKey)
                        lastError = e
                        true
                    } else if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                        code == FirebaseFirestoreException.Code.FAILED_PRECONDITION
                    ) {
                        lastPermissionError = e
                        lastError = e
                        skippedPermissionItems.add(itemKey)
                        true
                    } else {
                        lastError = e
                        hitTransientError = true
                        false
                    }
                }
            }

            val batches = SyncBatchHelper.partitionIntoBatches(allowedOrdered)
            var processedCount = staffBlockedItems.size

            batchLoop@ for (batchItems in batches) {
                if (activeUid != uid || (startedAsActiveDepot && activeDepotId != depotId)) {
                    return
                }
                if (batchItems.size == 1) {
                    val item = batchItems.first()
                    processedCount++
                    if (startedAsActiveDepot) {
                        val colLabel = collectionDisplayLabel(item.collectionName)
                        val progress = (processedCount.toFloat() / totalToFlush.toFloat()).coerceIn(0.05f, 1.0f)
                        _state.update {
                            it.copy(
                                syncStageLabel = context.getString(
                                    R.string.sync_stage_flushing_item,
                                    colLabel,
                                    processedCount.coerceAtMost(totalToFlush),
                                    totalToFlush
                                ),
                                syncProgressFraction = progress
                            )
                        }
                    }
                    if (!flushSingleItem(item)) break@batchLoop
                    continue
                }

                val prepared = mutableListOf<Pair<PendingSyncEntity, Map<String, Any?>>>()
                val nullPayloadItems = mutableListOf<PendingSyncEntity>()
                for (item in batchItems) {
                    val payload = documentMapper.buildDocumentPayload(item)
                    if (payload == null) {
                        nullPayloadItems.add(item)
                    } else {
                        prepared.add(item to payload)
                    }
                }
                if (nullPayloadItems.isNotEmpty()) {
                    pendingSyncSupport.removePendingInBatches(nullPayloadItems)
                    nullPayloadItems.forEach {
                        permissionDeniedAttempts.remove("${it.collectionName}:${it.syncId}")
                    }
                    processedCount += nullPayloadItems.size
                }
                if (prepared.isEmpty()) continue

                val colName = prepared.first().first.collectionName
                val batchEndIndex = (processedCount + prepared.size).coerceAtMost(totalToFlush)
                if (startedAsActiveDepot) {
                    val colLabel = collectionDisplayLabel(colName)
                    val progress = (batchEndIndex.toFloat() / totalToFlush.toFloat()).coerceIn(0.05f, 1.0f)
                    _state.update {
                        it.copy(
                            syncStageLabel = context.getString(
                                R.string.sync_stage_flushing_item,
                                colLabel,
                                batchEndIndex,
                                totalToFlush
                            ),
                            syncProgressFraction = progress
                        )
                    }
                }

                val batchPath = "depots/$depotId/$colName (batch:${prepared.size})"
                try {
                    withTimeout(25_000L) {
                        withRetry {
                            val writeBatch = firestore.batch()
                            val colRef = depotRef.collection(colName)
                            prepared.forEach { (item, payload) ->
                                writeBatch.set(colRef.document(item.syncId), payload)
                            }
                            writeBatch.commit().await()
                        }
                    }
                    pendingSyncSupport.removePendingInBatches(prepared.map { it.first })
                    prepared.forEach { (item, _) ->
                        permissionDeniedAttempts.remove("${item.collectionName}:${item.syncId}")
                    }
                    anyWriteSucceeded = true
                    if (colName == SyncCollections.KURIR) {
                        touchedKurir = true
                    }
                    processedCount += prepared.size
                } catch (e: CancellationException) {
                    _state.update { it.copy(syncStageLabel = null, syncProgressFraction = null) }
                    throw e
                } catch (e: Exception) {
                    val code = pendingSyncSupport.unwrapFirestoreException(e)?.code
                    if (SyncBatchHelper.shouldFallbackToSingleItem(code)) {
                        for ((item, payload) in prepared) {
                            if (activeUid != uid || (startedAsActiveDepot && activeDepotId != depotId)) {
                                return
                            }
                            processedCount++
                            if (!flushSingleItem(item, precomputedPayload = payload)) break@batchLoop
                        }
                    } else {
                        handleFirestoreError(e, OperationType.WRITE, batchPath)
                        lastError = e
                        hitTransientError = true
                        break@batchLoop
                    }
                }
            }

            if (skippedPermissionItems.isNotEmpty() && (anyWriteSucceeded || targetRole == DepotRole.OWNER)) {
                for (badKey in skippedPermissionItems) {
                    val attempts = (permissionDeniedAttempts[badKey] ?: 0) + 1
                    permissionDeniedAttempts[badKey] = attempts
                    if (attempts >= 3) {
                        val parts = badKey.split(":", limit = 2)
                        if (parts.size == 2) {
                            AppLogger.w(TAG, "Dropped blocked sync item after $attempts PERMISSION_DENIED attempts: $badKey")
                            db.pendingSyncDao().remove(parts[0], parts[1])
                        }
                        permissionDeniedAttempts.remove(badKey)
                    }
                }
            } else if (!anyWriteSucceeded && lastPermissionError != null && targetRole == DepotRole.STAFF) {
                scope.launch { recheckStaffConnection() }
            }

            if (touchedKurir && targetRole == DepotRole.OWNER && activeDepotId == depotId) {
                try {
                    withTimeout(10_000L) {
                        membershipAndProfileSync.ensureDepotAndStaffLinks(firestore, depotId, uid, activeEmail)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.WRITE, "depots/$depotId")
                }
            }

            if (hitTransientError) {
                val err = lastError ?: IllegalStateException("Sync transient error")
                val online = checkIsOnline()
                _state.update {
                    it.copy(
                        isOnline = online,
                        status = if (!online) SyncConnectionStatus.OFFLINE else SyncConnectionStatus.ERROR,
                        errorMessage = friendlyError(err),
                        syncStageLabel = null,
                        syncProgressFraction = null
                    )
                }
                if (online) {
                    scheduleAutoRetry()
                }
                return
            }

            val blockingError = lastError
            if (!anyWriteSucceeded && blockingError != null) {
                val online = checkIsOnline()
                _state.update {
                    it.copy(
                        isOnline = online,
                        status = if (!online) SyncConnectionStatus.OFFLINE else SyncConnectionStatus.ERROR,
                        errorMessage = friendlyError(blockingError),
                        syncStageLabel = null,
                        syncProgressFraction = null
                    )
                }
                if (online && skippedPermissionItems.isNotEmpty()) {
                    scheduleAutoRetry()
                }
                return
            }

            autoRetryCount = 0
            val remaining = db.pendingSyncDao().getQueueSize()
            _state.update {
                it.copy(
                    isOnline = true,
                    pendingCount = remaining,
                    status = when {
                        isTerminalBlockingStatus(it.status) -> it.status
                        remaining == 0 -> SyncConnectionStatus.LIVE
                        else -> SyncConnectionStatus.SYNCING
                    },
                    lastSyncedAt = System.currentTimeMillis(),
                    errorMessage = lastError?.let { err -> friendlyError(err) },
                    syncStageLabel = null,
                    syncProgressFraction = null,
                    autoRetryAttempt = 0,
                    isAutoRetryScheduled = false
                )
            }
        }
    }

    private fun attachUserProfileListener(uid: String) {
        userProfileListener?.remove()
        val firestore = firestoreProvider()
        userProfileListener = firestore.collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, "users/$uid")
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists() && activeUid == uid) {
                    val data = snapshot.data ?: return@addSnapshotListener
                    val updated = profileStore.applyRemoteUserProfile(uid, data)
                    if (activeRole == DepotRole.OWNER &&
                        activeDepotId.isNotBlank() &&
                        !snapshot.metadata.hasPendingWrites() &&
                        lastDepotMirroredTier != null &&
                        lastDepotMirroredTier != updated.subscriptionTier &&
                        checkIsOnline()
                    ) {
                        val targetDepot = activeDepotId
                        profileSyncJob?.cancel()
                        profileSyncJob = scope.launch {
                            runCatching {
                                membershipAndProfileSync.mirrorTierToDepot(firestore, targetDepot, updated.subscriptionTier)
                            }
                        }
                    }
                }
            }
    }

    private fun attachDepotDocListener(
        firestore: FirebaseFirestore,
        depotId: String,
        uid: String,
        role: DepotRole
    ) {
        depotDocListener?.remove()
        val roleStr = if (role == DepotRole.STAFF) DepotProfile.ROLE_STAFF else DepotProfile.ROLE_OWNER
        depotDocListener = firestore.collection("depots").document(depotId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, "depots/$depotId")
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists() && activeUid == uid && activeDepotId == depotId) {
                    val data = snapshot.data ?: return@addSnapshotListener
                    lastDepotMirroredTier = (data["subscriptionTier"] as? String)
                        ?.trim()
                        ?.uppercase()
                        ?.let { if (it == DepotProfile.TIER_PRO) DepotProfile.TIER_PRO else DepotProfile.TIER_FREE }
                    profileStore.applyRemoteDepotProfile(uid, roleStr, data)
                }
            }
    }

    /**
     * Menyimpan perubahan profil pemilik & depot secara offline-first lalu menyinkronkannya ke Cloud
     * (`users/{uid}` dan `depots/{depotId}`) agar perangkat karyawan otomatis memakai identitas terbaru.
     */
    suspend fun saveDepotProfile(
        ownerName: String,
        depotName: String,
        phoneNumber: String,
        address: String,
        receiptFooter: String
    ): Result<DepotProfile> {
        val uid = activeUid ?: return Result.failure(IllegalStateException("Belum masuk ke akun Google nih"))
        if (activeRole != DepotRole.OWNER) {
            return Result.failure(IllegalStateException("Hanya Pemilik Depot yang bisa ubah profil ya"))
        }
        val saved = profileStore.saveOwnerEdit(
            uid = uid,
            ownerName = ownerName,
            depotName = depotName,
            phoneNumber = phoneNumber,
            address = address,
            receiptFooter = receiptFooter
        )
        val targetDepotId = activeDepotId.ifBlank { "depot_$uid" }
        if (!isOfflineLocalSession() && checkIsOnline()) {
            try {
                withTimeout(10_000L) {
                    membershipAndProfileSync.pushProfileToCloudInternal(
                        firestore = firestoreProvider(),
                        uid = uid,
                        depotId = targetDepotId,
                        profile = saved
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.w(TAG, "Profile cloud sync deferred (saved offline): ${e.message}")
            }
        }
        return Result.success(profileStore.currentProfile())
    }

    private fun registerNetworkCallback() {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                autoRetryCount = 0
                if (isOfflineLocalSession()) {
                    _state.update {
                        it.copy(
                            isOnline = true,
                            status = SyncConnectionStatus.OFFLINE
                        )
                    }
                    return
                }
                _state.update {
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
                if (failedCollections.isNotEmpty() && activeUid != null && activeDepotId.isNotBlank()) {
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

            override fun onLost(network: Network) {
                val stillOnline = checkIsOnline()
                _state.update {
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
        networkCallback = callback
        try {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(req, callback)
        } catch (_: Exception) {
            networkCallback = null
        }
    }

    private fun unregisterNetworkCallback() {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        networkCallback?.let { cb ->
            try {
                cm.unregisterNetworkCallback(cb)
            } catch (_: Exception) {
            }
        }
        networkCallback = null
    }

    private fun checkIsOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun friendlyError(e: Exception): String {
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

    private suspend fun hasAnyLocalCoreData(): Boolean {
        return db.produkDao().count() > 0 ||
            db.pelangganDao().count() > 0 ||
            db.transaksiDao().getAllOnce().isNotEmpty()
    }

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
