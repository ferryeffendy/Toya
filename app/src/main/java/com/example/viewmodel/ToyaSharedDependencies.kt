package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.R
import com.example.data.database.AppDatabase
import com.example.data.entity.DepotProfile
import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.PendingSyncEntity
import com.example.data.entity.Pengeluaran
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.data.entity.Produk
import com.example.data.entity.TransaksiDetail
import com.example.data.repository.AppPreferencesRepository
import com.example.data.repository.AppPreferencesState
import com.example.data.repository.ToyaRepository
import com.example.util.DepotRole
import com.example.util.KaryawanDashboardMetrics
import com.example.util.KaryawanScopeHelper
import com.example.util.OfflineSessionManager
import com.example.util.RealtimeSyncEngine
import com.example.util.RealtimeSyncState
import com.example.util.SyncConnectionStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

enum class ToyaScreen(val ownerOnly: Boolean = false) {
    DASHBOARD(ownerOnly = false),
    TRANSAKSI(ownerOnly = false),
    PELANGGAN(ownerOnly = false),
    KURIR(ownerOnly = true),
    PRODUK(ownerOnly = true),
    PENGELUARAN(ownerOnly = true),
    LAPORAN(ownerOnly = true),
    SETTINGS(ownerOnly = true),
    PERAWATAN(ownerOnly = true),
    HELP_CENTER(ownerOnly = false),
    SUPER_ADMIN(ownerOnly = true)
}

@Immutable
data class ToyaSnackbarEvent(
    val id: Long = System.nanoTime(),
    val message: String,
    val actionLabel: String? = null,
    val isLongDuration: Boolean = false,
    val onAction: (() -> Unit)? = null
)

@Immutable
data class TodaySummary(
    val galonTerjual: Int = 0,
    val pendapatanLunas: Double = 0.0,
    val piutangKasbon: Double = 0.0,
    val jumlahPesanan: Int = 0
)

/**
 * State ringkasan beranda teragregasi di background thread agar Main/Compose thread bebas kalkulasi berat.
 */
@Immutable
data class DashboardSummaryUiState(
    val todayKasMasuk: Double = 0.0,
    val todayLabaBersih: Double = 0.0,
    val todayPengeluaran: Double = 0.0,
    val ownerMarginPercent: Int = 0,
    val marginPercentText: String = "",
    val todayGallons: Int = 0,
    val todayOrderCount: Int = 0,
    val monthGallons: Int = 0,
    val projectedMonthGallons: Int = 0,
    val totalPiutangAktif: Double = 0.0,
    val customerCountText: String = "0",
    val activeKurirCount: Int = 0,
    val produkCount: Int = 0,
    val activeTransaksiCount: Int = 0,
    val activePelangganCount: Int = 0,
    val karyawanMetrics: KaryawanDashboardMetrics = KaryawanDashboardMetrics(),
    val sevenDayTrend: com.example.util.DashboardSevenDayTrend = com.example.util.DashboardSevenDayTrend()
)

data class ActiveReceiptDialog(
    val title: String,
    val receiptText: String,
    val customerPhone: String? = null,
    val data: Any? = null,
    val receiptBuilder: ((DepotProfile) -> String)? = null
)

/**
 * Wadah dependensi & state sesi bersama untuk seluruh ViewModel domain TOYA.
 * Menjamin hanya ada SATU instance [ToyaRepository], [AppPreferencesRepository], [RealtimeSyncEngine],
 * observer Room dasar, serta pengelola sesi/sinkronisasi agar tidak terjadi duplikasi listener.
 */
class ToyaSharedDependencies(val application: Application) {

    internal val sharedScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    internal val db: AppDatabase = AppDatabase.getInstance(application)
    internal val syncEngine: RealtimeSyncEngine = RealtimeSyncEngine(application, db)
    internal val repository: ToyaRepository = ToyaRepository(db, application) {
        syncEngine.scheduleFlush()
    }
    internal val appPreferencesRepository: AppPreferencesRepository = AppPreferencesRepository(application)

    val appPreferences: StateFlow<AppPreferencesState> = appPreferencesRepository.preferencesFlow
        .stateIn(sharedScope, SharingStarted.Eagerly, AppPreferencesState())

    private val _isAppPreferencesLoaded = MutableStateFlow(false)
    val isAppPreferencesLoaded: StateFlow<Boolean> = _isAppPreferencesLoaded.asStateFlow()

    private val _isInitialDataLoaded = MutableStateFlow(false)
    val isInitialDataLoaded: StateFlow<Boolean> = _isInitialDataLoaded.asStateFlow()

    private val _isBusyAction = MutableStateFlow(false)
    val isBusyAction: StateFlow<Boolean> = _isBusyAction.asStateFlow()

    private val _busyActionMessage = MutableStateFlow<String?>(null)
    val busyActionMessage: StateFlow<String?> = _busyActionMessage.asStateFlow()

    private val busyActionGuard = AtomicBoolean(false)

    // --- Single shared Room base streams (zero duplicate Room observers across ViewModels) ---
    val allProduk: StateFlow<List<Produk>> = repository.allProduk
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allKurir: StateFlow<List<Kurir>> = repository.allKurir
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), emptyList())

    internal val allKurirIncludingDeleted: StateFlow<List<Kurir>> = db.kurirDao()
        .observeAllIncludingDeleted()
        .stateIn(sharedScope, SharingStarted.Eagerly, emptyList())

    val allPelanggan: StateFlow<List<Pelanggan>> = repository.allPelanggan
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pelangganKasbon: StateFlow<List<Pelanggan>> = repository.pelangganKasbon
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPengeluaran: StateFlow<List<Pengeluaran>> = repository.allPengeluaran
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransaksi: StateFlow<List<TransaksiDetail>> = repository.allTransaksiWithDetail
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allKasbonLogs: StateFlow<List<KasbonLog>> = repository.allKasbonLogs
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allKasbonTransaksi: StateFlow<List<TransaksiDetail>> = repository.allKasbonTransaksiWithDetail
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPerawatanRaw: StateFlow<List<PerawatanItem>> = repository.allPerawatan
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPerawatanLogsRaw: StateFlow<List<PerawatanLog>> = repository.allPerawatanLogs
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPendingSyncItems: StateFlow<List<PendingSyncEntity>> = db.pendingSyncDao()
        .observeAllPending()
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val kurirByIdMap: StateFlow<Map<Int, String>> = allKurir
        .map { kurirs ->
            kurirs.mapNotNull { k ->
                k.nama.takeIf { it.isNotBlank() }?.let { k.id to it }
            }.toMap()
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // --- Cloud Sync & Session Role State ---
    val realtimeSyncState: StateFlow<RealtimeSyncState> = syncEngine.state
    val depotProfile: StateFlow<DepotProfile> = syncEngine.profileStore.profileFlow
    val hasPendingProfileSync: StateFlow<Boolean> = syncEngine.profileStore.pendingSyncFlow

    internal val _activeAuthUid = MutableStateFlow(
        try {
            Firebase.auth.currentUser?.uid
                ?: if (syncEngine.offlineSessionManager.isOfflineModeActive()) {
                    OfflineSessionManager.OFFLINE_LOCAL_UID
                } else {
                    null
                }
        } catch (_: Exception) {
            null
        }
    )

    internal val _currentUserEmail = MutableStateFlow(
        try {
            Firebase.auth.currentUser?.email
        } catch (_: Exception) {
            null
        }
    )

    val isOfflineLocalSession: StateFlow<Boolean> = _activeAuthUid
        .map { it == OfflineSessionManager.OFFLINE_LOCAL_UID }
        .distinctUntilChanged()
        .stateIn(
            sharedScope,
            SharingStarted.WhileSubscribed(5000),
            syncEngine.offlineSessionManager.isOfflineModeActive()
        )

    val isSignedInCloud: StateFlow<Boolean> = _activeAuthUid
        .map { !it.isNullOrBlank() && it != OfflineSessionManager.OFFLINE_LOCAL_UID }
        .distinctUntilChanged()
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), false)

    val isKaryawan: StateFlow<Boolean> = combine(
        realtimeSyncState,
        allKurir,
        _currentUserEmail,
        isOfflineLocalSession,
        depotProfile
    ) { sync, kurirs, email, offlineLocal, profile ->
        if (offlineLocal) {
            false
        } else {
            val lastRole = syncEngine.offlineSessionManager.getLastSession()
                ?.takeIf { !it.isOfflineLocal && it.uid == _activeAuthUid.value }
                ?.role
            KaryawanScopeHelper.isEffectiveKaryawanRole(
                syncRole = sync.role,
                syncStatus = sync.status,
                persistedProfileRole = profile.role,
                lastSessionRole = lastRole,
                userEmail = email,
                ownerEmail = sync.ownerEmail,
                kurirList = kurirs
            )
        }
    }.distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), false)

    val activeKaryawan: StateFlow<Kurir?> = combine(
        allKurir,
        _currentUserEmail
    ) { kurirs, email ->
        KaryawanScopeHelper.resolveActiveKaryawan(email, kurirs)
    }.distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), null)

    // --- Shared Navigation ---
    private val _currentScreen = MutableStateFlow(ToyaScreen.DASHBOARD)
    val currentScreen: StateFlow<ToyaScreen> = _currentScreen.asStateFlow()

    private val _previousScreen = MutableStateFlow<ToyaScreen?>(null)

    fun navigateTo(screen: ToyaScreen) {
        if (screen == ToyaScreen.SUPER_ADMIN) {
            val firebaseUser = try {
                Firebase.auth.currentUser
            } catch (_: Exception) {
                null
            }
            if (isOfflineLocalSession.value || !com.example.util.SuperAdminConfig.isSuperAdminUser(firebaseUser)) {
                showSnackbar(appString(R.string.super_admin_access_denied))
                return
            }
        }
        if (screen.ownerOnly && isUserKaryawan()) {
            val msgRes = when (screen) {
                ToyaScreen.PERAWATAN -> R.string.msg_owner_only_perawatan
                ToyaScreen.SETTINGS -> R.string.msg_owner_only_settings
                ToyaScreen.KURIR -> R.string.msg_owner_only_kurir
                ToyaScreen.PRODUK -> R.string.msg_owner_only_produk
                else -> R.string.msg_owner_only_generic
            }
            showSnackbar(appString(msgRes))
            return
        }
        val current = _currentScreen.value
        if (current != screen) {
            _previousScreen.value = when (screen) {
                ToyaScreen.DASHBOARD -> null
                ToyaScreen.PRODUK, ToyaScreen.KURIR, ToyaScreen.PERAWATAN, ToyaScreen.SUPER_ADMIN -> {
                    if (current == ToyaScreen.SETTINGS) ToyaScreen.SETTINGS else null
                }
                ToyaScreen.HELP_CENTER -> current.takeIf { it != ToyaScreen.DASHBOARD && it != ToyaScreen.HELP_CENTER }
                else -> null
            }
            _currentScreen.value = screen
        }
    }

    fun navigateBack() {
        val current = _currentScreen.value
        if (current == ToyaScreen.DASHBOARD) return
        val target = when (current) {
            ToyaScreen.PRODUK, ToyaScreen.KURIR, ToyaScreen.PERAWATAN, ToyaScreen.SUPER_ADMIN -> {
                if (_previousScreen.value == ToyaScreen.SETTINGS) ToyaScreen.SETTINGS else ToyaScreen.DASHBOARD
            }
            ToyaScreen.HELP_CENTER -> {
                _previousScreen.value?.takeIf { it != ToyaScreen.HELP_CENTER } ?: ToyaScreen.DASHBOARD
            }
            else -> ToyaScreen.DASHBOARD
        }
        _previousScreen.value = null
        _currentScreen.value = target
    }

    internal fun resetToDashboard() {
        _previousScreen.value = null
        _currentScreen.value = ToyaScreen.DASHBOARD
    }

    // --- Shared Snackbar & Receipt Dialog Coordination ---
    private val _snackbarEvent = MutableStateFlow<ToyaSnackbarEvent?>(null)
    val snackbarEvent: StateFlow<ToyaSnackbarEvent?> = _snackbarEvent.asStateFlow()

    val snackbarMessage: StateFlow<String?> = _snackbarEvent
        .map { it?.message }
        .stateIn(sharedScope, SharingStarted.WhileSubscribed(5000), null)

    private val _receiptDialog = MutableStateFlow<ActiveReceiptDialog?>(null)
    val receiptDialog: StateFlow<ActiveReceiptDialog?> = _receiptDialog.asStateFlow()

    fun showReceiptDialog(dialog: ActiveReceiptDialog) {
        _receiptDialog.value = dialog
    }

    fun dismissReceiptDialog() {
        _receiptDialog.value = null
    }

    internal fun refreshReceiptDialogForProfile(updated: DepotProfile) {
        _receiptDialog.value?.let { activeDialog ->
            activeDialog.receiptBuilder?.let { builder ->
                _receiptDialog.value = activeDialog.copy(receiptText = builder(updated))
            }
        }
    }

    fun showSnackbar(
        message: String,
        actionLabel: String? = null,
        isLongDuration: Boolean = false,
        onAction: (() -> Unit)? = null
    ) {
        _snackbarEvent.value = ToyaSnackbarEvent(
            message = message,
            actionLabel = actionLabel,
            isLongDuration = isLongDuration,
            onAction = onAction
        )
    }

    fun clearSnackbar() {
        _snackbarEvent.value = null
    }

    // --- Shared Date Tick & Cross-Domain Events ---
    private val _perawatanDateTick = MutableStateFlow(LocalDate.now().toEpochDay())
    val perawatanDateTick: StateFlow<Long> = _perawatanDateTick.asStateFlow()

    fun refreshPerawatanDateIfNeeded() {
        val todayEpochDay = LocalDate.now().toEpochDay()
        if (_perawatanDateTick.value != todayEpochDay) {
            _perawatanDateTick.value = todayEpochDay
        }
    }

    private val _deletedProdukIds = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    val deletedProdukIds: SharedFlow<Int> = _deletedProdukIds.asSharedFlow()

    internal fun notifyProdukDeleted(produkId: Int) {
        _deletedProdukIds.tryEmit(produkId)
    }

    // --- Role & Security Helpers ---
    fun appString(resId: Int, vararg formatArgs: Any): String =
        application.getString(resId, *formatArgs)

    fun isUserKaryawan(): Boolean {
        if (_activeAuthUid.value == OfflineSessionManager.OFFLINE_LOCAL_UID) {
            return false
        }
        val email = _currentUserEmail.value ?: try {
            Firebase.auth.currentUser?.email
        } catch (_: Exception) {
            null
        }
        val lastRole = syncEngine.offlineSessionManager.getLastSession()
            ?.takeIf { !it.isOfflineLocal && it.uid == _activeAuthUid.value }
            ?.role
        return KaryawanScopeHelper.isEffectiveKaryawanRole(
            syncRole = realtimeSyncState.value.role,
            syncStatus = realtimeSyncState.value.status,
            persistedProfileRole = depotProfile.value.role,
            lastSessionRole = lastRole,
            userEmail = email,
            ownerEmail = realtimeSyncState.value.ownerEmail,
            kurirList = allKurir.value
        )
    }

    internal fun resolveActiveKaryawanImmediate(): Kurir? {
        val email = _currentUserEmail.value ?: try {
            Firebase.auth.currentUser?.email
        } catch (_: Exception) {
            null
        }
        return KaryawanScopeHelper.resolveActiveKaryawan(email, allKurir.value)
    }

    internal fun isOwnerEmail(email: String): Boolean {
        val normalized = KaryawanScopeHelper.normalizeEmail(email)
        if (normalized.isBlank()) return false
        val ownerEmail = realtimeSyncState.value.ownerEmail.ifBlank {
            _currentUserEmail.value ?: try {
                Firebase.auth.currentUser?.email.orEmpty()
            } catch (_: Exception) {
                ""
            }
        }
        return KaryawanScopeHelper.normalizeEmail(ownerEmail) == normalized
    }

    internal fun setBusyOverlay(isBusy: Boolean, message: String? = null) {
        _isBusyAction.value = isBusy
        _busyActionMessage.value = message
    }

    internal fun launchGuardedAction(
        scope: CoroutineScope,
        message: String,
        block: suspend () -> Unit
    ) {
        val activeStaffEmail = _currentUserEmail.value ?: try {
            Firebase.auth.currentUser?.email
        } catch (_: Exception) {
            null
        }
        if (!isOfflineLocalSession.value &&
            KaryawanScopeHelper.isStaffAccessBlocked(
                syncStatus = realtimeSyncState.value.status,
                userEmail = activeStaffEmail,
                ownerEmail = realtimeSyncState.value.ownerEmail,
                allKurirIncludingDeleted = allKurirIncludingDeleted.value
            )
        ) {
            showSnackbar(appString(R.string.msg_account_disabled_no_tx))
            return
        }
        if (realtimeSyncState.value.status == SyncConnectionStatus.AWAITING_ROLE_CONFIRMATION) {
            showSnackbar(appString(R.string.msg_confirm_role_first))
            return
        }
        if (!busyActionGuard.compareAndSet(false, true)) return
        _isBusyAction.value = true
        _busyActionMessage.value = message
        scope.launch {
            try {
                block()
            } finally {
                _busyActionMessage.value = null
                _isBusyAction.value = false
                busyActionGuard.set(false)
            }
        }
    }

    init {
        repository.isOwnerRoleProvider = {
            !isUserKaryawan() && realtimeSyncState.value.status != SyncConnectionStatus.REVOKED
        }
        repository.onLocalMutation = {
            syncEngine.requestDebouncedPush()
        }
        sharedScope.launch {
            appPreferencesRepository.preferencesFlow.first()
            _isAppPreferencesLoaded.value = true
        }
        sharedScope.launch(Dispatchers.Default) {
            combine(
                db.pelangganDao().observeActiveCount(),
                db.produkDao().observeCount(),
                db.transaksiDao().observeActiveCount()
            ) { _, _, _ -> true }.first()
            _isInitialDataLoaded.value = true
        }
        sharedScope.launch {
            syncEngine.offlineMergeMessage.collect { message ->
                showSnackbar(message)
            }
        }
    }

    private val activeViewModelRefs = AtomicInteger(0)

    internal fun retain() {
        activeViewModelRefs.incrementAndGet()
    }

    internal fun release() {
        if (activeViewModelRefs.decrementAndGet() <= 0) {
            dispose()
        }
    }

    internal fun dispose() {
        syncEngine.stop()
        sharedScope.cancel()
    }
}

/**
 * Factory tunggal untuk seluruh ViewModel domain TOYA agar semua ViewModel berbagi
 * satu instance [ToyaSharedDependencies] (Repository, Preferences, RealtimeSyncEngine, dan Room base flows).
 */
class ToyaDomainViewModelFactory(
    private val application: Application,
    private val sharedDeps: ToyaSharedDependencies
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(ToyaViewModel::class.java) ->
                ToyaViewModel(application, sharedDeps) as T
            modelClass.isAssignableFrom(TransaksiViewModel::class.java) ->
                TransaksiViewModel(application, sharedDeps) as T
            modelClass.isAssignableFrom(PelangganViewModel::class.java) ->
                PelangganViewModel(application, sharedDeps) as T
            modelClass.isAssignableFrom(LaporanViewModel::class.java) ->
                LaporanViewModel(application, sharedDeps) as T
            modelClass.isAssignableFrom(PerawatanViewModel::class.java) ->
                PerawatanViewModel(application, sharedDeps) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
