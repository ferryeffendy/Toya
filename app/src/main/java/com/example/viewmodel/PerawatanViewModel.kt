package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.Pengeluaran
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.data.entity.TangkiRefill
import com.example.data.entity.Transaksi
import com.example.util.CipCleaningMode
import com.example.util.CipDosageCalculator
import com.example.util.CipDosageResult
import com.example.util.CipEvaluationOutcome
import com.example.util.CipHousingSize
import com.example.util.CipRecommendationPlan
import com.example.util.CipValidationError
import com.example.util.ComponentCostShare
import com.example.util.DepotHealthLevel
import com.example.util.DepotHealthSummary
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.LegacyStorageMigrator
import com.example.util.MonthlyCostPoint
import com.example.util.PerawatanAnalyticsEngine
import com.example.util.PerawatanComponentMetrics
import com.example.util.PerawatanEvaluation
import com.example.util.PerawatanScheduleStats
import com.example.util.PerawatanScheduler
import com.example.util.RoMembraneApplicationType
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneCatalogData
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneEvaluationOutcome
import com.example.util.RoMembraneInternetSpec
import com.example.util.RoMembranePreset
import com.example.util.RoMembraneResult
import com.example.util.RoMembraneSpecLookupService
import com.example.util.RoValidationFieldError
import com.example.util.SyncCollections
import com.example.util.TdsTrendDirection
import com.example.util.TdsTrendPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * State terpusat dan terkomputasi di latar belakang untuk seluruh Menu Perawatan (khusus Pemilik Depot).
 */
@Immutable
data class PerawatanOverviewUiState(
    val depotType: String = DepotProfile.TYPE_RO,
    val supportsRo: Boolean = true,
    val supportsMineral: Boolean = false,
    val evaluations: List<PerawatanEvaluation> = emptyList(),
    val scheduleStats: PerawatanScheduleStats = PerawatanScheduleStats(0, 0, 0, 0, 0, 0, 1f),
    val missingTemplateCount: Int = 0,
    val componentMetricsMap: Map<String, PerawatanComponentMetrics> = emptyMap(),
    val healthSummary: DepotHealthSummary = DepotHealthSummary(
        score = 100,
        level = DepotHealthLevel.PRIMA,
        scheduleScore = 100,
        tdsScore = null,
        torenScore = null,
        latestTdsPoint = null,
        isTorenLowStock = false,
        currentTankStockLiters = 0.0,
        supportsRo = true,
        supportsMineral = false,
        overdueCount = 0,
        dueActionCount = 0,
        safeCount = 0,
        totalCount = 0
    ),
    val tdsTrendPoints: List<TdsTrendPoint> = emptyList(),
    val tdsTrendDirection: TdsTrendDirection = TdsTrendDirection.BELUM_CUKUP_DATA,
    val monthlyCostPoints: List<MonthlyCostPoint> = emptyList(),
    val componentCostBreakdown: List<ComponentCostShare> = emptyList(),
    val availableLogComponents: List<String> = emptyList(),
    val latestMembraneCheckLog: PerawatanLog? = null,
    val linkedCekTdsSchedule: PerawatanItem? = null,
    val linkedMembranSchedule: PerawatanItem? = null,
    val linkedCuciTangkiSchedule: PerawatanItem? = null,
    val pendingSyncCount: Int = 0,
    val soldMineralGallons: Int = 0
)

/**
 * State tampilan untuk tab Kalkulator Kesehatan Membran RO (khusus pemilik depot).
 */
@Immutable
data class RoMembraneUiState(
    val tdsBakuInput: String = "",
    val tdsJadiInput: String = "",
    val selectedCategory: RoMembraneCategory = RoMembraneCategory.SIZE_4040,
    val parallelCount: Int = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
    val selectedPresetId: String? = "4040_ulp",
    val brandQuery: String = "Vontron",
    val typeQuery: String = "ULP21-4040",
    val activeSpec: RoMembraneInternetSpec? = RoMembraneSpecLookupService.BUILT_IN_SPECS.firstOrNull(),
    val cachedSpecs: List<RoMembraneInternetSpec> = emptyList(),
    val isLookingUpSpec: Boolean = false,
    val specLookupError: String? = null,
    val gpdPerUnitInput: String = "2600",
    val actualFlowLpmInput: String = "",
    val operatingPsiInput: String = "",
    val feedTempCelsiusInput: String = "",
    val tdsBakuError: RoValidationFieldError? = null,
    val tdsJadiError: RoValidationFieldError? = null,
    val gpdError: RoValidationFieldError? = null,
    val flowAktualError: RoValidationFieldError? = null,
    val operatingPsiError: RoValidationFieldError? = null,
    val feedTempError: RoValidationFieldError? = null,
    val result: RoMembraneResult? = null,
    val isSavedToHistory: Boolean = false,
    val compareSpecIds: List<String> = emptyList()
) {
    val isGpdOverriddenFromSpec: Boolean
        get() {
            val spec = activeSpec ?: return false
            val parsed = RoMembraneCalculator.parseDecimalInput(
                gpdPerUnitInput,
                allowThousandsDot = true
            )?.toInt()
            return parsed != null && parsed != spec.gpdPerUnit
        }
}

/**
 * State tampilan untuk sub-tab Kalkulator Takaran Pencucian Membran RO (CIP).
 */
@Immutable
data class CipCalculatorUiState(
    val selectedMode: CipCleaningMode = CipCleaningMode.CITRIC_ACID,
    val selectedHousing: CipHousingSize = CipHousingSize.HOUSING_4040,
    val tubeCount: Int = CipDosageCalculator.MIN_TUBE_COUNT,
    val waterVolumeInput: String = "18",
    val isCustomWaterVolume: Boolean = false,
    val concentrationInput: String = "2,0",
    val biayaInput: String = "",
    val extraNoteInput: String = "",
    val volumeError: CipValidationError? = null,
    val concentrationError: CipValidationError? = null,
    val result: CipDosageResult? = null,
    val isSavedToHistory: Boolean = false,
    val recommendedFromDiagnosis: CipCleaningMode? = null,
    val activeMembraneBrandModel: String = "Vontron ULP21-4040",
    val activeMembraneSafePhRange: String = "pH 2,0 – 12,0",
    val activeMembraneMaxTempCelsius: Int = 45,
    val activeMembraneMaxDeltaPsi: Int = 15,
    val activeMembraneApplicationType: RoMembraneApplicationType? = RoMembraneApplicationType.ULTRA_LOW_PRESSURE,
    val activeMembraneFeedSpacerMil: Int? = 28,
    val cipRecommendationPlan: CipRecommendationPlan? = null
)

/**
 * ViewModel domain Perawatan Mesin RO, Kalkulator CIP, Diagnosa Membran RO, & Stok Air Toren:
 * Mengisolasi seluruh state kalkulator dan perawatan sehingga perubahan input RO/CIP
 * tidak memicu rekomposisi pada layar Dashboard maupun Laporan.
 */
class PerawatanViewModel(
    application: Application,
    internal val sharedDeps: ToyaSharedDependencies = ToyaSharedDependencies(application)
) : AndroidViewModel(application) {

    private val db get() = sharedDeps.db
    private val repository get() = sharedDeps.repository
    private val syncEngine get() = sharedDeps.syncEngine

    val allTangkiRefill: StateFlow<List<TangkiRefill>> = sharedDeps.allTangkiRefill
    val depotProfile: StateFlow<DepotProfile> = sharedDeps.depotProfile

    fun refreshPerawatanDateIfNeeded() = sharedDeps.refreshPerawatanDateIfNeeded()

    val allPerawatanEvaluations: StateFlow<List<PerawatanEvaluation>> = combine(
        sharedDeps.allPerawatanRaw,
        sharedDeps.isKaryawan,
        sharedDeps.perawatanDateTick
    ) { items, karyawan, _ ->
        if (karyawan) emptyList() else PerawatanScheduler.evaluateAndSort(items)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val perawatanReminders: StateFlow<List<PerawatanEvaluation>> = combine(
        allPerawatanEvaluations,
        sharedDeps.isKaryawan
    ) { evaluations, karyawan ->
        if (karyawan) emptyList() else PerawatanScheduler.filterDashboardReminders(evaluations)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPerawatanLogs: StateFlow<List<PerawatanLog>> = combine(
        sharedDeps.allPerawatanLogsRaw,
        sharedDeps.isKaryawan
    ) { logs, karyawan ->
        if (karyawan) emptyList() else logs
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingPerawatanSyncCount: StateFlow<Int> = sharedDeps.allPendingSyncItems
        .map { items ->
            items.count {
                it.collectionName == SyncCollections.PERAWATAN_JADWAL ||
                    it.collectionName == SyncCollections.PERAWATAN_LOG
            }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val soldMineralGallonsTotal: StateFlow<Int> = sharedDeps.allTransaksi
        .map { list ->
            list.asSequence()
                .map { it.transaksi }
                .filter {
                    !KaryawanScopeHelper.isDeletedTransaksi(it) &&
                        it.waterType.equals(Transaksi.WATER_TYPE_MINERAL, ignoreCase = true)
                }
                .sumOf { it.jumlah.coerceAtLeast(0) }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val perawatanOverviewState: StateFlow<PerawatanOverviewUiState> = combine(
        sharedDeps.depotProfile,
        allPerawatanEvaluations,
        allPerawatanLogs,
        pendingPerawatanSyncCount,
        soldMineralGallonsTotal
    ) { profile, evaluations, logs, pendingCount, soldMineralGallons ->
        val rawItems = evaluations.map { it.item }
        val stats = PerawatanScheduler.summarizeScheduleStats(evaluations)
        val missingCount = PerawatanScheduler.findMissingDefaultTemplates(rawItems, profile.depotType).size
        val metricsMap = PerawatanScheduler.buildComponentMetricsMap(logs)
        val tdsPoints = PerawatanAnalyticsEngine.buildTdsTrend(logs)
        val tdsDirection = PerawatanAnalyticsEngine.evaluateTdsTrendDirection(tdsPoints)
        val monthlyCosts = PerawatanAnalyticsEngine.buildMonthlyCostTrend(logs)
        val componentBreakdown = PerawatanAnalyticsEngine.buildComponentCostBreakdown(logs)
        val availableComponents = PerawatanAnalyticsEngine.extractAvailableComponents(logs)
        val latestMembraneLog = logs.firstOrNull {
            it.namaPerawatan.contains("membran", ignoreCase = true) &&
                !it.namaPerawatan.contains("cip", ignoreCase = true)
        }
        val healthSummary = PerawatanAnalyticsEngine.computeDepotHealthSummary(
            depotProfile = profile,
            stats = stats,
            latestTdsPoint = tdsPoints.lastOrNull()
        )
        PerawatanOverviewUiState(
            depotType = profile.depotType,
            supportsRo = profile.isRoSupported(),
            supportsMineral = profile.isMineralSupported(),
            evaluations = evaluations,
            scheduleStats = stats,
            missingTemplateCount = missingCount,
            componentMetricsMap = metricsMap,
            healthSummary = healthSummary,
            tdsTrendPoints = tdsPoints,
            tdsTrendDirection = tdsDirection,
            monthlyCostPoints = monthlyCosts,
            componentCostBreakdown = componentBreakdown,
            availableLogComponents = availableComponents,
            latestMembraneCheckLog = latestMembraneLog,
            linkedCekTdsSchedule = PerawatanScheduler.findLinkedSchedule(rawItems, PerawatanScheduler.LinkTarget.CEK_TDS),
            linkedMembranSchedule = PerawatanScheduler.findLinkedSchedule(rawItems, PerawatanScheduler.LinkTarget.MEMBRAN_RO),
            linkedCuciTangkiSchedule = PerawatanScheduler.findLinkedSchedule(rawItems, PerawatanScheduler.LinkTarget.CUCI_TANGKI),
            pendingSyncCount = pendingCount,
            soldMineralGallons = soldMineralGallons
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PerawatanOverviewUiState())

    private val roCalcPrefs by lazy {
        LegacyStorageMigrator.getMigratedSharedPreferences(
            context = getApplication(),
            newPrefsName = "toya_ro_calc_prefs",
            legacyPrefsName = "santoya_ro_calc_prefs"
        )
    }

    private val _roMembraneSubTab = MutableStateFlow(0)
    val roMembraneSubTab: StateFlow<Int> = _roMembraneSubTab.asStateFlow()

    private val _requestedPerawatanTab = MutableStateFlow<Int?>(null)
    val requestedPerawatanTab: StateFlow<Int?> = _requestedPerawatanTab.asStateFlow()

    fun openPerawatanCekMembran() {
        _roMembraneSubTab.value = 0
        _requestedPerawatanTab.value = 2
        sharedDeps.navigateTo(ToyaScreen.PERAWATAN)
    }

    fun consumeRequestedPerawatanTab() {
        _requestedPerawatanTab.value = null
    }

    private val _roMembraneUiState = MutableStateFlow(RoMembraneUiState())
    val roMembraneUiState: StateFlow<RoMembraneUiState> = _roMembraneUiState.asStateFlow()

    /**
     * Proyeksi ringan khusus Dashboard agar ketikan PSI/Flow/Merek pada kalkulator RO
     * tidak memicu rekomposisi di layar Dashboard.
     */
    val dashboardRoTdsInputs: StateFlow<Pair<String, String>> = _roMembraneUiState
        .map { it.tdsBakuInput to it.tdsJadiInput }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "" to "")

    private val _cipCalculatorUiState = MutableStateFlow(CipCalculatorUiState())
    val cipCalculatorUiState: StateFlow<CipCalculatorUiState> = _cipCalculatorUiState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val loadedRo = loadSavedRoMembraneState()
            _roMembraneUiState.value = loadedRo
            _cipCalculatorUiState.value = buildInitialCipState(loadedRo)
        }
    }

    // --- Stok Air Toren & Tangki Refill (TorenWaterCalculator) ---

    fun catatBeliAirTangki(
        volumeLiter: Double,
        totalHarga: Double,
        namaPemasok: String = "",
        catatan: String = "",
        tanggal: Long = System.currentTimeMillis(),
        catatKePengeluaran: Boolean = true
    ) {
        if (sharedDeps.isBusyAction.value) return
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_tangki_add))
            return
        }
        if (!volumeLiter.isFinite() || volumeLiter <= 0.0) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_tank_volume_positive))
            return
        }
        val safeVolume = volumeLiter.coerceAtLeast(0.0)
        val safeHarga = if (totalHarga.isFinite()) totalHarga.coerceAtLeast(0.0) else 0.0

        sharedDeps.launchGuardedAction(viewModelScope, "Menyimpan pengisian tangki...") {
            try {
                val namaItemExp = if (namaPemasok.isNotBlank()) {
                    "Beli Air Tangki ($namaPemasok - ${FormatUtils.formatNumber(safeVolume)} L)"
                } else {
                    "Beli Air Tangki (${FormatUtils.formatNumber(safeVolume)} L)"
                }
                repository.recordTangkiRefillWithExpense(
                    volumeLiter = safeVolume,
                    totalHarga = safeHarga,
                    namaPemasok = namaPemasok,
                    catatan = catatan,
                    tanggal = tanggal,
                    catatKePengeluaran = catatKePengeluaran,
                    expenseItemName = namaItemExp
                )

                val currentUid = depotProfile.value.uid
                syncEngine.profileStore.adjustTankStock(currentUid, safeVolume)
                syncEngine.adjustTankStockCloud(safeVolume)
                syncEngine.scheduleFlush()

                sharedDeps.showSnackbar(
                    sharedDeps.appString(R.string.msg_tank_stock_added, FormatUtils.formatNumber(safeVolume))
                )
            } catch (_: Exception) {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_tank_save_failed))
            }
        }
    }

    fun hapusBeliAirTangki(refill: TangkiRefill) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_tangki_delete))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Menghapus riwayat tangki...") {
            try {
                repository.deleteTangkiRefillWithExpense(refill)
                val currentUid = depotProfile.value.uid
                val safeVol = if (refill.volumeLiter.isFinite()) refill.volumeLiter.coerceAtLeast(0.0) else 0.0
                if (safeVol > 0.0) {
                    syncEngine.profileStore.adjustTankStock(currentUid, -safeVol)
                    syncEngine.adjustTankStockCloud(-safeVol)
                }
                syncEngine.scheduleFlush()

                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_tank_history_deleted))
            } catch (_: Exception) {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_tank_delete_failed))
            }
        }
    }

    fun sesuaikanStokToren(newStock: Double, newCapacity: Double? = null) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_toren_adjust))
            return
        }
        if (!newStock.isFinite()) return
        val safeStock = newStock.coerceAtLeast(0.0)
        val safeCap = newCapacity?.takeIf { it.isFinite() }?.coerceAtLeast(100.0)
        sharedDeps.launchGuardedAction(viewModelScope, "Menyesuaikan stok toren...") {
            val currentUid = depotProfile.value.uid
            val updated = syncEngine.profileStore.setTankStock(currentUid, safeStock, safeCap)
            syncEngine.setTankStockCloud(updated.currentTankStockLiters, safeCap)
            sharedDeps.showSnackbar(
                sharedDeps.appString(
                    R.string.msg_toren_stock_adjusted,
                    FormatUtils.formatNumber(updated.currentTankStockLiters)
                )
            )
        }
    }

    fun kurasToren(
        recordCuciTangkiLog: Boolean = false,
        catatan: String = "Kuras & bersihkan toren air baku/mineral"
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_toren_kuras))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Mencatat kuras toren...") {
            val currentUid = depotProfile.value.uid
            syncEngine.profileStore.kurasToren(currentUid)
            syncEngine.setTankStockCloud(0.0)
            if (recordCuciTangkiLog) {
                val linkedSchedule = perawatanOverviewState.value.linkedCuciTangkiSchedule
                val saved = repository.recordLinkedOrStandalonePerawatanLog(
                    targetScheduleSyncId = linkedSchedule?.syncId,
                    namaPerawatan = linkedSchedule?.nama ?: "Cuci Tangki",
                    tanggalSelesai = System.currentTimeMillis(),
                    catatan = catatan
                )
                if (saved && linkedSchedule != null) {
                    sharedDeps.showSnackbar(
                        sharedDeps.appString(R.string.msg_toren_kuras_with_schedule, linkedSchedule.nama)
                    )
                } else {
                    sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_toren_kuras_with_log))
                }
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_toren_kuras_done))
            }
        }
    }

    // --- Jadwal & Riwayat Perawatan CRUD ---

    fun addPerawatan(nama: String, intervalHari: Int, jadwalPertama: Long? = null) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_manage))
            return
        }
        val cleanName = nama.trim().take(PerawatanScheduler.MAX_SCHEDULE_NAME_LENGTH)
        if (cleanName.isBlank() || intervalHari < 1) return
        val safeInterval = intervalHari.coerceIn(
            PerawatanScheduler.MIN_INTERVAL_DAYS,
            PerawatanScheduler.MAX_INTERVAL_DAYS
        )
        val nextDue = jadwalPertama ?: PerawatanScheduler.calculateNextDueDateMillis(
            completionDateMillis = System.currentTimeMillis(),
            intervalHari = safeInterval
        )
        sharedDeps.launchGuardedAction(viewModelScope, "Menambahkan jadwal perawatan...") {
            repository.insertPerawatan(
                PerawatanItem(
                    nama = cleanName,
                    intervalHari = safeInterval,
                    terakhirSelesai = null,
                    jadwalBerikutnya = nextDue
                )
            )
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_added, cleanName))
        }
    }

    fun updatePerawatan(
        item: PerawatanItem,
        namaBaru: String,
        intervalHariBaru: Int,
        jadwalBerikutnyaBaru: Long? = null
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_edit))
            return
        }
        val cleanName = namaBaru.trim().take(PerawatanScheduler.MAX_SCHEDULE_NAME_LENGTH)
        if (cleanName.isBlank() || intervalHariBaru < 1) return
        val safeInterval = intervalHariBaru.coerceIn(
            PerawatanScheduler.MIN_INTERVAL_DAYS,
            PerawatanScheduler.MAX_INTERVAL_DAYS
        )
        val updatedDue = jadwalBerikutnyaBaru ?: if (item.terakhirSelesai != null) {
            PerawatanScheduler.calculateNextDueDateMillis(item.terakhirSelesai, safeInterval)
        } else {
            item.jadwalBerikutnya
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Memperbarui jadwal perawatan...") {
            repository.updatePerawatan(
                item.copy(
                    nama = cleanName,
                    intervalHari = safeInterval,
                    jadwalBerikutnya = updatedDue
                )
            )
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_updated, cleanName))
        }
    }

    fun snoozePerawatan(item: PerawatanItem, snoozeDays: Int) {
        val newDue = PerawatanScheduler.calculateSnoozedDueDateMillis(
            currentDueMillis = item.jadwalBerikutnya,
            snoozeDays = snoozeDays
        )
        reschedulePerawatan(item = item, newDueMillis = newDue)
    }

    fun reschedulePerawatan(item: PerawatanItem, newDueMillis: Long) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_snooze))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Menggeser jadwal perawatan...") {
            val saved = repository.reschedulePerawatan(item, newDueMillis)
            if (saved) {
                sharedDeps.showSnackbar(
                    sharedDeps.appString(R.string.msg_perawatan_snoozed, item.nama, FormatUtils.formatDateUi(newDueMillis))
                )
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_not_found))
            }
        }
    }

    fun restoreMissingDefaultPerawatan() {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_manage))
            return
        }
        val activeDepotType = depotProfile.value.depotType
        sharedDeps.launchGuardedAction(viewModelScope, "Memulihkan templat standar...") {
            val restoredCount = repository.restoreMissingDefaultPerawatan(activeDepotType)
            if (restoredCount > 0) {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_templates_added, restoredCount))
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_templates_all_exist))
            }
        }
    }

    fun completePerawatanBatch(
        items: List<PerawatanItem>,
        tanggalSelesai: Long,
        catatan: String
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_complete))
            return
        }
        if (items.isEmpty()) return
        sharedDeps.launchGuardedAction(viewModelScope, "Menyimpan penyelesaian massal...") {
            val completed = repository.completePerawatanBatch(
                items = items,
                tanggalSelesai = tanggalSelesai,
                catatan = catatan
            )
            if (completed > 0) {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_batch_done, completed))
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_batch_none))
            }
        }
    }

    fun deletePerawatan(item: PerawatanItem) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_delete))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Menghapus jadwal perawatan...") {
            repository.deletePerawatan(item)
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_deleted, item.nama))
        }
    }

    fun completePerawatan(
        item: PerawatanItem,
        tanggalSelesai: Long,
        biaya: Double,
        catatan: String
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_complete))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Menyimpan penyelesaian perawatan...") {
            val saved = repository.completePerawatan(
                item = item,
                tanggalSelesai = tanggalSelesai,
                biaya = biaya,
                catatan = catatan.trim().take(500)
            )
            if (saved) {
                val msg = if (biaya > 0.0) {
                    sharedDeps.appString(R.string.msg_perawatan_completed_with_cost, item.nama, FormatUtils.formatRupiah(biaya))
                } else {
                    sharedDeps.appString(R.string.msg_perawatan_completed, item.nama)
                }
                sharedDeps.showSnackbar(msg)
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_not_found))
            }
        }
    }

    fun updatePerawatanLog(
        log: PerawatanLog,
        tanggalSelesaiBaru: Long,
        biayaBaru: Double,
        catatanBaru: String
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_log_edit))
            return
        }
        val cleanBiaya = biayaBaru.coerceAtLeast(0.0)
        sharedDeps.launchGuardedAction(viewModelScope, "Memperbarui riwayat perawatan...") {
            val saved = repository.updatePerawatanLog(
                log = log,
                tanggalSelesaiBaru = tanggalSelesaiBaru,
                biayaBaru = cleanBiaya,
                catatanBaru = catatanBaru.trim().take(500)
            )
            if (saved) {
                val msg = if (cleanBiaya > 0.0) {
                    sharedDeps.appString(R.string.msg_perawatan_log_updated_with_cost, log.namaPerawatan, FormatUtils.formatRupiah(cleanBiaya))
                } else {
                    sharedDeps.appString(R.string.msg_perawatan_log_updated, log.namaPerawatan)
                }
                sharedDeps.showSnackbar(msg)
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_log_not_found))
            }
        }
    }

    fun deletePerawatanLog(log: PerawatanLog) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_log_delete))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Menghapus riwayat perawatan...") {
            repository.deletePerawatanLog(log)
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_log_deleted))
        }
    }

    // --- Diagnosa Kesehatan Membran RO (RoMembraneCalculator) ---

    fun updateRoTdsBaku(value: String) {
        _roMembraneUiState.update { state ->
            state.copy(
                tdsBakuInput = value,
                tdsBakuError = null,
                tdsJadiError = if (state.tdsJadiError == RoValidationFieldError.TDS_JADI_EXCEEDS_BAKU) {
                    null
                } else {
                    state.tdsJadiError
                },
                result = null,
                isSavedToHistory = false
            )
        }
    }

    fun updateRoTdsJadi(value: String) {
        _roMembraneUiState.update {
            it.copy(
                tdsJadiInput = value,
                tdsJadiError = null,
                result = null,
                isSavedToHistory = false
            )
        }
    }

    private fun formatBrandTypeLabel(brand: String, modelCode: String): String? {
        val b = brand.trim()
        val m = modelCode.trim()
        return when {
            b.isNotEmpty() && m.isNotEmpty() -> if (m.startsWith(b, ignoreCase = true)) m else "$b $m"
            m.isNotEmpty() -> m
            b.isNotEmpty() -> b
            else -> null
        }
    }

    fun updateRoBrandQuery(brand: String) {
        _roMembraneUiState.update { state ->
            val matchedLocal = RoMembraneSpecLookupService.findMatchingLocalSpec(
                brandQuery = brand,
                modelQuery = state.typeQuery,
                cachedSpecs = state.cachedSpecs
            )
            val updated = state.copy(
                brandQuery = brand,
                activeSpec = matchedLocal,
                specLookupError = null,
                result = null,
                isSavedToHistory = false
            )
            persistRoMembraneConfig(updated)
            syncCipFromRoMembraneConfig(
                category = updated.selectedCategory,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                activeSpec = matchedLocal,
                fallbackBrandModel = formatBrandTypeLabel(updated.brandQuery, updated.typeQuery),
                resetSpecLimitsIfNull = matchedLocal == null
            )
            updated
        }
    }

    fun selectRoBrand(brand: String) {
        val cleanBrand = brand.trim()
        _roMembraneUiState.update { state ->
            val brandModels = RoMembraneSpecLookupService.filterModels(
                brandQuery = cleanBrand,
                modelQuery = "",
                cachedSpecs = state.cachedSpecs
            )
            val currentMatchesBrand = state.activeSpec?.brand?.equals(cleanBrand, ignoreCase = true) == true
            val nextSpec = if (currentMatchesBrand) {
                state.activeSpec
            } else {
                brandModels.firstOrNull { it.category == state.selectedCategory }
                    ?: brandModels.firstOrNull()
            }
            val updated = if (nextSpec != null) {
                state.copy(
                    brandQuery = nextSpec.brand,
                    typeQuery = nextSpec.modelCode,
                    activeSpec = nextSpec,
                    selectedCategory = nextSpec.category,
                    parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                    gpdPerUnitInput = nextSpec.gpdPerUnit.toString(),
                    specLookupError = null,
                    gpdError = null,
                    flowAktualError = null,
                    result = null,
                    isSavedToHistory = false
                )
            } else {
                state.copy(
                    brandQuery = cleanBrand,
                    typeQuery = "",
                    activeSpec = null,
                    specLookupError = null,
                    result = null,
                    isSavedToHistory = false
                )
            }
            persistRoMembraneConfig(updated)
            syncCipFromRoMembraneConfig(
                category = updated.selectedCategory,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                activeSpec = updated.activeSpec,
                fallbackBrandModel = formatBrandTypeLabel(updated.brandQuery, updated.typeQuery)
            )
            updated
        }
    }

    fun updateRoTypeQuery(type: String) {
        _roMembraneUiState.update { state ->
            val matchedLocal = RoMembraneSpecLookupService.findMatchingLocalSpec(
                brandQuery = state.brandQuery,
                modelQuery = type,
                cachedSpecs = state.cachedSpecs
            )
            val updated = if (matchedLocal != null) {
                state.copy(
                    brandQuery = matchedLocal.brand,
                    typeQuery = type,
                    activeSpec = matchedLocal,
                    selectedCategory = matchedLocal.category,
                    parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                    gpdPerUnitInput = matchedLocal.gpdPerUnit.toString(),
                    specLookupError = null,
                    gpdError = null,
                    flowAktualError = null,
                    operatingPsiError = null,
                    feedTempError = null,
                    result = null,
                    isSavedToHistory = false
                )
            } else {
                state.copy(
                    typeQuery = type,
                    activeSpec = null,
                    specLookupError = null,
                    result = null,
                    isSavedToHistory = false
                )
            }
            persistRoMembraneConfig(updated)
            syncCipFromRoMembraneConfig(
                category = updated.selectedCategory,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                activeSpec = matchedLocal,
                fallbackBrandModel = matchedLocal?.displayTitle
                    ?: formatBrandTypeLabel(updated.brandQuery, updated.typeQuery),
                resetSpecLimitsIfNull = matchedLocal == null
            )
            updated
        }
    }

    fun selectRoModelSpec(spec: RoMembraneInternetSpec) {
        _roMembraneUiState.update { state ->
            val updated = state.copy(
                brandQuery = spec.brand,
                typeQuery = spec.modelCode,
                activeSpec = spec,
                selectedCategory = spec.category,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                gpdPerUnitInput = spec.gpdPerUnit.toString(),
                specLookupError = null,
                gpdError = null,
                flowAktualError = null,
                result = null,
                isSavedToHistory = false
            )
            persistRoMembraneConfig(updated)
            syncCipFromRoMembraneConfig(
                category = updated.selectedCategory,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                activeSpec = spec,
                fallbackBrandModel = spec.displayTitle
            )
            updated
        }
    }

    fun selectRoCategory(category: RoMembraneCategory) {
        _roMembraneUiState.update { state ->
            if (state.selectedCategory == category) return@update state
            val prevAppType = state.activeSpec?.applicationType
            val brandSpecs = RoMembraneSpecLookupService.filterModels(
                brandQuery = state.brandQuery,
                modelQuery = "",
                cachedSpecs = state.cachedSpecs
            )
            val matchingSpecForCat = brandSpecs.firstOrNull {
                it.category == category && (prevAppType == null || it.applicationType == prevAppType)
            } ?: brandSpecs.firstOrNull { it.category == category }
                ?: RoMembraneSpecLookupService.BUILT_IN_SPECS.firstOrNull {
                    it.category == category && (prevAppType == null || it.applicationType == prevAppType)
                }
                ?: RoMembraneSpecLookupService.BUILT_IN_SPECS.firstOrNull { it.category == category }
            val categoryPresets = RoMembraneCalculator.presetsForCategory(category)
            val defaultPreset = categoryPresets.firstOrNull { preset ->
                matchingSpecForCat != null && preset.gpdPerUnit == matchingSpecForCat.gpdPerUnit
            } ?: categoryPresets.firstOrNull()
            val updated = state.copy(
                selectedCategory = category,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                selectedPresetId = defaultPreset?.id,
                brandQuery = matchingSpecForCat?.brand ?: state.brandQuery,
                typeQuery = matchingSpecForCat?.modelCode ?: state.typeQuery,
                activeSpec = matchingSpecForCat,
                gpdPerUnitInput = matchingSpecForCat?.gpdPerUnit?.toString()
                    ?: defaultPreset?.gpdPerUnit?.toString()
                    ?: "",
                gpdError = null,
                flowAktualError = null,
                operatingPsiError = null,
                feedTempError = null,
                result = null,
                isSavedToHistory = false
            )
            persistRoMembraneConfig(updated)
            syncCipFromRoMembraneConfig(
                category = updated.selectedCategory,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                activeSpec = updated.activeSpec,
                fallbackBrandModel = formatBrandTypeLabel(updated.brandQuery, updated.typeQuery),
                resetSpecLimitsIfNull = updated.activeSpec == null
            )
            updated
        }
    }

    fun resetRoGpdToActiveSpec() {
        _roMembraneUiState.update { state ->
            val spec = state.activeSpec ?: return@update state
            val categoryPresets = RoMembraneCalculator.presetsForCategory(spec.category)
            val matchedPreset = categoryPresets.firstOrNull { it.gpdPerUnit == spec.gpdPerUnit }
            val updated = state.copy(
                gpdPerUnitInput = spec.gpdPerUnit.toString(),
                selectedPresetId = matchedPreset?.id,
                gpdError = null,
                flowAktualError = null,
                result = null,
                isSavedToHistory = false
            )
            persistRoMembraneConfig(updated)
            updated
        }
    }

    fun saveCustomRoSpec(rawSpec: RoMembraneInternetSpec) {
        val sanitized = RoMembraneSpecLookupService.validateAndSanitizeInternetSpec(
            rawSpec.copy(
                isCustomLocal = true,
                isFromInternet = false
            )
        )
        _roMembraneUiState.update { state ->
            val filtered = state.cachedSpecs.filterNot { existing ->
                existing.id == sanitized.id ||
                    (existing.brand.equals(sanitized.brand, ignoreCase = true) &&
                        existing.modelCode.equals(sanitized.modelCode, ignoreCase = true))
            }
            val nextCached = (listOf(sanitized) + filtered).take(60)
            val updated = state.copy(
                brandQuery = sanitized.brand,
                typeQuery = sanitized.modelCode,
                activeSpec = sanitized,
                selectedCategory = sanitized.category,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                selectedPresetId = null,
                cachedSpecs = nextCached,
                gpdPerUnitInput = sanitized.gpdPerUnit.toString(),
                specLookupError = null,
                gpdError = null,
                flowAktualError = null,
                operatingPsiError = null,
                feedTempError = null,
                result = null,
                isSavedToHistory = false
            )
            persistRoMembraneConfig(updated)
            syncCipFromRoMembraneConfig(
                category = updated.selectedCategory,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                activeSpec = sanitized,
                fallbackBrandModel = sanitized.displayTitle
            )
            updated
        }
        sharedDeps.showSnackbar(sharedDeps.appString(R.string.ro_custom_spec_saved_msg, sanitized.displayTitle))
    }

    fun deleteCustomRoSpec(specId: String) {
        _roMembraneUiState.update { state ->
            val nextCached = state.cachedSpecs.filterNot { it.id == specId }
            val nextCompare = state.compareSpecIds.filterNot { it == specId }
            val deletedWasActive = state.activeSpec?.id == specId
            val fallbackSpec = if (deletedWasActive) {
                RoMembraneSpecLookupService.findMatchingLocalSpec(
                    brandQuery = state.brandQuery,
                    modelQuery = state.typeQuery,
                    cachedSpecs = nextCached
                ) ?: RoMembraneSpecLookupService.BUILT_IN_SPECS.firstOrNull {
                    it.category == state.selectedCategory
                }
            } else {
                state.activeSpec
            }
            val updated = if (deletedWasActive && fallbackSpec != null) {
                state.copy(
                    cachedSpecs = nextCached,
                    compareSpecIds = nextCompare,
                    activeSpec = fallbackSpec,
                    brandQuery = fallbackSpec.brand,
                    typeQuery = fallbackSpec.modelCode,
                    selectedCategory = fallbackSpec.category,
                    gpdPerUnitInput = fallbackSpec.gpdPerUnit.toString(),
                    result = null,
                    isSavedToHistory = false
                )
            } else {
                state.copy(
                    cachedSpecs = nextCached,
                    compareSpecIds = nextCompare,
                    activeSpec = if (deletedWasActive) null else state.activeSpec
                )
            }
            persistRoMembraneConfig(updated)
            syncCipFromRoMembraneConfig(
                category = updated.selectedCategory,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                activeSpec = updated.activeSpec,
                fallbackBrandModel = formatBrandTypeLabel(updated.brandQuery, updated.typeQuery),
                resetSpecLimitsIfNull = updated.activeSpec == null
            )
            updated
        }
    }

    fun toggleCompareRoSpec(specId: String) {
        _roMembraneUiState.update { state ->
            val current = state.compareSpecIds
            val next = when {
                specId in current -> current.filterNot { it == specId }
                current.size >= 2 -> listOf(current.last(), specId)
                else -> current + specId
            }
            state.copy(compareSpecIds = next)
        }
    }

    fun clearCompareRoSpecs() {
        _roMembraneUiState.update { it.copy(compareSpecIds = emptyList()) }
    }

    @Suppress("UNUSED_PARAMETER")
    fun updateRoParallelCount(count: Int) {
        val singleTube = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES
        _roMembraneUiState.update { state ->
            val updated = state.copy(
                parallelCount = singleTube,
                result = null,
                isSavedToHistory = false
            )
            persistRoMembraneConfig(updated)
            syncCipFromRoMembraneConfig(
                category = updated.selectedCategory,
                parallelCount = singleTube,
                activeSpec = updated.activeSpec,
                fallbackBrandModel = formatBrandTypeLabel(updated.brandQuery, updated.typeQuery)
            )
            updated
        }
    }

    fun toggleRoPreset(preset: RoMembranePreset) {
        _roMembraneUiState.update { state ->
            val isDeselecting = state.selectedPresetId == preset.id
            val updated = if (isDeselecting) {
                state.copy(
                    selectedPresetId = null,
                    parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                    gpdPerUnitInput = "",
                    gpdError = null,
                    flowAktualError = if (state.flowAktualError == RoValidationFieldError.PAIR_REQUIRED_WITH_GPD) null else state.flowAktualError,
                    result = null,
                    isSavedToHistory = false
                )
            } else {
                state.copy(
                    selectedCategory = preset.category,
                    parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                    selectedPresetId = preset.id,
                    gpdPerUnitInput = preset.gpdPerUnit.toString(),
                    gpdError = null,
                    flowAktualError = null,
                    result = null,
                    isSavedToHistory = false
                )
            }
            persistRoMembraneConfig(updated)
            syncCipFromRoMembraneConfig(
                category = updated.selectedCategory,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                activeSpec = updated.activeSpec,
                fallbackBrandModel = formatBrandTypeLabel(updated.brandQuery, updated.typeQuery)
            )
            updated
        }
    }

    fun updateRoGpdPerUnit(value: String) {
        _roMembraneUiState.update { state ->
            val trimmed = value.trim()
            val parsedGpdInt = RoMembraneCalculator.parseDecimalInput(trimmed, allowThousandsDot = true)?.toInt()
            val categoryPresets = RoMembraneCalculator.presetsForCategory(state.selectedCategory)
            val matchedPreset = categoryPresets.firstOrNull {
                (it.gpdPerUnit.toString() == trimmed || it.gpdPerUnit == parsedGpdInt) && it.id == state.selectedPresetId
            } ?: categoryPresets.firstOrNull {
                it.gpdPerUnit.toString() == trimmed || it.gpdPerUnit == parsedGpdInt
            }
            val updated = state.copy(
                gpdPerUnitInput = value,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                selectedPresetId = matchedPreset?.id,
                gpdError = null,
                flowAktualError = if (state.flowAktualError == RoValidationFieldError.PAIR_REQUIRED_WITH_GPD) null else state.flowAktualError,
                result = null,
                isSavedToHistory = false
            )
            persistRoMembraneConfig(updated)
            updated
        }
    }

    fun updateRoActualFlowLpm(value: String) {
        _roMembraneUiState.update { state ->
            state.copy(
                actualFlowLpmInput = value,
                flowAktualError = null,
                gpdError = if (state.gpdError == RoValidationFieldError.PAIR_REQUIRED_WITH_FLOW) null else state.gpdError,
                result = null,
                isSavedToHistory = false
            )
        }
    }

    fun updateRoOperatingPsi(value: String) {
        _roMembraneUiState.update { state ->
            state.copy(
                operatingPsiInput = value,
                operatingPsiError = null,
                result = null,
                isSavedToHistory = false
            )
        }
    }

    fun updateRoFeedTempCelsius(value: String) {
        _roMembraneUiState.update { state ->
            state.copy(
                feedTempCelsiusInput = value,
                feedTempError = null,
                result = null,
                isSavedToHistory = false
            )
        }
    }

    fun calculateRoMembraneHealth() {
        val state = _roMembraneUiState.value
        val activeSpec = state.activeSpec
        val activePreset = RoMembraneCalculator.findPresetById(state.selectedPresetId)
        val resolvedTypeName = activeSpec?.displayTitle
            ?: formatBrandTypeLabel(state.brandQuery, state.typeQuery)
            ?: activePreset?.typeName
        val resolvedPsiHint = activeSpec?.psiHint ?: activePreset?.psiHint
        val resolvedMaxFeedTds = activeSpec?.maxFeedTdsPpm ?: activePreset?.maxFeedTdsPpm
        val resolvedNominalRej = activeSpec?.nominalRejectionPercent ?: activePreset?.nominalRejectionPercent
        val resolvedMinRej = activeSpec?.minRejectionPercent ?: activePreset?.minRejectionPercent
        val resolvedTestPsi = activeSpec?.testPressurePsi ?: activePreset?.testPressurePsi
        val resolvedTestNaCl = activeSpec?.testFeedNaClPpm ?: activePreset?.testFeedNaClPpm

        when (
            val outcome = RoMembraneCalculator.evaluateInputs(
                tdsBakuRaw = state.tdsBakuInput,
                tdsJadiRaw = state.tdsJadiInput,
                gpdPerUnitRaw = state.gpdPerUnitInput,
                actualFlowLpmRaw = state.actualFlowLpmInput,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                presetTypeName = resolvedTypeName,
                presetPsiHint = resolvedPsiHint,
                presetMaxFeedTdsPpm = resolvedMaxFeedTds,
                nominalRejectionPercent = resolvedNominalRej,
                minRejectionPercent = resolvedMinRej,
                testPressurePsi = resolvedTestPsi,
                testFeedNaClPpm = resolvedTestNaCl,
                operatingPsiRaw = state.operatingPsiInput,
                feedTempCelsiusRaw = state.feedTempCelsiusInput,
                maxOperatingPressurePsi = activeSpec?.maxOperatingPressurePsi,
                maxOperatingTempCelsius = activeSpec?.cipMaxTempCelsius,
                category = activeSpec?.category ?: state.selectedCategory,
                testRecoveryPercent = activeSpec?.testRecoveryPercent
            )
        ) {
            is RoMembraneEvaluationOutcome.ValidationError -> {
                _roMembraneUiState.update {
                    it.copy(
                        tdsBakuError = outcome.tdsBakuError,
                        tdsJadiError = outcome.tdsJadiError,
                        gpdError = outcome.gpdError,
                        flowAktualError = outcome.flowAktualError,
                        operatingPsiError = outcome.operatingPsiError,
                        feedTempError = outcome.feedTempError,
                        result = null,
                        isSavedToHistory = false
                    )
                }
            }
            is RoMembraneEvaluationOutcome.Success -> {
                _roMembraneUiState.update { st ->
                    val updated = st.copy(
                        tdsBakuError = null,
                        tdsJadiError = null,
                        gpdError = null,
                        flowAktualError = null,
                        operatingPsiError = null,
                        feedTempError = null,
                        result = outcome.result,
                        isSavedToHistory = false
                    )
                    persistRoMembraneConfig(updated)
                    updated
                }
            }
        }
    }

    fun resetRoMembraneCalculator() {
        _roMembraneUiState.update { state ->
            state.copy(
                tdsBakuInput = "",
                tdsJadiInput = "",
                actualFlowLpmInput = "",
                operatingPsiInput = "",
                feedTempCelsiusInput = "",
                tdsBakuError = null,
                tdsJadiError = null,
                gpdError = null,
                flowAktualError = null,
                operatingPsiError = null,
                feedTempError = null,
                specLookupError = null,
                result = null,
                isSavedToHistory = false
            )
        }
    }

    private fun loadSavedRoMembraneState(): RoMembraneUiState {
        return try {
            val storedCatalogVersion = roCalcPrefs.getInt("ro_calc_catalog_version", 1)
            val needsMigration = storedCatalogVersion < RoMembraneSpecLookupService.CATALOG_VERSION
            val savedCategoryName = roCalcPrefs.getString("ro_calc_category", null)
            val savedCategory = RoMembraneCategory.fromLegacyOrName(savedCategoryName)
            val cachedSpecsJson = roCalcPrefs.getString("ro_calc_cached_specs_json", null)
            val rawCachedSpecs = RoMembraneSpecLookupService.deserializeCachedSpecs(cachedSpecsJson)
            val cachedSpecs = RoMembraneSpecLookupService.migrateCachedSpecs(
                cachedSpecs = rawCachedSpecs,
                storedVersion = storedCatalogVersion
            )

            val savedBrand = roCalcPrefs.getString("ro_calc_brand_query", null)?.trim()
                ?: "Vontron"
            val savedType = roCalcPrefs.getString("ro_calc_type_query", null)?.trim()
                ?: "ULP21-4040"
            val matchedSpec = RoMembraneSpecLookupService.findMatchingLocalSpec(
                brandQuery = savedBrand,
                modelQuery = savedType,
                cachedSpecs = cachedSpecs
            ) ?: RoMembraneSpecLookupService.BUILT_IN_SPECS.firstOrNull {
                it.category == savedCategory
            } ?: RoMembraneSpecLookupService.BUILT_IN_SPECS.firstOrNull()

            val wasLegacyAliasRemapped = matchedSpec != null &&
                savedType.isNotBlank() &&
                !savedType.equals(matchedSpec.modelCode, ignoreCase = true)

            val resolvedBrand = if (matchedSpec != null && (needsMigration || wasLegacyAliasRemapped || savedBrand.isEmpty())) {
                matchedSpec.brand
            } else {
                savedBrand.ifEmpty { matchedSpec?.brand ?: "Vontron" }
            }
            val resolvedType = if (matchedSpec != null && (needsMigration || wasLegacyAliasRemapped || savedType.isEmpty())) {
                matchedSpec.modelCode
            } else {
                savedType.ifEmpty { matchedSpec?.modelCode ?: "ULP21-4040" }
            }

            val rawPresetId = roCalcPrefs.getString("ro_calc_preset_id", null)
            val matchedPreset = RoMembraneCalculator.findPresetById(rawPresetId)
                ?.takeIf { it.category == (matchedSpec?.category ?: savedCategory) }
            val savedPresetId = matchedPreset?.id
                ?: if ((matchedSpec?.category ?: savedCategory) == RoMembraneCategory.SIZE_4040 && rawPresetId == null) "4040_ulp" else null
            val savedGpd = roCalcPrefs.getString("ro_calc_gpd", "") ?: ""
            val shouldRefreshStaleGpd = matchedSpec != null && needsMigration && (
                RoMembraneSpecLookupService.isLegacyStaleGpdForSpec(matchedSpec, savedGpd) ||
                    wasLegacyAliasRemapped
                )
            val resolvedGpd = when {
                shouldRefreshStaleGpd -> matchedSpec!!.gpdPerUnit.toString()
                savedGpd.isNotBlank() -> savedGpd
                matchedSpec != null -> matchedSpec.gpdPerUnit.toString()
                savedPresetId != null -> RoMembraneCalculator.findPresetById(savedPresetId)?.gpdPerUnit?.toString() ?: "2600"
                else -> "2600"
            }

            val savedTdsBaku = roCalcPrefs.getString("ro_calc_last_tds_baku", "") ?: ""
            val savedTdsJadi = roCalcPrefs.getString("ro_calc_last_tds_jadi", "") ?: ""

            val loadedState = RoMembraneUiState(
                tdsBakuInput = savedTdsBaku,
                tdsJadiInput = savedTdsJadi,
                selectedCategory = matchedSpec?.category ?: savedCategory,
                parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                selectedPresetId = savedPresetId,
                brandQuery = resolvedBrand,
                typeQuery = resolvedType,
                activeSpec = matchedSpec,
                cachedSpecs = cachedSpecs,
                gpdPerUnitInput = resolvedGpd
            )
            if (needsMigration) {
                persistRoMembraneConfig(loadedState)
            }
            loadedState
        } catch (_: Exception) {
            RoMembraneUiState()
        }
    }

    private fun persistRoMembraneConfig(state: RoMembraneUiState) {
        try {
            roCalcPrefs.edit()
                .putInt("ro_calc_catalog_version", RoMembraneSpecLookupService.CATALOG_VERSION)
                .putString("ro_calc_category", state.selectedCategory.name)
                .putInt("ro_calc_parallel_count", RoMembraneCalculator.MIN_PARALLEL_MEMBRANES)
                .putString("ro_calc_preset_id", state.selectedPresetId)
                .putString("ro_calc_brand_query", state.brandQuery)
                .putString("ro_calc_type_query", state.typeQuery)
                .putString("ro_calc_gpd", state.gpdPerUnitInput)
                .putString("ro_calc_last_tds_baku", state.tdsBakuInput)
                .putString("ro_calc_last_tds_jadi", state.tdsJadiInput)
                .putString(
                    "ro_calc_cached_specs_json",
                    RoMembraneSpecLookupService.serializeCachedSpecs(state.cachedSpecs)
                )
                .apply()
        } catch (_: Exception) {
            // Abaikan jika penyimpanan preferensi lokal gagal
        }
    }

    fun saveRoMembraneCheckToHistory(
        namaPerawatan: String,
        statusLabel: String,
        diagnosisText: String,
        linkToSchedule: Boolean = true
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_membrane_save))
            return
        }
        val currentState = _roMembraneUiState.value
        val result = currentState.result ?: return
        if (currentState.isSavedToHistory) return

        val catatan = RoMembraneCalculator.buildHistoryNote(
            result = result,
            statusLabel = statusLabel,
            diagnosisText = diagnosisText
        )
        val targetSchedule = if (linkToSchedule) {
            perawatanOverviewState.value.linkedCekTdsSchedule
        } else {
            null
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Menyimpan hasil cek membran...") {
            val saved = repository.recordLinkedOrStandalonePerawatanLog(
                targetScheduleSyncId = targetSchedule?.syncId,
                namaPerawatan = namaPerawatan,
                tanggalSelesai = System.currentTimeMillis(),
                catatan = catatan
            )
            if (saved) {
                _roMembraneUiState.update { it.copy(isSavedToHistory = true) }
                if (targetSchedule != null) {
                    sharedDeps.showSnackbar(
                        sharedDeps.appString(R.string.msg_membrane_saved_with_schedule, targetSchedule.nama)
                    )
                } else {
                    sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_membrane_saved))
                }
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_membrane_save_failed))
            }
        }
    }

    fun recordQuickTdsFromDashboard(
        tdsBakuRaw: String,
        tdsJadiRaw: String,
        onSuccess: () -> Unit = {}
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_membrane_save))
            return
        }
        val cleanBaku = tdsBakuRaw.trim()
        val cleanJadi = tdsJadiRaw.trim()
        val parsedJadi = RoMembraneCalculator.parseDecimalInput(cleanJadi, allowThousandsDot = true)
        val parsedBaku = if (cleanBaku.isNotEmpty()) {
            RoMembraneCalculator.parseDecimalInput(cleanBaku, allowThousandsDot = true)
        } else {
            null
        }
        if (parsedJadi == null || parsedJadi < 0.0 || (parsedBaku != null && (parsedBaku <= 0.0 || parsedJadi > parsedBaku))) {
            return
        }

        _roMembraneUiState.update { state ->
            val next = state.copy(
                tdsBakuInput = if (parsedBaku != null) cleanBaku else state.tdsBakuInput,
                tdsJadiInput = cleanJadi,
                tdsBakuError = null,
                tdsJadiError = null,
                isSavedToHistory = false
            )
            persistRoMembraneConfig(next)
            next
        }
        if (parsedBaku != null) {
            calculateRoMembraneHealth()
        }

        val jadiText = RoMembraneCalculator.formatDecimalId(parsedJadi, 1)
        val note = if (parsedBaku != null && parsedBaku > 0.0) {
            val rej = (((parsedBaku - parsedJadi) / parsedBaku) * 100.0).coerceIn(0.0, 100.0)
            val bakuText = RoMembraneCalculator.formatDecimalId(parsedBaku, 1)
            val rejText = RoMembraneCalculator.formatDecimalId(rej, 1)
            "Rejeksi TDS: $rejText% (Baku $bakuText ppm -> Jadi $jadiText ppm)"
        } else {
            "Cek TDS Air RO: $jadiText ppm"
        }
        val targetSchedule = perawatanOverviewState.value.linkedCekTdsSchedule
        onSuccess()
        sharedDeps.launchGuardedAction(viewModelScope, "Menyimpan catatan TDS...") {
            repository.recordLinkedOrStandalonePerawatanLog(
                targetScheduleSyncId = targetSchedule?.syncId,
                namaPerawatan = targetSchedule?.nama ?: "Cek TDS Air RO",
                tanggalSelesai = System.currentTimeMillis(),
                catatan = note
            )
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.dashboard_quick_tds_saved_snackbar, jadiText))
        }
    }

    // --- Kalkulator Dosis CIP (CipDosageCalculator) ---

    private fun buildInitialCipState(roState: RoMembraneUiState): CipCalculatorUiState {
        val housing = CipHousingSize.fromRoMembraneCategory(roState.selectedCategory)
        val tubes = CipDosageCalculator.MIN_TUBE_COUNT
        val suggestedLiters = CipDosageCalculator.suggestWaterVolumeLiters(housing, tubes)
        val defaultMode = CipCleaningMode.CITRIC_ACID
        val waterStr = CipDosageCalculator.formatDecimalId(suggestedLiters, 1)
        val concStr = CipDosageCalculator.formatDecimalId(defaultMode.defaultConcentrationPercent, 2)
        val spec = roState.activeSpec
        val brandModel = spec?.displayTitle
            ?: formatBrandTypeLabel(roState.brandQuery, roState.typeQuery)
            ?: "Vontron ULP21-4040"
        val safePhRange = spec?.cipSafePhRange ?: "pH 2,0 – 12,0"
        val maxTemp = spec?.cipMaxTempCelsius ?: 45
        val maxDeltaPsi = spec?.maxDeltaPsi ?: RoMembraneCatalogData.defaultDeltaPsiForCategory(roState.selectedCategory)
        val appType = spec?.applicationType
        val feedSpacerMil = spec?.feedSpacerMil
        val initialOutcome = CipDosageCalculator.evaluateInputs(
            mode = defaultMode,
            housingSize = housing,
            tubeCount = tubes,
            waterVolumeRaw = waterStr,
            concentrationRaw = concStr,
            membraneSafePhRange = safePhRange,
            membraneMaxTempCelsius = maxTemp,
            membraneMaxDeltaPsi = maxDeltaPsi,
            membraneApplicationType = appType,
            membraneFeedSpacerMil = feedSpacerMil
        )
        return CipCalculatorUiState(
            selectedMode = defaultMode,
            selectedHousing = housing,
            tubeCount = tubes,
            waterVolumeInput = waterStr,
            isCustomWaterVolume = false,
            concentrationInput = concStr,
            result = (initialOutcome as? CipEvaluationOutcome.Success)?.result,
            activeMembraneBrandModel = brandModel,
            activeMembraneSafePhRange = safePhRange,
            activeMembraneMaxTempCelsius = maxTemp,
            activeMembraneMaxDeltaPsi = maxDeltaPsi,
            activeMembraneApplicationType = appType,
            activeMembraneFeedSpacerMil = feedSpacerMil
        )
    }

    private fun evaluateAndApplyCipState(base: CipCalculatorUiState): CipCalculatorUiState {
        return when (
            val outcome = CipDosageCalculator.evaluateInputs(
                mode = base.selectedMode,
                housingSize = base.selectedHousing,
                tubeCount = CipDosageCalculator.MIN_TUBE_COUNT,
                waterVolumeRaw = base.waterVolumeInput,
                concentrationRaw = base.concentrationInput,
                membraneSafePhRange = base.activeMembraneSafePhRange,
                membraneMaxTempCelsius = base.activeMembraneMaxTempCelsius,
                membraneMaxDeltaPsi = base.activeMembraneMaxDeltaPsi,
                membraneApplicationType = base.activeMembraneApplicationType,
                membraneFeedSpacerMil = base.activeMembraneFeedSpacerMil
            )
        ) {
            is CipEvaluationOutcome.Success -> base.copy(
                tubeCount = CipDosageCalculator.MIN_TUBE_COUNT,
                volumeError = null,
                concentrationError = null,
                result = outcome.result,
                isSavedToHistory = false
            )
            is CipEvaluationOutcome.ValidationError -> base.copy(
                tubeCount = CipDosageCalculator.MIN_TUBE_COUNT,
                volumeError = outcome.volumeError,
                concentrationError = outcome.concentrationError,
                result = null,
                isSavedToHistory = false
            )
        }
    }

    private fun syncCipFromRoMembraneConfig(
        category: RoMembraneCategory,
        @Suppress("UNUSED_PARAMETER") parallelCount: Int = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
        activeSpec: RoMembraneInternetSpec? = _roMembraneUiState.value.activeSpec,
        fallbackBrandModel: String? = null,
        resetSpecLimitsIfNull: Boolean = false
    ) {
        val mappedHousing = CipHousingSize.fromRoMembraneCategory(category)
        val singleTube = CipDosageCalculator.MIN_TUBE_COUNT
        _cipCalculatorUiState.update { state ->
            val newSuggested = CipDosageCalculator.suggestWaterVolumeLiters(mappedHousing, singleTube)
            val newWaterInput = if (state.isCustomWaterVolume && state.selectedHousing == mappedHousing) {
                state.waterVolumeInput
            } else {
                CipDosageCalculator.formatDecimalId(newSuggested, 1)
            }
            val brandModel = activeSpec?.displayTitle
                ?: fallbackBrandModel?.takeIf { it.isNotBlank() }
                ?: if (resetSpecLimitsIfNull) "Membran RO ${mappedHousing.shortCode}" else state.activeMembraneBrandModel
            val safePhRange = activeSpec?.cipSafePhRange
                ?: if (resetSpecLimitsIfNull) "pH 2,0 – 12,0" else state.activeMembraneSafePhRange
            val maxTemp = activeSpec?.cipMaxTempCelsius
                ?: if (resetSpecLimitsIfNull) 45 else state.activeMembraneMaxTempCelsius
            val maxDeltaPsi = activeSpec?.maxDeltaPsi
                ?: if (resetSpecLimitsIfNull) RoMembraneCatalogData.defaultDeltaPsiForCategory(category) else state.activeMembraneMaxDeltaPsi
            val appType = activeSpec?.applicationType
                ?: if (resetSpecLimitsIfNull) null else state.activeMembraneApplicationType
            val feedSpacerMil = activeSpec?.feedSpacerMil
                ?: if (resetSpecLimitsIfNull) null else state.activeMembraneFeedSpacerMil
            evaluateAndApplyCipState(
                state.copy(
                    selectedHousing = mappedHousing,
                    tubeCount = singleTube,
                    waterVolumeInput = newWaterInput,
                    isCustomWaterVolume = state.isCustomWaterVolume && state.selectedHousing == mappedHousing,
                    activeMembraneBrandModel = brandModel,
                    activeMembraneSafePhRange = safePhRange,
                    activeMembraneMaxTempCelsius = maxTemp,
                    activeMembraneMaxDeltaPsi = maxDeltaPsi,
                    activeMembraneApplicationType = appType,
                    activeMembraneFeedSpacerMil = feedSpacerMil
                )
            )
        }
    }

    fun setRoMembraneSubTab(index: Int) {
        _roMembraneSubTab.value = index.coerceIn(0, 1)
    }

    fun openCipFromDiagnosis(result: RoMembraneResult) {
        val roState = _roMembraneUiState.value
        val activeSpec = roState.activeSpec
        val mappedHousing = CipHousingSize.fromRoMembraneCategory(roState.selectedCategory)
        val singleTube = CipDosageCalculator.MIN_TUBE_COUNT
        val plan = CipDosageCalculator.buildCipRecommendationPlan(
            status = result.status,
            cause = result.diagnosisCause,
            flowDropPercent = result.flowDropPercent,
            membraneApplicationType = activeSpec?.applicationType
        )
        val recommendedMode = plan.primaryMode
        val defaultConc = CipDosageCalculator.formatDecimalId(recommendedMode.defaultConcentrationPercent, 2)
        val brandModel = activeSpec?.displayTitle
            ?: formatBrandTypeLabel(roState.brandQuery, roState.typeQuery)
            ?: result.presetTypeName
            ?: "Membran RO ${mappedHousing.shortCode}"
        val safePhRange = activeSpec?.cipSafePhRange ?: "pH 2,0 – 12,0"
        val maxTemp = activeSpec?.cipMaxTempCelsius ?: 45
        val maxDeltaPsi = activeSpec?.maxDeltaPsi ?: RoMembraneCatalogData.defaultDeltaPsiForCategory(roState.selectedCategory)

        _cipCalculatorUiState.update { state ->
            val keepCustomWater = state.isCustomWaterVolume && state.selectedHousing == mappedHousing
            val waterInput = if (keepCustomWater) {
                state.waterVolumeInput
            } else {
                CipDosageCalculator.formatDecimalId(
                    CipDosageCalculator.suggestWaterVolumeLiters(mappedHousing, singleTube),
                    1
                )
            }
            evaluateAndApplyCipState(
                state.copy(
                    selectedMode = recommendedMode,
                    selectedHousing = mappedHousing,
                    tubeCount = singleTube,
                    waterVolumeInput = waterInput,
                    isCustomWaterVolume = keepCustomWater,
                    concentrationInput = defaultConc,
                    recommendedFromDiagnosis = recommendedMode,
                    activeMembraneBrandModel = brandModel,
                    activeMembraneSafePhRange = safePhRange,
                    activeMembraneMaxTempCelsius = maxTemp,
                    activeMembraneMaxDeltaPsi = maxDeltaPsi,
                    activeMembraneApplicationType = activeSpec?.applicationType,
                    activeMembraneFeedSpacerMil = activeSpec?.feedSpacerMil,
                    cipRecommendationPlan = plan
                )
            )
        }
        _roMembraneSubTab.value = 1
    }

    fun selectCipMode(mode: CipCleaningMode) {
        _cipCalculatorUiState.update { state ->
            if (state.selectedMode == mode && state.recommendedFromDiagnosis == null) return@update state
            val defaultConc = CipDosageCalculator.formatDecimalId(mode.defaultConcentrationPercent, 2)
            evaluateAndApplyCipState(
                state.copy(
                    selectedMode = mode,
                    concentrationInput = defaultConc,
                    recommendedFromDiagnosis = if (state.selectedMode == mode) state.recommendedFromDiagnosis else null,
                    cipRecommendationPlan = if (state.selectedMode == mode) state.cipRecommendationPlan else null
                )
            )
        }
    }

    fun selectCipHousing(housing: CipHousingSize) {
        val singleTube = CipDosageCalculator.MIN_TUBE_COUNT
        val currentRo = _roMembraneUiState.value
        val targetCategory = housing.toRoMembraneCategory(currentRo.selectedCategory)
        val syncedSpec: RoMembraneInternetSpec? = if (currentRo.selectedCategory == targetCategory) {
            currentRo.activeSpec
        } else {
            val prevAppType = currentRo.activeSpec?.applicationType
            val brandSpecs = RoMembraneSpecLookupService.filterModels(
                brandQuery = currentRo.brandQuery,
                modelQuery = "",
                cachedSpecs = currentRo.cachedSpecs
            )
            val matchingSpecForCat = brandSpecs.firstOrNull {
                it.category == targetCategory && (prevAppType == null || it.applicationType == prevAppType)
            } ?: brandSpecs.firstOrNull { it.category == targetCategory }
                ?: RoMembraneSpecLookupService.BUILT_IN_SPECS.firstOrNull { it.category == targetCategory }
            val categoryPresets = RoMembraneCalculator.presetsForCategory(targetCategory)
            val defaultPreset = categoryPresets.firstOrNull { preset ->
                matchingSpecForCat != null && preset.gpdPerUnit == matchingSpecForCat.gpdPerUnit
            } ?: categoryPresets.firstOrNull()
            _roMembraneUiState.update { roState ->
                val updatedRo = roState.copy(
                    selectedCategory = targetCategory,
                    parallelCount = RoMembraneCalculator.MIN_PARALLEL_MEMBRANES,
                    selectedPresetId = defaultPreset?.id,
                    brandQuery = matchingSpecForCat?.brand ?: roState.brandQuery,
                    typeQuery = matchingSpecForCat?.modelCode ?: roState.typeQuery,
                    activeSpec = matchingSpecForCat,
                    gpdPerUnitInput = matchingSpecForCat?.gpdPerUnit?.toString()
                        ?: defaultPreset?.gpdPerUnit?.toString()
                        ?: roState.gpdPerUnitInput,
                    gpdError = null,
                    flowAktualError = null,
                    operatingPsiError = null,
                    feedTempError = null,
                    result = null,
                    isSavedToHistory = false
                )
                persistRoMembraneConfig(updatedRo)
                updatedRo
            }
            matchingSpecForCat
        }

        _cipCalculatorUiState.update { state ->
            val newSuggested = CipDosageCalculator.suggestWaterVolumeLiters(housing, singleTube)
            val newWaterStr = CipDosageCalculator.formatDecimalId(newSuggested, 1)
            val updatedRo = _roMembraneUiState.value
            val brandModel = syncedSpec?.displayTitle
                ?: formatBrandTypeLabel(updatedRo.brandQuery, updatedRo.typeQuery)
                ?: "Membran RO ${housing.shortCode}"
            evaluateAndApplyCipState(
                state.copy(
                    selectedHousing = housing,
                    tubeCount = singleTube,
                    waterVolumeInput = newWaterStr,
                    isCustomWaterVolume = false,
                    activeMembraneBrandModel = brandModel,
                    activeMembraneSafePhRange = syncedSpec?.cipSafePhRange ?: "pH 2,0 – 12,0",
                    activeMembraneMaxTempCelsius = syncedSpec?.cipMaxTempCelsius ?: 45,
                    activeMembraneMaxDeltaPsi = syncedSpec?.maxDeltaPsi
                        ?: RoMembraneCatalogData.defaultDeltaPsiForCategory(targetCategory),
                    activeMembraneApplicationType = syncedSpec?.applicationType,
                    activeMembraneFeedSpacerMil = syncedSpec?.feedSpacerMil
                )
            )
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun updateCipTubeCount(count: Int) {
        val singleTube = CipDosageCalculator.MIN_TUBE_COUNT
        _cipCalculatorUiState.update { state ->
            val newSuggested = CipDosageCalculator.suggestWaterVolumeLiters(state.selectedHousing, singleTube)
            val newWaterStr = CipDosageCalculator.formatDecimalId(newSuggested, 1)
            evaluateAndApplyCipState(
                state.copy(
                    tubeCount = singleTube,
                    waterVolumeInput = newWaterStr,
                    isCustomWaterVolume = false
                )
            )
        }
        _roMembraneUiState.update { roState ->
            if (roState.parallelCount == singleTube) {
                roState
            } else {
                val updatedRo = roState.copy(
                    parallelCount = singleTube,
                    result = null,
                    isSavedToHistory = false
                )
                persistRoMembraneConfig(updatedRo)
                updatedRo
            }
        }
    }

    fun updateCipWaterVolume(value: String) {
        _cipCalculatorUiState.update { state ->
            val suggested = CipDosageCalculator.suggestWaterVolumeLiters(
                state.selectedHousing,
                CipDosageCalculator.MIN_TUBE_COUNT
            )
            val parsed = CipDosageCalculator.parseDecimalInput(value)
            val isCustom = parsed == null || abs(parsed - suggested) > 0.05
            evaluateAndApplyCipState(
                state.copy(
                    waterVolumeInput = value,
                    isCustomWaterVolume = isCustom
                )
            )
        }
    }

    fun applyCipSuggestedWaterVolume() {
        _cipCalculatorUiState.update { state ->
            val suggested = CipDosageCalculator.suggestWaterVolumeLiters(
                state.selectedHousing,
                CipDosageCalculator.MIN_TUBE_COUNT
            )
            val waterStr = CipDosageCalculator.formatDecimalId(suggested, 1)
            evaluateAndApplyCipState(
                state.copy(
                    waterVolumeInput = waterStr,
                    isCustomWaterVolume = false
                )
            )
        }
    }

    fun updateCipConcentration(value: String) {
        _cipCalculatorUiState.update { state ->
            evaluateAndApplyCipState(state.copy(concentrationInput = value))
        }
    }

    fun updateCipBiayaInput(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(12)
        _cipCalculatorUiState.update { state ->
            state.copy(
                biayaInput = digitsOnly,
                isSavedToHistory = false
            )
        }
    }

    fun updateCipExtraNote(value: String) {
        _cipCalculatorUiState.update { state ->
            state.copy(
                extraNoteInput = value.take(160),
                isSavedToHistory = false
            )
        }
    }

    fun calculateCipDosage() {
        _cipCalculatorUiState.update { state ->
            evaluateAndApplyCipState(state)
        }
    }

    fun resetCipCalculator() {
        _cipCalculatorUiState.update { state ->
            val suggested = CipDosageCalculator.suggestWaterVolumeLiters(
                state.selectedHousing,
                CipDosageCalculator.MIN_TUBE_COUNT
            )
            val waterStr = CipDosageCalculator.formatDecimalId(suggested, 1)
            val concStr = CipDosageCalculator.formatDecimalId(state.selectedMode.defaultConcentrationPercent, 2)
            evaluateAndApplyCipState(
                state.copy(
                    tubeCount = CipDosageCalculator.MIN_TUBE_COUNT,
                    waterVolumeInput = waterStr,
                    isCustomWaterVolume = false,
                    concentrationInput = concStr,
                    biayaInput = "",
                    extraNoteInput = "",
                    recommendedFromDiagnosis = null,
                    cipRecommendationPlan = null
                )
            )
        }
    }

    fun saveCipDosageToHistory(
        namaPerawatan: String,
        modeShortLabel: String,
        housingLabel: String,
        linkToSchedule: Boolean = true
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_cip_save))
            return
        }
        val currentState = _cipCalculatorUiState.value
        val result = currentState.result ?: return
        if (currentState.isSavedToHistory) return

        val biayaNominal = currentState.biayaInput.toLongOrNull()?.toDouble()?.coerceAtLeast(0.0) ?: 0.0
        val catatan = CipDosageCalculator.buildHistoryNote(
            result = result,
            modeShortLabel = modeShortLabel,
            housingLabel = housingLabel,
            extraNote = currentState.extraNoteInput,
            membraneBrandModel = currentState.activeMembraneBrandModel
        )
        val targetSchedule = if (linkToSchedule) {
            perawatanOverviewState.value.linkedMembranSchedule
        } else {
            null
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Menyimpan riwayat pencucian membran (CIP)...") {
            val saved = repository.recordLinkedOrStandalonePerawatanLog(
                targetScheduleSyncId = targetSchedule?.syncId,
                namaPerawatan = namaPerawatan,
                tanggalSelesai = System.currentTimeMillis(),
                catatan = catatan,
                biaya = biayaNominal
            )
            if (saved) {
                _cipCalculatorUiState.update { it.copy(isSavedToHistory = true) }
                val scheduleSuffix = if (targetSchedule != null) {
                    sharedDeps.appString(R.string.msg_cip_schedule_suffix, targetSchedule.nama)
                } else {
                    ""
                }
                val msg = if (biayaNominal > 0.0) {
                    sharedDeps.appString(R.string.msg_cip_saved_with_cost, FormatUtils.formatRupiah(biayaNominal), scheduleSuffix)
                } else {
                    sharedDeps.appString(R.string.msg_cip_saved, scheduleSuffix)
                }
                sharedDeps.showSnackbar(msg)
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_cip_save_failed))
            }
        }
    }
}
