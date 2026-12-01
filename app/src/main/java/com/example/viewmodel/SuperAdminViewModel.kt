package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.FirestoreQuotaCalculator
import com.example.data.repository.SuperAdminActivityFilter
import com.example.data.repository.SuperAdminAggregator
import com.example.data.repository.SuperAdminDepotItem
import com.example.data.repository.SuperAdminDepotQuotaSummary
import com.example.data.repository.SuperAdminDepotSortOption
import com.example.data.repository.SuperAdminGlobalQuotaSummary
import com.example.data.repository.SuperAdminOverview
import com.example.data.repository.SuperAdminRepository
import com.example.data.repository.SuperAdminRoleFilter
import com.example.data.repository.SuperAdminUserItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class SuperAdminDepotDetailState(
    val depot: SuperAdminDepotItem? = null,
    val isLoadingStats: Boolean = false,
    val quotaSummary: SuperAdminDepotQuotaSummary? = null,
    val errorMessage: String? = null
)

@Immutable
data class SuperAdminUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val overview: SuperAdminOverview? = null,
    val selectedTabIndex: Int = 0, // 0 = Ringkasan, 1 = Depot, 2 = Pengguna
    val searchQuery: String = "",
    val activityFilter: SuperAdminActivityFilter = SuperAdminActivityFilter.ALL,
    val depotSortOption: SuperAdminDepotSortOption = SuperAdminDepotSortOption.LAST_ACTIVE,
    val roleFilter: SuperAdminRoleFilter = SuperAdminRoleFilter.ALL,
    val filteredDepots: List<SuperAdminDepotItem> = emptyList(),
    val filteredUsers: List<SuperAdminUserItem> = emptyList(),
    val depotQuotaMap: Map<String, SuperAdminDepotQuotaSummary> = emptyMap(),
    val loadingQuotaDepotIds: Set<String> = emptySet(),
    val globalQuota: SuperAdminGlobalQuotaSummary = SuperAdminGlobalQuotaSummary(),
    val topQuotaDepots: List<Pair<SuperAdminDepotItem, SuperAdminDepotQuotaSummary>> = emptyList(),
    val isScanningAllQuotas: Boolean = false,
    val scanProgressDone: Int = 0,
    val scanProgressTotal: Int = 0,
    val sessionEstimatedReads: Long = 0L
)

class SuperAdminViewModel(
    application: Application,
    private val repository: SuperAdminRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        repository = SuperAdminRepository(application)
    )

    private val _uiState = MutableStateFlow(SuperAdminUiState())
    val uiState: StateFlow<SuperAdminUiState> = _uiState.asStateFlow()

    private val _detailState = MutableStateFlow(SuperAdminDepotDetailState())
    val detailState: StateFlow<SuperAdminDepotDetailState> = _detailState.asStateFlow()

    private var refreshJob: Job? = null
    private var scanJob: Job? = null
    private var detailJob: Job? = null

    init {
        refresh(isManual = false)
    }

    fun refresh(isManual: Boolean = true) {
        refreshJob?.cancel()
        scanJob?.cancel()
        refreshJob = viewModelScope.launch {
            val hasData = _uiState.value.overview != null
            _uiState.update { state ->
                state.copy(
                    isLoading = !hasData,
                    isRefreshing = hasData || isManual,
                    isScanningAllQuotas = false,
                    errorMessage = null
                )
            }
            val result = repository.fetchOverview()
            result.fold(
                onSuccess = { overview ->
                    val preservedMap = if (isManual) emptyMap() else _uiState.value.depotQuotaMap
                    _uiState.update { state ->
                        val nextSessionReads = state.sessionEstimatedReads + overview.overviewReadsConsumed
                        rebuildDerivedLists(
                            state.copy(
                                isLoading = false,
                                isRefreshing = false,
                                errorMessage = null,
                                overview = overview,
                                depotQuotaMap = preservedMap,
                                loadingQuotaDepotIds = emptySet(),
                                sessionEstimatedReads = nextSessionReads
                            )
                        )
                    }
                    // Otomatis pindai kuota ringan untuk maks. 12 depot paling aktif agar dashboard langsung informatif
                    val initialBatch = overview.depots.take(AUTO_SCAN_LIMIT)
                    if (initialBatch.isNotEmpty()) {
                        scanDepotQuotas(initialBatch, forceRescan = isManual)
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = error.localizedMessage ?: error.message ?: "Error"
                        )
                    }
                }
            )
        }
    }

    fun scanAllDepotQuotas(forceRescan: Boolean = false) {
        val depots = _uiState.value.overview?.depots.orEmpty()
        if (depots.isEmpty()) return
        scanDepotQuotas(depots, forceRescan = forceRescan)
    }

    private fun scanDepotQuotas(
        targetDepots: List<SuperAdminDepotItem>,
        forceRescan: Boolean
    ) {
        scanJob?.cancel()
        val existingMap = if (forceRescan) emptyMap() else _uiState.value.depotQuotaMap
        val toScan = targetDepots.filter { forceRescan || !existingMap.containsKey(it.depotId) }
        if (toScan.isEmpty()) return

        scanJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    isScanningAllQuotas = true,
                    scanProgressDone = 0,
                    scanProgressTotal = toScan.size
                )
            }

            var completed = 0
            toScan.chunked(QUOTA_SCAN_CONCURRENCY).forEach { chunk ->
                val chunkIds = chunk.map { it.depotId }.toSet()
                _uiState.update { it.copy(loadingQuotaDepotIds = it.loadingQuotaDepotIds + chunkIds) }

                val chunkResults = coroutineScope {
                    chunk.map { depot ->
                        async {
                            val now = System.currentTimeMillis()
                            val res = repository.fetchDepotUsageStats(depot.depotId)
                            depot to res.getOrNull()?.let { stats ->
                                FirestoreQuotaCalculator.calculateDepotQuota(depot, stats, now)
                            }
                        }
                    }.awaitAll()
                }

                completed += chunk.size
                _uiState.update { state ->
                    val nextMap = state.depotQuotaMap.toMutableMap()
                    var addedReads = 0L
                    chunkResults.forEach { (depot, summary) ->
                        if (summary != null) {
                            nextMap[depot.depotId] = summary
                            addedReads += summary.stats.countQueryReadsConsumed
                        }
                    }
                    rebuildDerivedLists(
                        state.copy(
                            depotQuotaMap = nextMap,
                            loadingQuotaDepotIds = state.loadingQuotaDepotIds - chunkIds,
                            scanProgressDone = completed,
                            sessionEstimatedReads = state.sessionEstimatedReads + addedReads
                        )
                    )
                }
            }

            _uiState.update { it.copy(isScanningAllQuotas = false) }
        }
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTabIndex = index.coerceIn(0, 2)) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { state ->
            rebuildDerivedLists(state.copy(searchQuery = query))
        }
    }

    fun selectActivityFilter(filter: SuperAdminActivityFilter) {
        _uiState.update { state ->
            rebuildDerivedLists(state.copy(activityFilter = filter))
        }
    }

    fun selectDepotSortOption(option: SuperAdminDepotSortOption) {
        _uiState.update { state ->
            rebuildDerivedLists(state.copy(depotSortOption = option))
        }
    }

    fun selectRoleFilter(filter: SuperAdminRoleFilter) {
        _uiState.update { state ->
            rebuildDerivedLists(state.copy(roleFilter = filter))
        }
    }

    fun openDepotDetail(depot: SuperAdminDepotItem) {
        val cached = _uiState.value.depotQuotaMap[depot.depotId]
        if (cached != null) {
            detailJob?.cancel()
            _detailState.value = SuperAdminDepotDetailState(
                depot = depot,
                isLoadingStats = false,
                quotaSummary = cached,
                errorMessage = null
            )
            return
        }
        loadSingleDepotQuota(depot)
    }

    fun retryDepotUsageStats() {
        val depot = _detailState.value.depot ?: return
        loadSingleDepotQuota(depot)
    }

    fun dismissDepotDetail() {
        detailJob?.cancel()
        _detailState.value = SuperAdminDepotDetailState()
    }

    private fun loadSingleDepotQuota(depot: SuperAdminDepotItem) {
        detailJob?.cancel()
        _detailState.value = SuperAdminDepotDetailState(
            depot = depot,
            isLoadingStats = true,
            quotaSummary = null,
            errorMessage = null
        )
        _uiState.update { it.copy(loadingQuotaDepotIds = it.loadingQuotaDepotIds + depot.depotId) }

        detailJob = viewModelScope.launch {
            val result = repository.fetchDepotUsageStats(depot.depotId)
            result.fold(
                onSuccess = { stats ->
                    val summary = FirestoreQuotaCalculator.calculateDepotQuota(
                        depot = depot,
                        stats = stats,
                        nowMillis = System.currentTimeMillis()
                    )
                    _uiState.update { state ->
                        val nextMap = state.depotQuotaMap + (depot.depotId to summary)
                        rebuildDerivedLists(
                            state.copy(
                                depotQuotaMap = nextMap,
                                loadingQuotaDepotIds = state.loadingQuotaDepotIds - depot.depotId,
                                sessionEstimatedReads = state.sessionEstimatedReads + stats.countQueryReadsConsumed
                            )
                        )
                    }
                    _detailState.update { current ->
                        if (current.depot?.depotId == depot.depotId) {
                            current.copy(isLoadingStats = false, quotaSummary = summary, errorMessage = null)
                        } else current
                    }
                },
                onFailure = { error ->
                    _uiState.update { it.copy(loadingQuotaDepotIds = it.loadingQuotaDepotIds - depot.depotId) }
                    _detailState.update { current ->
                        if (current.depot?.depotId == depot.depotId) {
                            current.copy(
                                isLoadingStats = false,
                                errorMessage = error.localizedMessage ?: error.message ?: "Error"
                            )
                        } else current
                    }
                }
            )
        }
    }

    private fun rebuildDerivedLists(state: SuperAdminUiState): SuperAdminUiState {
        val overview = state.overview ?: return state
        val filteredDepots = SuperAdminAggregator.filterAndSortDepots(
            depots = overview.depots,
            query = state.searchQuery,
            activityFilter = state.activityFilter,
            sortOption = state.depotSortOption,
            quotaMap = state.depotQuotaMap
        )
        val filteredUsers = SuperAdminAggregator.filterUsers(
            users = overview.users,
            query = state.searchQuery,
            activityFilter = state.activityFilter,
            roleFilter = state.roleFilter
        )
        val depotById = overview.depots.associateBy { it.depotId }
        val topQuota = state.depotQuotaMap.values
            .sortedByDescending { it.estimatedStorageBytes }
            .mapNotNull { q -> depotById[q.depotId]?.let { it to q } }
            .take(5)

        val globalQuota = FirestoreQuotaCalculator.aggregateGlobalQuota(
            quotas = state.depotQuotaMap.values,
            totalDepots = overview.totalDepots
        )

        return state.copy(
            filteredDepots = filteredDepots,
            filteredUsers = filteredUsers,
            globalQuota = globalQuota,
            topQuotaDepots = topQuota
        )
    }

    fun buildDepotSummaryText(
        depot: SuperAdminDepotItem,
        quota: SuperAdminDepotQuotaSummary?
    ): String {
        val formatter = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.forLanguageTag("id-ID"))
        val registered = depot.registeredAtMillis?.let { formatter.format(Date(it)) } ?: "-"
        val lastActive = depot.lastActiveAtMillis?.let { formatter.format(Date(it)) } ?: "-"
        return buildString {
            appendLine("TOYA Super Admin - Ringkasan & Kuota Depot")
            appendLine("Depot: ${depot.depotName.ifBlank { "-" }} (${depot.depotId})")
            appendLine("Owner: ${depot.ownerName.ifBlank { "-" }}")
            appendLine("Email: ${depot.ownerEmail.ifBlank { "-" }}")
            if (depot.phoneNumber.isNotBlank()) appendLine("HP/WA: ${depot.phoneNumber}")
            if (depot.address.isNotBlank()) appendLine("Alamat: ${depot.address}")
            appendLine("Paket: ${depot.subscriptionTier} | Versi: ${depot.appVersion.ifBlank { "-" }}")
            appendLine("Staff Aktif: ${depot.activeStaffCount}")
            appendLine("Terdaftar: $registered | Aktif Terakhir: $lastActive")
            if (quota != null) {
                val s = quota.stats
                appendLine(
                    "Kuota Firestore: ${quota.totalDocuments} dok | " +
                        "Est. Storage ${FirestoreQuotaCalculator.formatBytes(quota.estimatedStorageBytes)} " +
                        "(${FirestoreQuotaCalculator.formatSparkPercent(quota.storagePercentOfSpark)} Spark 1 GiB) | " +
                        "Est. ${quota.estimatedDailyReads} read/hr & ${quota.estimatedDailyWrites} write/hr [${quota.quotaLevel.name}]"
                )
                appendLine(
                    "Koleksi: ${s.transaksiCount} transaksi, ${s.pelangganCount} pelanggan, " +
                        "${s.produkCount} produk, ${s.kurirCount} kurir, ${s.kasbonLogCount} kasbon, " +
                        "${s.pengeluaranCount} pengeluaran, ${s.perawatanJadwalCount} jadwal RO, ${s.perawatanLogCount} log RO"
                )
            }
        }.trim()
    }

    companion object {
        private const val AUTO_SCAN_LIMIT = 12
        private const val QUOTA_SCAN_CONCURRENCY = 4
    }
}
