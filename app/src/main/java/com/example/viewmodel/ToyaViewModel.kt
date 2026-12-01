package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.dao.PelangganDashboardStats
import com.example.data.entity.DepotProfile
import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.Produk
import com.example.data.entity.TransaksiDetail
import com.example.data.repository.AppPreferencesState
import com.example.data.repository.ToyaThemeMode
import com.example.util.AppLogger
import com.example.util.FormatUtils
import com.example.util.ImportResult
import com.example.util.LastSessionInfo
import com.example.util.OfflineLocalSummary
import com.example.util.OfflineSessionManager
import com.example.util.RealtimeSyncState
import com.example.util.SyncSummary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Koordinator Inti & Dashboard ViewModel TOYA:
 * Khusus mengelola state global aplikasi: autentikasi & hak akses karyawan,
 * status sinkronisasi cloud pada [com.example.util.RealtimeSyncEngine], profil depot,
 * master data produk & kurir, navigasi & umpan balik global, serta ringkasan KPI [DashboardSummaryUiState].
 */
class ToyaViewModel(
    application: Application,
    internal val sharedDeps: ToyaSharedDependencies
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, ToyaSharedDependencies(application))

    init {
        sharedDeps.retain()
    }

    private val db get() = sharedDeps.db
    private val syncEngine get() = sharedDeps.syncEngine
    private val repository get() = sharedDeps.repository

    val appPreferences: StateFlow<AppPreferencesState> = sharedDeps.appPreferences
    val isAppPreferencesLoaded: StateFlow<Boolean> = sharedDeps.isAppPreferencesLoaded
    val isInitialDataLoaded: StateFlow<Boolean> = sharedDeps.isInitialDataLoaded
    val isBusyAction: StateFlow<Boolean> = sharedDeps.isBusyAction
    val busyActionMessage: StateFlow<String?> = sharedDeps.busyActionMessage
    val currentDateTick: StateFlow<Long> = sharedDeps.perawatanDateTick

    fun refreshDateIfNeeded() = sharedDeps.refreshPerawatanDateIfNeeded()

    fun setThemeMode(mode: ToyaThemeMode) {
        viewModelScope.launch {
            sharedDeps.appPreferencesRepository.setThemeMode(mode)
        }
    }

    fun markFirstRunTourCompleted(completed: Boolean = true) {
        viewModelScope.launch {
            sharedDeps.appPreferencesRepository.setFirstRunTourCompleted(completed)
        }
    }

    fun toggleHelpChecklistStep(stepId: String) {
        viewModelScope.launch {
            sharedDeps.appPreferencesRepository.toggleHelpChecklistStep(stepId)
        }
    }

    fun markHelpChecklistStepDone(stepId: String) {
        viewModelScope.launch {
            sharedDeps.appPreferencesRepository.markHelpChecklistStepDone(stepId)
        }
    }

    val currentScreen: StateFlow<ToyaScreen> = sharedDeps.currentScreen
    val snackbarEvent: StateFlow<ToyaSnackbarEvent?> = sharedDeps.snackbarEvent
    val snackbarMessage: StateFlow<String?> = sharedDeps.snackbarMessage

    fun navigateTo(screen: ToyaScreen) = sharedDeps.navigateTo(screen)
    fun navigateBack() = sharedDeps.navigateBack()
    fun showSnackbar(
        message: String,
        actionLabel: String? = null,
        isLongDuration: Boolean = false,
        onAction: (() -> Unit)? = null
    ) = sharedDeps.showSnackbar(message, actionLabel, isLongDuration, onAction)

    fun clearSnackbar() = sharedDeps.clearSnackbar()

    val allProduk: StateFlow<List<Produk>> = sharedDeps.allProduk
    val allKurir: StateFlow<List<Kurir>> = sharedDeps.allKurir
    val kurirByIdMap: StateFlow<Map<Int, String>> = sharedDeps.kurirByIdMap

    val realtimeSyncState: StateFlow<RealtimeSyncState> = sharedDeps.realtimeSyncState
    val depotProfile: StateFlow<DepotProfile> = sharedDeps.depotProfile
    val hasPendingProfileSync: StateFlow<Boolean> = sharedDeps.hasPendingProfileSync

    private val _isSyncingCloud = MutableStateFlow(false)
    val isSyncingCloud: StateFlow<Boolean> = _isSyncingCloud.asStateFlow()

    private val _activeSyncPushMode = MutableStateFlow<Boolean?>(null)
    val activeSyncPushMode: StateFlow<Boolean?> = _activeSyncPushMode.asStateFlow()

    private val _cloudSyncError = MutableStateFlow<String?>(null)
    val cloudSyncError: StateFlow<String?> = _cloudSyncError.asStateFlow()

    private val _lastSyncSummary = MutableStateFlow<SyncSummary?>(null)
    val lastSyncSummary: StateFlow<SyncSummary?> = _lastSyncSummary.asStateFlow()

    val isOfflineLocalSession: StateFlow<Boolean> = sharedDeps.isOfflineLocalSession
    val isSignedInCloud: StateFlow<Boolean> = sharedDeps.isSignedInCloud
    val isKaryawan: StateFlow<Boolean> = sharedDeps.isKaryawan
    val activeKaryawan: StateFlow<Kurir?> = sharedDeps.activeKaryawan

    val offlineLocalSummary: StateFlow<OfflineLocalSummary> = combine(
        db.pelangganDao().observeActiveCount(),
        db.transaksiDao().observeActiveCount(),
        db.produkDao().observeCount(),
        realtimeSyncState
    ) { activePelanggan, activeTransaksi, produkCount, sync ->
        OfflineLocalSummary(
            pelangganCount = activePelanggan,
            transaksiCount = activeTransaksi,
            produkCount = produkCount,
            pendingCount = sync.pendingCount
        )
    }.distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OfflineLocalSummary())

    fun isUserKaryawan(): Boolean = sharedDeps.isUserKaryawan()

    private data class DashboardWindowKey(
        val dateTick: Long,
        val isKaryawan: Boolean,
        val activeKaryawan: Kurir?
    )

    private data class DashboardBoundedFinanceInputs(
        val transaksiList: List<TransaksiDetail>,
        val pengeluaranList: List<Pengeluaran>,
        val kasbonLogs: List<KasbonLog>,
        val ownedPelangganIds: Set<Int>?
    )

    private data class DashboardAggregateCounts(
        val pelangganStats: PelangganDashboardStats,
        val activeTransaksiCount: Int,
        val activeKurirCount: Int,
        val produkCount: Int
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val dashboardSummaryUiState: StateFlow<DashboardSummaryUiState> = combine(
        sharedDeps.perawatanDateTick,
        isKaryawan,
        activeKaryawan
    ) { dateTick, karyawan, kurir ->
        DashboardWindowKey(dateTick = dateTick, isKaryawan = karyawan, activeKaryawan = kurir)
    }.distinctUntilChanged()
        .flatMapLatest { key ->
            val now = System.currentTimeMillis()
            val todayStart = FormatUtils.getStartOfDay(now)
            val monthStart = FormatUtils.getStartOfMonth(now)
            val prevThirteenDaysStart = FormatUtils.getStartOfDay(now - 13L * 86_400_000L)
            val lookbackStart = minOf(monthStart, prevThirteenDaysStart)

            val activeKurirId = key.activeKaryawan?.id
            val pelangganStatsFlow: Flow<PelangganDashboardStats> = when {
                !key.isKaryawan -> db.pelangganDao().observeDashboardStats()
                activeKurirId != null -> db.pelangganDao().observeDashboardStatsByKurir(activeKurirId)
                else -> flowOf(PelangganDashboardStats())
            }
            val activeTxCountFlow: Flow<Int> = when {
                !key.isKaryawan -> db.transaksiDao().observeActiveCount()
                activeKurirId != null -> db.transaksiDao().observeActiveCountByKurir(activeKurirId)
                else -> flowOf(0)
            }
            val ownedPelangganIdsFlow: Flow<Set<Int>?> = when {
                !key.isKaryawan -> flowOf(null)
                activeKurirId != null -> db.pelangganDao().observeActiveIdsByKurir(activeKurirId).map { it.toSet() }
                else -> flowOf(emptySet())
            }
            val pengeluaranFlow: Flow<List<Pengeluaran>> = if (key.isKaryawan) {
                flowOf(emptyList())
            } else {
                db.pengeluaranDao().observeFrom(todayStart)
            }

            val financeInputsFlow = combine(
                db.transaksiDao().observeForDashboardWindow(lookbackStart),
                pengeluaranFlow,
                db.kasbonLogDao().observeFrom(lookbackStart),
                ownedPelangganIdsFlow
            ) { transaksiList, pengeluaranList, kasbonLogs, ownedIds ->
                DashboardBoundedFinanceInputs(
                    transaksiList = transaksiList,
                    pengeluaranList = pengeluaranList,
                    kasbonLogs = kasbonLogs,
                    ownedPelangganIds = ownedIds
                )
            }

            val aggregateCountsFlow = combine(
                pelangganStatsFlow,
                activeTxCountFlow,
                db.kurirDao().observeActiveCount(),
                db.produkDao().observeCount()
            ) { pelangganStats, activeTxCount, activeKurirCount, produkCount ->
                DashboardAggregateCounts(
                    pelangganStats = pelangganStats,
                    activeTransaksiCount = activeTxCount,
                    activeKurirCount = activeKurirCount,
                    produkCount = produkCount
                )
            }

            combine(financeInputsFlow, aggregateCountsFlow) { fin, counts ->
                ToyaViewModelSupport.buildDashboardSummaryUiState(
                    transaksiList = fin.transaksiList,
                    pengeluaranList = fin.pengeluaranList,
                    kasbonLogs = fin.kasbonLogs,
                    ownedPelangganIds = fin.ownedPelangganIds,
                    pelangganStats = counts.pelangganStats,
                    activeTransaksiCount = counts.activeTransaksiCount,
                    activeKurirCount = counts.activeKurirCount,
                    produkCount = counts.produkCount,
                    isKaryawan = key.isKaryawan,
                    activeKaryawan = key.activeKaryawan
                )
            }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummaryUiState())

    // --- Manajemen Sesi & Sinkronisasi Realtime ---

    fun startRealtimeSync(uid: String, email: String?, displayName: String? = null) {
        val resolvedUser = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        }
        sharedDeps._activeAuthUid.value = uid
        sharedDeps._currentUserEmail.value = email ?: resolvedUser?.email
        val resolvedDisplayName = displayName?.takeIf { it.isNotBlank() } ?: resolvedUser?.displayName
        syncEngine.start(uid, email, resolvedDisplayName)
    }

    fun isPersistedOfflineModeActive(): Boolean = syncEngine.offlineSessionManager.isOfflineModeActive()

    fun getLastSessionInfo(): LastSessionInfo? = syncEngine.offlineSessionManager.getLastSession()

    fun enterOfflineLocalMode(displayName: String? = null) {
        sharedDeps._activeAuthUid.value = OfflineSessionManager.OFFLINE_LOCAL_UID
        sharedDeps._currentUserEmail.value = null
        syncEngine.startOfflineLocal(displayName)
    }

    fun exitOfflineSessionKeepLocalData() {
        syncEngine.offlineSessionManager.setOfflineModeActive(false)
        sharedDeps.resetToDashboard()
        stopRealtimeSync()
    }

    fun stopRealtimeSync() {
        sharedDeps._activeAuthUid.value = null
        sharedDeps._currentUserEmail.value = null
        syncEngine.stop()
    }

    fun confirmAsNewOwner() {
        syncEngine.confirmAsNewOwner()
        showSnackbar(sharedDeps.appString(R.string.msg_depot_ready))
    }

    fun recheckStaffConnection(onResult: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            val connected = syncEngine.recheckStaffConnection()
            if (connected) {
                showSnackbar(sharedDeps.appString(R.string.msg_staff_linked_success))
            } else {
                val email = sharedDeps._currentUserEmail.value.orEmpty()
                showSnackbar(sharedDeps.appString(R.string.msg_staff_link_not_found, email))
            }
            onResult?.invoke(connected)
        }
    }

    fun switchToStaffWaitingMode(forceDiscardPending: Boolean = false) {
        viewModelScope.launch {
            val remaining = syncEngine.flushPendingBeforeSignOut(timeoutMs = 6_000L)
            if (remaining > 0 && !forceDiscardPending) {
                showSnackbar(
                    sharedDeps.appString(R.string.switch_staff_pending_blocked_snackbar, remaining)
                )
                return@launch
            }
            val connected = syncEngine.switchToStaffWaitingMode()
            if (connected) {
                showSnackbar(sharedDeps.appString(R.string.msg_staff_switched_success))
            } else {
                showSnackbar(sharedDeps.appString(R.string.msg_staff_waiting_link))
            }
        }
    }

    fun flushPendingBeforeSignOut(onResult: (Int) -> Unit) {
        viewModelScope.launch {
            sharedDeps.setBusyOverlay(true)
            val remaining = try {
                syncEngine.flushPendingBeforeSignOut(timeoutMs = 10_000L)
            } finally {
                sharedDeps.setBusyOverlay(false)
            }
            onResult(remaining)
        }
    }

    fun retryFailedSyncItems() {
        viewModelScope.launch {
            val count = syncEngine.retryFailedSyncItems()
            if (count > 0) {
                showSnackbar(sharedDeps.appString(R.string.sync_failed_retried_snackbar, count))
            }
        }
    }

    fun dismissFailedSyncItems() {
        viewModelScope.launch {
            val count = syncEngine.dismissFailedSyncItems()
            if (count > 0) {
                showSnackbar(sharedDeps.appString(R.string.sync_failed_dismissed_snackbar, count))
            }
        }
    }

    suspend fun clearLocalDataForLogout() {
        try {
            syncEngine.flushPendingBeforeSignOut(timeoutMs = 5_000L)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w("ToyaViewModel", "Flush sinkronisasi sebelum logout gagal: ${e.message}")
        }
        sharedDeps._activeAuthUid.value = null
        sharedDeps._currentUserEmail.value = null
        syncEngine.stop()
        try {
            syncEngine.clearLocalData()
        } catch (e: Exception) {
            AppLogger.w("ToyaViewModel", "Failed to clear local data on logout", e)
            showSnackbar(sharedDeps.appString(R.string.error_delete_local))
        }
    }

    fun deleteAccountAndData(
        onComplete: (Boolean) -> Unit = {},
        onReauthRequired: (() -> Unit)? = null
    ) = ToyaViewModelOperationsDelegate.deleteAccountAndData(
        sharedDeps = sharedDeps,
        scope = viewModelScope,
        onComplete = onComplete,
        onReauthRequired = onReauthRequired
    )

    override fun onCleared() {
        super.onCleared()
        sharedDeps.release()
    }

    // --- Profil Depot ---

    fun saveDepotProfile(
        ownerName: String,
        depotName: String,
        phoneNumber: String,
        address: String,
        receiptFooter: String,
        onComplete: ((Boolean) -> Unit)? = null
    ) = ToyaViewModelOperationsDelegate.saveDepotProfile(
        sharedDeps = sharedDeps,
        scope = viewModelScope,
        ownerName = ownerName,
        depotName = depotName,
        phoneNumber = phoneNumber,
        address = address,
        receiptFooter = receiptFooter,
        onComplete = onComplete
    )

    fun quickSaveDepotProfile(
        depotName: String,
        address: String,
        phoneNumber: String = depotProfile.value.phoneNumber,
        onComplete: (DepotProfile) -> Unit
    ) = ToyaViewModelOperationsDelegate.quickSaveDepotProfile(
        sharedDeps = sharedDeps,
        scope = viewModelScope,
        depotName = depotName,
        address = address,
        phoneNumber = phoneNumber,
        onComplete = onComplete
    )

    // --- Master Data CRUD: Produk & Kurir ---

    fun addProduk(nama: String, harga: Double) =
        ToyaViewModelOperationsDelegate.addProduk(sharedDeps, viewModelScope, nama, harga)

    fun updateProduk(produk: Produk) =
        ToyaViewModelOperationsDelegate.updateProduk(sharedDeps, viewModelScope, produk)

    fun deleteProduk(produk: Produk) =
        ToyaViewModelOperationsDelegate.deleteProduk(sharedDeps, viewModelScope, produk)

    fun addKurir(
        nama: String,
        komisi: Double,
        email: String = "",
        aksesAktif: Boolean = true
    ) = ToyaViewModelOperationsDelegate.addKurir(
        sharedDeps = sharedDeps,
        scope = viewModelScope,
        nama = nama,
        komisi = komisi,
        email = email,
        aksesAktif = aksesAktif
    )

    fun updateKurir(kurir: Kurir) =
        ToyaViewModelOperationsDelegate.updateKurir(sharedDeps, viewModelScope, kurir)

    fun deleteKurir(kurir: Kurir) =
        ToyaViewModelOperationsDelegate.deleteKurir(sharedDeps, viewModelScope, kurir)

    // --- Cadangan Darurat, Ekspor/Impor JSON, & Sinkronisasi Cloud Manual ---

    fun exportEmergencyBackupJson(context: Context) =
        ToyaViewModelSupport.exportEmergencyBackupJson(context, sharedDeps)

    fun exportFullBackupJson(
        context: Context,
        pelangganOverride: List<Pelanggan>? = null,
        transaksiOverride: List<TransaksiDetail>? = null,
        produkOverride: List<Produk>? = null,
        kurirOverride: List<Kurir>? = null
    ) = ToyaViewModelSupport.exportFullBackupJson(
        context = context,
        sharedDeps = sharedDeps,
        pelangganOverride = pelangganOverride,
        transaksiOverride = transaksiOverride,
        produkOverride = produkOverride,
        kurirOverride = kurirOverride
    )

    fun exportAllDataCsv(
        context: Context,
        transaksiOverride: List<TransaksiDetail>? = null,
        pelangganOverride: List<Pelanggan>? = null
    ) = ToyaViewModelSupport.exportAllDataCsv(
        context = context,
        sharedDeps = sharedDeps,
        transaksiOverride = transaksiOverride,
        pelangganOverride = pelangganOverride
    )

    fun importJsonData(jsonString: String, onFinished: ((ImportResult) -> Unit)? = null) {
        if (isUserKaryawan()) {
            val denied = ImportResult(
                success = false,
                message = sharedDeps.appString(R.string.msg_owner_only_import)
            )
            showSnackbar(denied.message)
            onFinished?.invoke(denied)
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, sharedDeps.appString(R.string.msg_importing_backup)) {
            val result = ToyaViewModelSupport.importJsonDataSuspend(
                app = getApplication(),
                sharedDeps = sharedDeps,
                jsonString = jsonString
            )
            showSnackbar(result.message)
            onFinished?.invoke(result)
        }
    }

    fun syncToCloud(context: Context, userId: String) {
        if (userId.isBlank() || userId == OfflineSessionManager.OFFLINE_LOCAL_UID) {
            showSnackbar(context.getString(R.string.offline_requires_google_sync))
            return
        }
        runCloudSync(context, pushLocalFirst = true, forceReenqueueAll = false)
    }

    fun forcePushAllLocalToCloud(context: Context, userId: String) {
        if (userId.isBlank() || userId == OfflineSessionManager.OFFLINE_LOCAL_UID) {
            showSnackbar(context.getString(R.string.offline_requires_google_sync))
            return
        }
        runCloudSync(context, pushLocalFirst = true, forceReenqueueAll = true)
    }

    fun retryPendingSyncNow() {
        clearCloudSyncError()
        syncEngine.retryPendingQueueNow()
    }

    fun restoreFromCloud(context: Context, userId: String) {
        if (userId.isBlank() || userId == OfflineSessionManager.OFFLINE_LOCAL_UID) {
            showSnackbar(context.getString(R.string.offline_requires_google_sync))
            return
        }
        runCloudSync(context, pushLocalFirst = false, forceReenqueueAll = false)
    }

    fun clearCloudSyncError() {
        _cloudSyncError.value = null
    }

    private fun runCloudSync(
        context: Context,
        pushLocalFirst: Boolean,
        forceReenqueueAll: Boolean = false
    ) = ToyaViewModelOperationsDelegate.runCloudSync(
        app = getApplication(),
        context = context,
        sharedDeps = sharedDeps,
        scope = viewModelScope,
        isSyncingCloud = _isSyncingCloud,
        activeSyncPushMode = _activeSyncPushMode,
        cloudSyncError = _cloudSyncError,
        lastSyncSummary = _lastSyncSummary,
        pushLocalFirst = pushLocalFirst,
        forceReenqueueAll = forceReenqueueAll
    )

    fun deleteAllData() =
        ToyaViewModelOperationsDelegate.deleteAllData(sharedDeps, viewModelScope)
}
