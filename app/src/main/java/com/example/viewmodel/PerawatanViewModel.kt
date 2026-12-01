package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.entity.DepotProfile
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.util.CipCleaningMode
import com.example.util.CipDosageCalculator
import com.example.util.CipHousingSize
import com.example.util.LegacyStorageMigrator
import com.example.util.PerawatanEvaluation
import com.example.util.PerawatanScheduler
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneInternetSpec
import com.example.util.RoMembranePreset
import com.example.util.RoMembraneResult
import com.example.util.RoValidationFieldError
import com.example.util.SyncCollections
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

/**
 * ViewModel domain Perawatan Mesin RO, Kalkulator CIP, & Diagnosa Membran RO:
 * Mengisolasi seluruh state kalkulator dan perawatan sehingga perubahan input RO/CIP
 * tidak memicu rekomposisi pada layar Dashboard maupun Laporan.
 */
class PerawatanViewModel(
    application: Application,
    internal val sharedDeps: ToyaSharedDependencies = ToyaSharedDependencies(application)
) : AndroidViewModel(application) {

    private val repository get() = sharedDeps.repository

    init {
        sharedDeps.retain()
    }

    override fun onCleared() {
        super.onCleared()
        sharedDeps.release()
    }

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

    val perawatanOverviewState: StateFlow<PerawatanOverviewUiState> = combine(
        sharedDeps.depotProfile,
        allPerawatanEvaluations,
        allPerawatanLogs,
        pendingPerawatanSyncCount
    ) { profile, evaluations, logs, pendingCount ->
        PerawatanViewModelReducer.buildOverviewUiState(profile, evaluations, logs, pendingCount)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PerawatanOverviewUiState())

    /**
     * Snapshot TDS terbaru terisolasi untuk DashboardScreen agar perubahan statistik/biaya perawatan
     * lain tidak memicu rekomposisi layar Beranda.
     */
    val latestTdsPoint: StateFlow<TdsTrendPoint?> = perawatanOverviewState
        .map { it.healthSummary.latestTdsPoint }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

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

    val dashboardRoTdsInputs: StateFlow<Pair<String, String>> = _roMembraneUiState
        .map { it.tdsBakuInput to it.tdsJadiInput }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "" to "")

    private val _cipCalculatorUiState = MutableStateFlow(CipCalculatorUiState())
    val cipCalculatorUiState: StateFlow<CipCalculatorUiState> = _cipCalculatorUiState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val loadedRo = RoAndCipStateHelper.loadSavedRoMembraneState(roCalcPrefs)
            _roMembraneUiState.value = loadedRo
            _cipCalculatorUiState.value = RoAndCipStateHelper.buildInitialCipState(loadedRo)
        }
    }

    // --- Jadwal & Riwayat Perawatan CRUD ---

    fun addPerawatan(nama: String, intervalHari: Int, jadwalPertama: Long? = null) =
        PerawatanScheduleCrudDelegate.addPerawatan(sharedDeps, viewModelScope, nama, intervalHari, jadwalPertama)

    fun updatePerawatan(
        item: PerawatanItem,
        namaBaru: String,
        intervalHariBaru: Int,
        jadwalBerikutnyaBaru: Long? = null
    ) = PerawatanScheduleCrudDelegate.updatePerawatan(
        sharedDeps,
        viewModelScope,
        item,
        namaBaru,
        intervalHariBaru,
        jadwalBerikutnyaBaru
    )

    fun snoozePerawatan(item: PerawatanItem, snoozeDays: Int) {
        val newDue = PerawatanScheduler.calculateSnoozedDueDateMillis(
            currentDueMillis = item.jadwalBerikutnya,
            snoozeDays = snoozeDays
        )
        reschedulePerawatan(item = item, newDueMillis = newDue)
    }

    fun reschedulePerawatan(item: PerawatanItem, newDueMillis: Long) =
        PerawatanScheduleCrudDelegate.reschedulePerawatan(sharedDeps, viewModelScope, item, newDueMillis)

    fun restoreMissingDefaultPerawatan() =
        PerawatanScheduleCrudDelegate.restoreMissingDefaultPerawatan(sharedDeps, viewModelScope)

    fun completePerawatanBatch(
        items: List<PerawatanItem>,
        tanggalSelesai: Long,
        catatan: String
    ) = PerawatanScheduleCrudDelegate.completePerawatanBatch(
        sharedDeps,
        viewModelScope,
        items,
        tanggalSelesai,
        catatan
    )

    fun deletePerawatan(item: PerawatanItem) =
        PerawatanScheduleCrudDelegate.deletePerawatan(sharedDeps, viewModelScope, item)

    fun completePerawatan(
        item: PerawatanItem,
        tanggalSelesai: Long,
        biaya: Double,
        catatan: String
    ) = PerawatanScheduleCrudDelegate.completePerawatan(
        sharedDeps,
        viewModelScope,
        item,
        tanggalSelesai,
        biaya,
        catatan
    )

    fun updatePerawatanLog(
        log: PerawatanLog,
        tanggalSelesaiBaru: Long,
        biayaBaru: Double,
        catatanBaru: String
    ) = PerawatanScheduleCrudDelegate.updatePerawatanLog(
        sharedDeps,
        viewModelScope,
        log,
        tanggalSelesaiBaru,
        biayaBaru,
        catatanBaru
    )

    fun deletePerawatanLog(log: PerawatanLog) =
        PerawatanScheduleCrudDelegate.deletePerawatanLog(sharedDeps, viewModelScope, log)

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

    fun updateRoBrandQuery(brand: String) =
        PerawatanRoAndCipDelegate.updateRoBrandQuery(_roMembraneUiState, _cipCalculatorUiState, roCalcPrefs, brand)

    fun selectRoBrand(brand: String) =
        PerawatanRoAndCipDelegate.selectRoBrand(_roMembraneUiState, _cipCalculatorUiState, roCalcPrefs, brand)

    fun updateRoTypeQuery(type: String) =
        PerawatanRoAndCipDelegate.updateRoTypeQuery(_roMembraneUiState, _cipCalculatorUiState, roCalcPrefs, type)

    fun selectRoModelSpec(spec: RoMembraneInternetSpec) =
        PerawatanRoAndCipDelegate.selectRoModelSpec(_roMembraneUiState, _cipCalculatorUiState, roCalcPrefs, spec)

    fun selectRoCategory(category: RoMembraneCategory) =
        PerawatanRoAndCipDelegate.selectRoCategory(_roMembraneUiState, _cipCalculatorUiState, roCalcPrefs, category)

    fun resetRoGpdToActiveSpec() =
        PerawatanRoAndCipDelegate.resetRoGpdToActiveSpec(_roMembraneUiState, roCalcPrefs)

    fun saveCustomRoSpec(rawSpec: RoMembraneInternetSpec) =
        PerawatanRoAndCipDelegate.saveCustomRoSpec(sharedDeps, _roMembraneUiState, _cipCalculatorUiState, roCalcPrefs, rawSpec)

    fun deleteCustomRoSpec(specId: String) =
        PerawatanRoAndCipDelegate.deleteCustomRoSpec(_roMembraneUiState, _cipCalculatorUiState, roCalcPrefs, specId)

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
            RoAndCipStateHelper.persistRoMembraneConfig(roCalcPrefs, updated)
            PerawatanRoAndCipDelegate.syncCipFromRoMembraneConfig(
                cipCalculatorUiState = _cipCalculatorUiState,
                roMembraneUiState = _roMembraneUiState,
                category = updated.selectedCategory,
                activeSpec = updated.activeSpec,
                fallbackBrandModel = RoAndCipStateHelper.formatBrandTypeLabel(updated.brandQuery, updated.typeQuery)
            )
            updated
        }
    }

    fun toggleRoPreset(preset: RoMembranePreset) =
        PerawatanRoAndCipDelegate.toggleRoPreset(_roMembraneUiState, _cipCalculatorUiState, roCalcPrefs, preset)

    fun updateRoGpdPerUnit(value: String) =
        PerawatanRoAndCipDelegate.updateRoGpdPerUnit(_roMembraneUiState, roCalcPrefs, value)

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
        _roMembraneUiState.update { state ->
            PerawatanViewModelReducer.evaluateRoMembraneHealth(state, roCalcPrefs)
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

    fun saveRoMembraneCheckToHistory(
        namaPerawatan: String,
        statusLabel: String,
        diagnosisText: String,
        linkToSchedule: Boolean = true
    ) = PerawatanScheduleCrudDelegate.saveRoMembraneCheckToHistory(
        sharedDeps = sharedDeps,
        scope = viewModelScope,
        roMembraneUiState = _roMembraneUiState,
        linkedCekTdsSchedule = perawatanOverviewState.value.linkedCekTdsSchedule,
        namaPerawatan = namaPerawatan,
        statusLabel = statusLabel,
        diagnosisText = diagnosisText,
        linkToSchedule = linkToSchedule
    )

    fun recordQuickTdsFromDashboard(
        tdsBakuRaw: String,
        tdsJadiRaw: String,
        onSuccess: () -> Unit = {}
    ) = PerawatanScheduleCrudDelegate.recordQuickTdsFromDashboard(
        sharedDeps = sharedDeps,
        scope = viewModelScope,
        roMembraneUiState = _roMembraneUiState,
        roCalcPrefs = roCalcPrefs,
        linkedCekTdsSchedule = perawatanOverviewState.value.linkedCekTdsSchedule,
        tdsBakuRaw = tdsBakuRaw,
        tdsJadiRaw = tdsJadiRaw,
        onCalculateHealth = { calculateRoMembraneHealth() },
        onSuccess = onSuccess
    )

    // --- Kalkulator Dosis CIP (CipDosageCalculator) ---

    fun setRoMembraneSubTab(index: Int) {
        _roMembraneSubTab.value = index.coerceIn(0, 1)
    }

    fun openCipFromDiagnosis(result: RoMembraneResult) {
        val roState = _roMembraneUiState.value
        _cipCalculatorUiState.update { state ->
            PerawatanViewModelReducer.reduceOpenCipFromDiagnosis(state, roState, result)
        }
        _roMembraneSubTab.value = 1
    }

    fun selectCipMode(mode: CipCleaningMode) =
        PerawatanRoAndCipDelegate.selectCipMode(_cipCalculatorUiState, mode)

    fun selectCipHousing(housing: CipHousingSize) =
        PerawatanRoAndCipDelegate.selectCipHousing(_roMembraneUiState, _cipCalculatorUiState, roCalcPrefs, housing)

    @Suppress("UNUSED_PARAMETER")
    fun updateCipTubeCount(count: Int) =
        PerawatanRoAndCipDelegate.updateCipTubeCount(_roMembraneUiState, _cipCalculatorUiState, roCalcPrefs)

    fun updateCipWaterVolume(value: String) {
        _cipCalculatorUiState.update { state ->
            PerawatanViewModelReducer.reduceUpdateCipWaterVolume(state, value)
        }
    }

    fun applyCipSuggestedWaterVolume() =
        PerawatanRoAndCipDelegate.applyCipSuggestedWaterVolume(_cipCalculatorUiState)

    fun updateCipConcentration(value: String) {
        _cipCalculatorUiState.update { state ->
            RoAndCipStateHelper.evaluateAndApplyCipState(state.copy(concentrationInput = value))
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
            RoAndCipStateHelper.evaluateAndApplyCipState(state)
        }
    }

    fun resetCipCalculator() {
        _cipCalculatorUiState.update { state ->
            PerawatanViewModelReducer.reduceResetCipCalculator(state)
        }
    }

    fun saveCipDosageToHistory(
        namaPerawatan: String,
        modeShortLabel: String,
        housingLabel: String,
        linkToSchedule: Boolean = true
    ) = PerawatanScheduleCrudDelegate.saveCipDosageToHistory(
        sharedDeps = sharedDeps,
        scope = viewModelScope,
        cipCalculatorUiState = _cipCalculatorUiState,
        linkedMembranSchedule = perawatanOverviewState.value.linkedMembranSchedule,
        namaPerawatan = namaPerawatan,
        modeShortLabel = modeShortLabel,
        housingLabel = housingLabel,
        linkToSchedule = linkToSchedule
    )
}
