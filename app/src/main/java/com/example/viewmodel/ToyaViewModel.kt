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
import com.example.util.ExportHelper
import com.example.util.FormatUtils
import com.example.util.ImportResult
import com.example.util.KaryawanScopeHelper
import com.example.util.LaporanFinanceCalculator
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
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

/**
 * Koordinator Inti & Dashboard ViewModel TOYA:
 * Khusus mengelola state global aplikasi: autentikasi & hak akses karyawan,
 * status sinkronisasi cloud pada [com.example.util.RealtimeSyncEngine], profil depot,
 * master data produk & kurir, navigasi & umpan balik global, serta ringkasan KPI [DashboardSummaryUiState].
 *
 * Seluruh domain Transaksi, Pelanggan, Laporan/Pengeluaran, dan Perawatan RO/CIP
 * dipisahkan ke ViewModel domain masing-masing dengan berbagi satu [ToyaSharedDependencies].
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

    // --- Preferensi & Status Kesiapan Global ---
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

    // --- Navigasi & Umpan Balik Global ---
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

    // --- Master Data (Produk & Kurir) ---
    val allProduk: StateFlow<List<Produk>> = sharedDeps.allProduk
    val allKurir: StateFlow<List<Kurir>> = sharedDeps.allKurir
    val kurirByIdMap: StateFlow<Map<Int, String>> = sharedDeps.kurirByIdMap

    // --- Cloud Firestore Real-Time Sync State & Depot Profile ---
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

    // --- Autentikasi, Sesi Offline, & Hak Akses Peran ---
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

    // --- Ringkasan KPI Dashboard (SQLite Aggregate + Bounded Room Window) ---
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
        DashboardWindowKey(
            dateTick = dateTick,
            isKaryawan = karyawan,
            activeKaryawan = kurir
        )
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
                val roleScopedTx = KaryawanScopeHelper.filterTransaksiForRole(
                    fin.transaksiList,
                    key.isKaryawan,
                    key.activeKaryawan
                )
                val activeTx = roleScopedTx.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }

                val evalNow = System.currentTimeMillis()
                val evalTodayStart = FormatUtils.getStartOfDay(evalNow)
                val evalTodayEnd = FormatUtils.getEndOfDay(evalNow)
                val todayTransactions = activeTx.filter { it.transaksi.tanggal in evalTodayStart..evalTodayEnd }
                val todayGallons = todayTransactions.sumOf { it.transaksi.jumlah }

                val todaySummary = LaporanFinanceCalculator.summarizePeriod(
                    allTransaksi = roleScopedTx,
                    allPengeluaran = fin.pengeluaranList,
                    allKasbonLogs = fin.kasbonLogs,
                    allPelanggan = emptyList(),
                    startTime = evalTodayStart,
                    endTime = evalTodayEnd
                )

                val karyawanMetrics = KaryawanScopeHelper.summarizeKaryawanDashboardMetrics(
                    transaksiList = fin.transaksiList,
                    activeKurir = key.activeKaryawan,
                    nowMillis = evalNow,
                    kasbonLogs = fin.kasbonLogs,
                    ownedPelangganIds = fin.ownedPelangganIds,
                    isKaryawan = key.isKaryawan
                )

                val ownerMarginInt = if (todaySummary.totalKasMasuk > 0.0) {
                    todaySummary.marginLabaPersen.roundToInt().coerceIn(0, 100)
                } else {
                    0
                }
                val marginPercentText = LaporanFinanceCalculator.formatDashboardMarginPercent(
                    totalKasMasuk = todaySummary.totalKasMasuk,
                    marginLabaPersen = todaySummary.marginLabaPersen
                )

                val (monthGallons, projectedMonthGallons) = LaporanFinanceCalculator.calculateMonthlyGallonProjection(
                    allTransaksi = activeTx,
                    nowMillis = evalNow
                )

                val sevenDayTrend = LaporanFinanceCalculator.buildSevenDayDashboardTrend(
                    allTransaksi = roleScopedTx,
                    allKasbonLogs = if (key.isKaryawan) emptyList() else fin.kasbonLogs,
                    nowMillis = evalNow
                )

                DashboardSummaryUiState(
                    todayKasMasuk = todaySummary.totalKasMasuk,
                    todayLabaBersih = todaySummary.labaBersih,
                    todayPengeluaran = todaySummary.totalPengeluaran,
                    ownerMarginPercent = ownerMarginInt,
                    marginPercentText = marginPercentText,
                    todayGallons = todayGallons,
                    todayOrderCount = todayTransactions.size,
                    monthGallons = monthGallons,
                    projectedMonthGallons = projectedMonthGallons,
                    totalPiutangAktif = counts.pelangganStats.totalPiutang,
                    customerCountText = FormatUtils.formatNumber(counts.pelangganStats.activeCount),
                    activeKurirCount = counts.activeKurirCount,
                    produkCount = counts.produkCount,
                    activeTransaksiCount = counts.activeTransaksiCount,
                    activePelangganCount = counts.pelangganStats.activeCount,
                    karyawanMetrics = karyawanMetrics,
                    sevenDayTrend = sevenDayTrend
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
            com.example.util.AppLogger.w("ToyaViewModel", "Failed to clear local data on logout", e)
            showSnackbar(sharedDeps.appString(R.string.error_delete_local))
        }
    }

    fun deleteAccountAndData(
        onComplete: (Boolean) -> Unit = {},
        onReauthRequired: (() -> Unit)? = null
    ) {
        val currentUser = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        }
        val uid = currentUser?.uid ?: sharedDeps._activeAuthUid.value.orEmpty()
        sharedDeps.launchGuardedAction(
            viewModelScope,
            sharedDeps.appString(R.string.delete_account_progress_msg)
        ) {
            val res = syncEngine.deleteCloudAccountAndLocalData(uid)
            if (res.isFailure) {
                showSnackbar(sharedDeps.appString(R.string.delete_account_error_msg))
                onComplete(false)
                return@launchGuardedAction
            }
            sharedDeps._activeAuthUid.value = null
            sharedDeps._currentUserEmail.value = null
            sharedDeps.resetToDashboard()
            var authDeleted = true
            try {
                currentUser?.delete()?.await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                authDeleted = false
                AppLogger.w("ToyaViewModel", "FirebaseAuth user.delete membutuhkan re-auth: ${e.message}")
            }
            try {
                Firebase.auth.signOut()
            } catch (_: Exception) {
            }
            if (authDeleted) {
                showSnackbar(sharedDeps.appString(R.string.delete_account_success_msg))
                onComplete(true)
            } else {
                showSnackbar(sharedDeps.appString(R.string.delete_account_reauth_required_msg))
                if (onReauthRequired != null) {
                    onReauthRequired.invoke()
                } else {
                    onComplete(true)
                }
            }
        }
    }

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
    ) {
        if (isUserKaryawan()) {
            showSnackbar(sharedDeps.appString(R.string.depot_profile_owner_only_error))
            onComplete?.invoke(false)
            return
        }
        val cleanOwner = ownerName.trim()
        if (cleanOwner.isEmpty()) {
            showSnackbar(sharedDeps.appString(R.string.depot_profile_owner_required))
            onComplete?.invoke(false)
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, sharedDeps.appString(R.string.depot_profile_saving)) {
            val res = syncEngine.saveDepotProfile(
                ownerName = cleanOwner,
                depotName = depotName.trim(),
                phoneNumber = phoneNumber.trim(),
                address = address.trim(),
                receiptFooter = receiptFooter.trim()
            )
            res.onSuccess { updated ->
                sharedDeps.refreshReceiptDialogForProfile(updated)
                showSnackbar(sharedDeps.appString(R.string.depot_profile_save_success))
                onComplete?.invoke(true)
            }.onFailure {
                showSnackbar(sharedDeps.appString(R.string.depot_profile_save_error))
                onComplete?.invoke(false)
            }
        }
    }

    fun quickSaveDepotProfile(
        depotName: String,
        address: String,
        phoneNumber: String = depotProfile.value.phoneNumber,
        onComplete: (DepotProfile) -> Unit
    ) {
        val current = depotProfile.value
        val cleanDepotName = depotName.trim()
        val cleanAddress = address.trim()
        val cleanPhone = DepotProfile.normalizePhoneInput(phoneNumber).ifBlank { current.phoneNumber }
        if (isUserKaryawan()) {
            onComplete(current)
            return
        }
        val uid = try {
            Firebase.auth.currentUser?.uid
        } catch (_: Exception) {
            null
        } ?: current.uid

        val immediateUpdated = syncEngine.profileStore.saveOwnerEdit(
            uid = uid,
            ownerName = current.effectiveOwnerName(),
            depotName = cleanDepotName,
            phoneNumber = cleanPhone,
            address = cleanAddress,
            receiptFooter = current.receiptFooter
        )
        sharedDeps.refreshReceiptDialogForProfile(immediateUpdated)
        onComplete(immediateUpdated)

        viewModelScope.launch {
            syncEngine.saveDepotProfile(
                ownerName = immediateUpdated.effectiveOwnerName(),
                depotName = cleanDepotName,
                phoneNumber = cleanPhone,
                address = cleanAddress,
                receiptFooter = immediateUpdated.receiptFooter
            )
        }
        showSnackbar(sharedDeps.appString(R.string.depot_profile_save_success))
    }

    // --- Master Data CRUD: Produk & Kurir ---

    fun addProduk(nama: String, harga: Double) {
        if (isUserKaryawan()) {
            showSnackbar(sharedDeps.appString(R.string.msg_owner_only_produk))
            return
        }
        if (nama.isBlank() || harga <= 0) return
        sharedDeps.launchGuardedAction(viewModelScope, sharedDeps.appString(R.string.msg_adding_produk)) {
            repository.insertProduk(
                Produk(
                    nama_produk = nama.trim().take(120),
                    harga = harga
                )
            )
            showSnackbar(sharedDeps.appString(R.string.msg_produk_added, nama.trim()))
        }
    }

    fun updateProduk(produk: Produk) {
        if (isUserKaryawan()) {
            showSnackbar(sharedDeps.appString(R.string.msg_owner_only_produk))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, sharedDeps.appString(R.string.msg_updating_produk)) {
            repository.updateProduk(produk.copy(nama_produk = produk.nama_produk.trim().take(120)))
            showSnackbar(sharedDeps.appString(R.string.msg_produk_updated, produk.nama_produk))
        }
    }

    fun deleteProduk(produk: Produk) {
        if (isUserKaryawan()) {
            showSnackbar(sharedDeps.appString(R.string.msg_owner_only_produk))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, sharedDeps.appString(R.string.msg_deleting_produk)) {
            try {
                sharedDeps.notifyProdukDeleted(produk.id)
                repository.deleteProduk(produk)
                showSnackbar(sharedDeps.appString(R.string.msg_produk_deleted, produk.nama_produk))
            } catch (e: Exception) {
                com.example.util.AppLogger.w("ToyaViewModel", "Failed to delete produk", e)
                showSnackbar(sharedDeps.appString(R.string.error_delete_local))
            }
        }
    }

    fun addKurir(
        nama: String,
        komisi: Double,
        email: String = "",
        aksesAktif: Boolean = true
    ) {
        if (isUserKaryawan()) {
            showSnackbar(sharedDeps.appString(R.string.msg_owner_only_kurir))
            return
        }
        val trimmedNama = nama.trim().take(120)
        if (trimmedNama.isBlank()) return
        if (sharedDeps.isOwnerEmail(email)) {
            showSnackbar(sharedDeps.appString(R.string.msg_owner_email_cannot_be_staff))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, sharedDeps.appString(R.string.msg_adding_kurir)) {
            repository.insertKurir(
                Kurir(
                    nama = trimmedNama,
                    komisi_per_galon = komisi,
                    email = email.trim().lowercase(),
                    akses_aktif = aksesAktif,
                    skema_komisi = "TETAP",
                    aturan_komisi = ""
                )
            )
            syncEngine.syncStaffLinksNow()
            showSnackbar(sharedDeps.appString(R.string.msg_kurir_added, trimmedNama))
        }
    }

    fun updateKurir(kurir: Kurir) {
        if (isUserKaryawan()) {
            showSnackbar(sharedDeps.appString(R.string.msg_owner_only_kurir))
            return
        }
        if (sharedDeps.isOwnerEmail(kurir.email)) {
            showSnackbar(sharedDeps.appString(R.string.msg_owner_email_cannot_be_staff))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, sharedDeps.appString(R.string.msg_updating_kurir)) {
            repository.updateKurir(
                kurir.copy(
                    nama = kurir.nama.trim().take(120),
                    email = kurir.email.trim().lowercase()
                )
            )
            syncEngine.syncStaffLinksNow()
            showSnackbar(sharedDeps.appString(R.string.msg_customer_updated, kurir.nama))
        }
    }

    fun deleteKurir(kurir: Kurir) {
        if (isUserKaryawan()) {
            showSnackbar(sharedDeps.appString(R.string.msg_owner_only_kurir))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, sharedDeps.appString(R.string.msg_deleting_kurir)) {
            repository.deleteKurir(kurir)
            syncEngine.syncStaffLinksNow()
            showSnackbar(sharedDeps.appString(R.string.msg_kurir_deleted, kurir.nama))
        }
    }

    // --- Cadangan Darurat, Ekspor/Impor JSON, & Sinkronisasi Cloud Manual ---

    fun exportEmergencyBackupJson(context: Context) {
        val pelangganList = sharedDeps.allPelanggan.value
        val transaksiList = sharedDeps.allTransaksi.value
        val produkList = sharedDeps.allProduk.value
        val kurirList = sharedDeps.allKurir.value
        val pengeluaranList = sharedDeps.allPengeluaran.value
        val kasbonLogList = sharedDeps.allKasbonLogs.value
        val perawatanList = sharedDeps.allPerawatanRaw.value
        val perawatanLogList = sharedDeps.allPerawatanLogsRaw.value
        val currentProfile = depotProfile.value

        ExportHelper.createAutoBackupBeforeImport(
            context = context,
            pelangganList = pelangganList,
            transaksiList = transaksiList,
            produkList = produkList,
            kurirList = kurirList,
            pengeluaranList = pengeluaranList,
            kasbonLogList = kasbonLogList,
            perawatanList = perawatanList,
            perawatanLogList = perawatanLogList,
            depotProfile = currentProfile
        )
        val json = ExportHelper.generateNestedJson(
            pelangganList = pelangganList,
            transaksiList = transaksiList,
            produkList = produkList,
            kurirList = kurirList,
            pengeluaranList = pengeluaranList,
            kasbonLogList = kasbonLogList,
            perawatanList = perawatanList,
            perawatanLogList = perawatanLogList,
            depotProfile = currentProfile
        )
        ExportHelper.shareExportFile(
            context = context,
            filename = "toya_backup_darurat_${System.currentTimeMillis()}.json",
            content = json,
            mimeType = "application/json"
        )
        showSnackbar(context.getString(R.string.sign_out_auto_backup_saved_snackbar))
    }

    fun exportFullBackupJson(
        context: Context,
        pelangganOverride: List<Pelanggan>? = null,
        transaksiOverride: List<TransaksiDetail>? = null,
        produkOverride: List<Produk>? = null,
        kurirOverride: List<Kurir>? = null
    ) {
        val json = ExportHelper.generateNestedJson(
            pelangganList = pelangganOverride ?: sharedDeps.allPelanggan.value,
            transaksiList = transaksiOverride ?: sharedDeps.allTransaksi.value,
            produkList = produkOverride ?: sharedDeps.allProduk.value,
            kurirList = kurirOverride ?: sharedDeps.allKurir.value,
            pengeluaranList = sharedDeps.allPengeluaran.value,
            kasbonLogList = sharedDeps.allKasbonLogs.value,
            perawatanList = sharedDeps.allPerawatanRaw.value,
            perawatanLogList = sharedDeps.allPerawatanLogsRaw.value,
            depotProfile = depotProfile.value
        )
        ExportHelper.shareExportFile(
            context = context,
            filename = "toya_backup_nested_${System.currentTimeMillis()}.json",
            content = json,
            mimeType = "application/json"
        )
        showSnackbar(context.getString(R.string.settings_export_json_success))
    }

    fun exportAllDataCsv(
        context: Context,
        transaksiOverride: List<TransaksiDetail>? = null,
        pelangganOverride: List<Pelanggan>? = null
    ) {
        val csv = ExportHelper.generateCsv(
            transaksiList = transaksiOverride ?: sharedDeps.allTransaksi.value,
            pengeluaranList = sharedDeps.allPengeluaran.value,
            kasbonLogList = sharedDeps.allKasbonLogs.value,
            pelangganList = pelangganOverride ?: sharedDeps.allPelanggan.value
        )
        ExportHelper.shareExportFile(
            context = context,
            filename = "toya_laporan_${System.currentTimeMillis()}.csv",
            content = csv,
            mimeType = "text/csv"
        )
        showSnackbar(context.getString(R.string.settings_export_csv_success))
    }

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
            val activeOwnerEmail = realtimeSyncState.value.ownerEmail.ifBlank { sharedDeps._currentUserEmail.value }
            val result = ExportHelper.importJsonData(
                context = getApplication(),
                db = db,
                jsonString = jsonString,
                ownerEmail = activeOwnerEmail
            )
            if (result.success) {
                result.importedDepotProfile?.let { importedProf ->
                    val currentUid = depotProfile.value.uid
                    val merged = syncEngine.profileStore.mergeFromBackupJson(
                        uid = currentUid,
                        ownerName = importedProf.ownerName,
                        depotName = importedProf.depotName,
                        phoneNumber = importedProf.phoneNumber,
                        address = importedProf.address,
                        receiptFooter = importedProf.receiptFooter
                    )
                    if (merged.hasConfiguredDepotName()) {
                        syncEngine.saveDepotProfile(
                            ownerName = merged.effectiveOwnerName(),
                            depotName = merged.depotName,
                            phoneNumber = merged.phoneNumber,
                            address = merged.address,
                            receiptFooter = merged.receiptFooter
                        )
                    }
                }
                repository.reconcileKasbonDiscrepancies()
                repository.enqueueAllLocalDataForSync()
            }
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

    private fun mapOnlineError(throwable: Throwable?): String {
        val raw = throwable?.message.orEmpty()
        val app = getApplication<Application>()
        return when {
            raw.contains("PERMISSION_DENIED", ignoreCase = true) ||
                raw.contains("ditolak", ignoreCase = true) ->
                app.getString(R.string.error_permission_denied)
            raw.contains("UNAVAILABLE", ignoreCase = true) ||
                raw.contains("timed out", ignoreCase = true) ||
                raw.contains("network", ignoreCase = true) ||
                raw.contains("koneksi", ignoreCase = true) ||
                raw.contains("terputus", ignoreCase = true) ->
                app.getString(R.string.error_network_disconnected)
            else -> app.getString(R.string.error_online_sync)
        }
    }

    private fun runCloudSync(
        context: Context,
        pushLocalFirst: Boolean,
        forceReenqueueAll: Boolean = false
    ) {
        if (_isSyncingCloud.value) return
        _isSyncingCloud.value = true
        _activeSyncPushMode.value = pushLocalFirst
        _cloudSyncError.value = null
        sharedDeps.setBusyOverlay(
            isBusy = true,
            message = when {
                forceReenqueueAll -> context.getString(R.string.sync_force_push_progress)
                pushLocalFirst -> context.getString(R.string.sync_push_progress)
                else -> context.getString(R.string.sync_pull_progress)
            }
        )
        viewModelScope.launch {
            try {
                val res = syncEngine.forceSyncNow(
                    pushLocalFirst = pushLocalFirst,
                    forceReenqueueAll = forceReenqueueAll
                )
                res.onSuccess { summary ->
                    _lastSyncSummary.value = summary
                    _cloudSyncError.value = null
                    val message = when {
                        forceReenqueueAll -> context.getString(
                            R.string.sync_force_push_success_snackbar,
                            summary.pelangganCount,
                            summary.transaksiCount
                        )
                        pushLocalFirst -> context.getString(
                            R.string.sync_push_success_snackbar,
                            summary.pelangganCount,
                            summary.transaksiCount
                        )
                        else -> context.getString(
                            R.string.sync_pull_success_snackbar,
                            summary.pelangganCount,
                            summary.transaksiCount
                        )
                    }
                    showSnackbar(message)
                }.onFailure { err ->
                    val errText = mapOnlineError(err)
                    _cloudSyncError.value = errText
                    showSnackbar(errText)
                }
            } catch (e: Exception) {
                com.example.util.AppLogger.w("ToyaViewModel", "Manual cloud sync failed", e)
                val errText = mapOnlineError(e)
                _cloudSyncError.value = errText
                showSnackbar(errText)
            } finally {
                sharedDeps.setBusyOverlay(false, null)
                _activeSyncPushMode.value = null
                _isSyncingCloud.value = false
            }
        }
    }

    fun deleteAllData() {
        if (isUserKaryawan()) {
            showSnackbar(sharedDeps.appString(R.string.msg_owner_only_wipe_all))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, sharedDeps.appString(R.string.msg_wiping_local)) {
            try {
                repository.deleteAllLocalData()
                showSnackbar(sharedDeps.appString(R.string.msg_all_local_wiped))
            } catch (e: Exception) {
                com.example.util.AppLogger.w("ToyaViewModel", "Failed to delete all local data", e)
                showSnackbar(sharedDeps.appString(R.string.error_delete_local))
            }
        }
    }
}
