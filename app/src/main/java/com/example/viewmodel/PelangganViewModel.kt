package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.TransaksiDetail
import com.example.util.AppLogger
import com.example.util.CrmOrderPrediction
import com.example.util.CrmOrderStatus
import com.example.util.CustomerSpendStats
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.KasbonReconcileHelper
import com.example.util.LegacyStorageMigrator
import com.example.util.PelangganAuditHelper
import com.example.util.SearchField
import com.example.util.SearchMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

enum class KasbonSortOption {
    TERBANYAK,
    TERLAMA,
    TERBARU
}

typealias KasbonDiscrepancy = com.example.util.KasbonDiscrepancy

@Immutable
data class PelangganUiModel(
    val pelanggan: Pelanggan,
    val estimatedIntervalDays: Int?,
    val crmPrediction: CrmOrderPrediction = CrmOrderPrediction(
        status = CrmOrderStatus.INSUFFICIENT_DATA
    )
)

/**
 * ViewModel domain Pelanggan & CRM Kasbon:
 * Mengelola daftar pelanggan terfilter peran, pencarian & sortir, ranking volume,
 * deteksi pelanggan pasif, prediksi jadwal ritme pesanan, status kontak CRM,
 * serta pencatatan, pelunasan, dan rekonsiliasi kasbon.
 */
class PelangganViewModel(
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

    val allPelanggan: StateFlow<List<Pelanggan>> = sharedDeps.allPelanggan
    val pelangganKasbon: StateFlow<List<Pelanggan>> = sharedDeps.pelangganKasbon
    val allKasbonLogs: StateFlow<List<KasbonLog>> = sharedDeps.allKasbonLogs
    val allKasbonTransaksi: StateFlow<List<TransaksiDetail>> = sharedDeps.allKasbonTransaksi

    // --- Tab Pelanggan (0=Semua, 1=Kasbon, 2=Jadwal, 3=Pasif, 4=Ranking) ---
    private val _pelangganTab = MutableStateFlow(0)
    val pelangganTab: StateFlow<Int> = _pelangganTab.asStateFlow()
    fun setPelangganTab(tab: Int) {
        _pelangganTab.value = tab
    }

    val scopedPelanggan: StateFlow<List<Pelanggan>> = combine(
        sharedDeps.allPelanggan,
        sharedDeps.isKaryawan,
        sharedDeps.activeKaryawan
    ) { pelangganList, karyawan, kurir ->
        KaryawanScopeHelper.filterPelangganForRole(pelangganList, karyawan, kurir)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scopedPelangganTransaksi: StateFlow<List<TransaksiDetail>> = combine(
        sharedDeps.allTransaksi,
        sharedDeps.isKaryawan,
        sharedDeps.activeKaryawan,
        scopedPelanggan
    ) { transaksiList, karyawan, kurir, ownedPelanggan ->
        val ownedIds = ownedPelanggan.map { it.id }.toSet()
        KaryawanScopeHelper.filterCustomerHistoryForRole(transaksiList, karyawan, kurir, ownedIds)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scopedPelangganUiModels: StateFlow<List<PelangganUiModel>> = combine(
        scopedPelanggan,
        scopedPelangganTransaksi
    ) { pelangganList, transaksiList ->
        getPelangganUiModels(pelangganList, transaksiList)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scopedCustomerSpendStats: StateFlow<Map<Int, CustomerSpendStats>> = scopedPelangganTransaksi
        .map { transaksiList ->
            PelangganAuditHelper.buildCustomerSpendStats(transaksiList)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val scopedUnpaidKasbonMap: StateFlow<Map<Int, List<TransaksiDetail>>> = scopedPelangganTransaksi
        .map { transaksiList ->
            transaksiList
                .asSequence()
                .filter {
                    !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) &&
                        it.transaksi.status.equals("Kasbon", ignoreCase = true)
                }
                .mapNotNull { detail -> detail.transaksi.id_pelanggan?.let { pid -> pid to detail } }
                .groupBy({ it.first }, { it.second })
                .mapValues { (_, list) -> list.sortedByDescending { it.transaksi.tanggal } }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val kasbonDiscrepancies: StateFlow<List<KasbonDiscrepancy>> = combine(
        sharedDeps.allPelanggan,
        sharedDeps.allTransaksi,
        sharedDeps.allKasbonLogs
    ) { pelangganList, transaksiList, kasbonLogs ->
        KasbonReconcileHelper.detectDiscrepancies(pelangganList, transaksiList, kasbonLogs)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val crmReminderPrefs by lazy {
        LegacyStorageMigrator.getMigratedSharedPreferences(
            context = getApplication(),
            newPrefsName = "toya_crm_reminder_prefs",
            legacyPrefsName = "santoya_crm_reminder_prefs"
        )
    }

    private val _crmContactedTimestamps = MutableStateFlow<Map<Int, Long>>(emptyMap())
    val crmContactedTimestamps: StateFlow<Map<Int, Long>> = _crmContactedTimestamps.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val loadedCrm = loadCrmContactedTimestamps()
            if (loadedCrm.isNotEmpty()) {
                _crmContactedTimestamps.update { current ->
                    if (current.isEmpty()) loadedCrm else loadedCrm + current
                }
            }
        }
    }

    fun getKasbonLogsByPelanggan(pelangganId: Int): Flow<List<KasbonLog>> =
        repository.getKasbonLogsByPelanggan(pelangganId)

    fun addPelanggan(
        nama: String,
        alamat: String,
        noHp: String,
        initialKasbon: Double = 0.0,
        hargaKhusus: Double? = null,
        idKurirLangganan: Int? = null,
        onCreated: ((pelangganId: Int, effectiveHargaKhusus: Double?, effectiveKurirLangganan: Int?) -> Unit)? = null
    ) {
        if (nama.isBlank()) return
        val karyawanMode = sharedDeps.isUserKaryawan()
        val karyawanKurirId = if (karyawanMode) sharedDeps.resolveActiveKaryawanImmediate()?.id else null
        val effectiveKurirLangganan = karyawanKurirId ?: idKurirLangganan
        val effectiveHargaKhusus = if (karyawanMode) null else PelangganAuditHelper.normalizeSpecialPrice(hargaKhusus)
        val effectiveInitialKasbon = if (karyawanMode) 0.0 else initialKasbon.coerceAtLeast(0.0)
        sharedDeps.launchGuardedAction(viewModelScope, "Menambahkan pelanggan...") {
            val id = repository.insertPelanggan(
                Pelanggan(
                    nama = nama.trim(),
                    alamat = alamat.trim(),
                    no_hp = noHp.trim(),
                    sisa_kasbon = effectiveInitialKasbon,
                    harga_khusus = effectiveHargaKhusus,
                    id_kurir_langganan = effectiveKurirLangganan
                )
            )
            onCreated?.invoke(id.toInt(), effectiveHargaKhusus, effectiveKurirLangganan)
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_customer_added, nama.trim()))
        }
    }

    fun updatePelanggan(pelanggan: Pelanggan) {
        val karyawanMode = sharedDeps.isUserKaryawan()
        sharedDeps.launchGuardedAction(viewModelScope, "Memperbarui pelanggan...") {
            val persisted = repository.getPelangganById(pelanggan.id)
            if (karyawanMode && persisted != null && KaryawanScopeHelper.isSoftDeletedPelanggan(persisted)) {
                return@launchGuardedAction
            }
            val effectivePelanggan = if (karyawanMode && persisted != null) {
                persisted.copy(
                    nama = pelanggan.nama.trim().ifBlank { persisted.nama },
                    alamat = pelanggan.alamat.trim(),
                    no_hp = pelanggan.no_hp.trim(),
                    // firestore.rules melarang karyawan mengubah harga_khusus, kurirSyncId, maupun saldo kasbon
                    harga_khusus = PelangganAuditHelper.normalizeSpecialPrice(persisted.harga_khusus),
                    id_kurir_langganan = persisted.id_kurir_langganan,
                    sisa_kasbon = persisted.sisa_kasbon
                )
            } else {
                pelanggan.copy(
                    nama = pelanggan.nama.trim(),
                    alamat = pelanggan.alamat.trim(),
                    no_hp = pelanggan.no_hp.trim(),
                    harga_khusus = PelangganAuditHelper.normalizeSpecialPrice(pelanggan.harga_khusus)
                )
            }
            repository.updatePelanggan(effectivePelanggan)
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_customer_updated, effectivePelanggan.nama))
        }
    }

    /**
     * Memperbarui nomor HP pelanggan langsung dari pemilih kontak perangkat dengan mempertahankan
     * nama, alamat, harga khusus, saldo kasbon, dan penugasan kurir yang sudah ada.
     */
    fun updatePelangganNoHp(pelanggan: Pelanggan, rawPhone: String) {
        val normalized = PelangganAuditHelper.formatLocalPhoneNumber(rawPhone)
        if (normalized.isBlank()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_contact_phone_invalid))
            return
        }
        val latest = sharedDeps.allPelanggan.value.find { it.id == pelanggan.id } ?: pelanggan
        if (KaryawanScopeHelper.isSoftDeletedPelanggan(latest)) return
        val updated = latest.copy(no_hp = normalized)
        sharedDeps.launchGuardedAction(viewModelScope, "Menyimpan nomor HP...") {
            repository.updatePelanggan(updated)
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_customer_phone_added, updated.nama))
        }
    }

    fun deletePelanggan(pelanggan: Pelanggan) {
        sharedDeps.launchGuardedAction(viewModelScope, "Menghapus pelanggan...") {
            if (sharedDeps.isUserKaryawan()) {
                val karyawanName = sharedDeps.resolveActiveKaryawanImmediate()?.nama ?: "Karyawan"
                val ok = repository.softDeletePelangganByKaryawan(pelanggan, karyawanName)
                if (ok) {
                    sharedDeps.showSnackbar(
                        sharedDeps.appString(R.string.msg_customer_deleted_staff, pelanggan.nama, karyawanName)
                    )
                } else {
                    sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_customer_has_kasbon))
                }
            } else {
                val ok = repository.deletePelanggan(pelanggan)
                if (ok) {
                    sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_customer_deleted, pelanggan.nama))
                } else {
                    sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_customer_has_kasbon))
                }
            }
        }
    }

    fun restorePelanggan(pelanggan: Pelanggan) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_customer_restore))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Memulihkan pelanggan...") {
            repository.restorePelanggan(pelanggan)
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_customer_restored, pelanggan.nama))
        }
    }

    fun permanentDeletePelanggan(pelanggan: Pelanggan) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_delete_perm))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Menghapus pelanggan permanen...") {
            repository.permanentlyDeletePelanggan(pelanggan)
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_customer_deleted_perm, pelanggan.nama))
        }
    }

    /**
     * Menyimpan pelunasan atau cicilan kasbon pelanggan dengan pencatatan nominal efektif
     * maksimal sebesar sisa kasbon dan menampilkan informasi kembalian bila berlebih.
     */
    fun bayarKasbon(pelangganId: Int, nominalBayar: Double, metodeBayar: String = "Cash") {
        if (nominalBayar <= 0) return
        sharedDeps.launchGuardedAction(viewModelScope, "Menyimpan pembayaran kasbon...") {
            val actualBreakdown = repository.bayarKasbonPelanggan(pelangganId, nominalBayar, metodeBayar)
            if (actualBreakdown != null && actualBreakdown.effectivePaid > 0.0) {
                val paidLabel = FormatUtils.formatRupiah(actualBreakdown.effectivePaid)
                val metodeLabel = FormatUtils.formatMetodeBayarLabel(metodeBayar)
                val msg = if (actualBreakdown.kembalian > 0.0) {
                    sharedDeps.appString(
                        R.string.msg_kasbon_paid_with_change,
                        paidLabel,
                        metodeLabel,
                        FormatUtils.formatRupiah(actualBreakdown.kembalian)
                    )
                } else {
                    sharedDeps.appString(R.string.msg_kasbon_paid, paidLabel, metodeLabel)
                }
                sharedDeps.showSnackbar(msg)
            }
        }
    }

    fun reconcileKasbonDiscrepancies(onFinished: ((Int) -> Unit)? = null) {
        sharedDeps.launchGuardedAction(viewModelScope, "Merapikan nota kasbon...") {
            val count = repository.reconcileKasbonDiscrepancies()
            if (count > 0) {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_kasbon_reconciled, count))
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_kasbon_already_synced))
            }
            onFinished?.invoke(count)
        }
    }

    /**
     * O(P + T) indexed customer UI model computation (replaces O(P * T) nested loops).
     */
    fun getPelangganUiModels(
        pelangganList: List<Pelanggan>,
        transaksiList: List<TransaksiDetail>
    ): List<PelangganUiModel> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val txByCustomer = HashMap<Int, MutableList<TransaksiDetail>>(pelangganList.size.coerceAtLeast(16))
        for (detail in transaksiList) {
            if (!KaryawanScopeHelper.isDeletedTransaksi(detail.transaksi)) {
                val cid = detail.transaksi.id_pelanggan ?: continue
                txByCustomer.getOrPut(cid) { ArrayList() }.add(detail)
            }
        }

        return pelangganList.map { p ->
            val customerTxs = txByCustomer[p.id] ?: emptyList()
            val effectiveKasbon = KasbonReconcileHelper.resolveEffectiveCustomerKasbon(p, customerTxs)
            val syncedPelanggan = if (abs(effectiveKasbon - p.sisa_kasbon) > KasbonReconcileHelper.KASBON_EPSILON) {
                p.copy(sisa_kasbon = effectiveKasbon)
            } else {
                p
            }
            val prediction = FormatUtils.calculateCrmPredictionForCustomer(
                customerTransaksiList = customerTxs,
                today = today,
                zone = zone
            )
            PelangganUiModel(
                pelanggan = syncedPelanggan,
                estimatedIntervalDays = prediction.averageIntervalDays,
                crmPrediction = prediction
            )
        }
    }

    /**
     * Menyaring dan mengurutkan daftar [PelangganUiModel] berdasarkan relevansi kata kunci [query].
     */
    fun getFilteredPelangganUiModels(
        query: String,
        list: List<PelangganUiModel>,
        kurirList: List<Kurir> = emptyList()
    ): List<PelangganUiModel> {
        if (query.isBlank()) return list
        val kurirById = if (kurirList.isEmpty()) emptyMap() else kurirList.associate { it.id to it.nama }
        return SearchMatcher.rankAndFilter(list, query) { item ->
            val p = item.pelanggan
            val cleanAlamat = KaryawanScopeHelper.cleanPelangganAlamat(p.alamat)
            val deletedBy = KaryawanScopeHelper.extractDeletedByPelanggan(p).orEmpty()
            val kurirName = p.id_kurir_langganan?.let { kurirById[it] }.orEmpty()
            listOf(
                SearchField(p.nama, weight = 24, isPrimaryName = true),
                SearchField(cleanAlamat, weight = 10),
                SearchField(p.no_hp, weight = 14, isPhone = true),
                SearchField(kurirName, weight = 6),
                SearchField(deletedBy, weight = 5)
            )
        }
    }

    /**
     * Menyaring dan mengurutkan daftar pelanggan untuk dropdown pemilih di layar Transaksi.
     */
    fun getFilteredPelangganForPicker(
        query: String,
        pelangganList: List<Pelanggan>,
        kurirList: List<Kurir> = emptyList()
    ): List<Pelanggan> {
        val sortedBase = pelangganList.sortedBy { it.nama.lowercase() }
        if (query.isBlank()) return sortedBase
        val kurirById = if (kurirList.isEmpty()) emptyMap() else kurirList.associate { it.id to it.nama }
        return SearchMatcher.rankAndFilter(sortedBase, query) { p ->
            val cleanAlamat = KaryawanScopeHelper.cleanPelangganAlamat(p.alamat)
            val kurirName = p.id_kurir_langganan?.let { kurirById[it] }.orEmpty()
            listOf(
                SearchField(p.nama, weight = 24, isPrimaryName = true),
                SearchField(cleanAlamat, weight = 10),
                SearchField(p.no_hp, weight = 14, isPhone = true),
                SearchField(kurirName, weight = 6)
            )
        }
    }

    /**
     * Menyaring dan mengurutkan daftar pelanggan kasbon sesuai [sortOption] dan relevansi [query].
     */
    fun getSortedKasbonPelanggan(
        pelangganList: List<Pelanggan>,
        sortOption: KasbonSortOption,
        query: String,
        transaksiList: List<TransaksiDetail>
    ): List<Pelanggan> {
        val txByCustomer = HashMap<Int, MutableList<TransaksiDetail>>(pelangganList.size.coerceAtLeast(16))
        for (detail in transaksiList) {
            if (!KaryawanScopeHelper.isDeletedTransaksi(detail.transaksi)) {
                val cid = detail.transaksi.id_pelanggan ?: continue
                txByCustomer.getOrPut(cid) { ArrayList() }.add(detail)
            }
        }
        val activeKasbon = pelangganList.mapNotNull { p ->
            if (KaryawanScopeHelper.isSoftDeletedPelanggan(p)) return@mapNotNull null
            val effectiveKasbon = KasbonReconcileHelper.resolveEffectiveCustomerKasbon(
                pelanggan = p,
                customerTransactions = txByCustomer[p.id].orEmpty()
            )
            if (effectiveKasbon <= KasbonReconcileHelper.KASBON_EPSILON) return@mapNotNull null
            if (abs(effectiveKasbon - p.sisa_kasbon) > KasbonReconcileHelper.KASBON_EPSILON) {
                p.copy(sisa_kasbon = effectiveKasbon)
            } else {
                p
            }
        }

        val baseSorted = if (sortOption == KasbonSortOption.TERBANYAK) {
            activeKasbon.sortedByDescending { it.sisa_kasbon }
        } else {
            val minDateByCust = HashMap<Int, Long>()
            val maxDateByCust = HashMap<Int, Long>()
            for (detail in transaksiList) {
                val tx = detail.transaksi
                if (!KaryawanScopeHelper.isDeletedTransaksi(tx) && tx.status.equals("Kasbon", ignoreCase = true)) {
                    val cid = tx.id_pelanggan ?: continue
                    val currentMin = minDateByCust[cid]
                    if (currentMin == null || tx.tanggal < currentMin) {
                        minDateByCust[cid] = tx.tanggal
                    }
                    val currentMax = maxDateByCust[cid]
                    if (currentMax == null || tx.tanggal > currentMax) {
                        maxDateByCust[cid] = tx.tanggal
                    }
                }
            }
            when (sortOption) {
                KasbonSortOption.TERBANYAK -> activeKasbon.sortedByDescending { it.sisa_kasbon }
                KasbonSortOption.TERLAMA -> activeKasbon.sortedBy { p -> minDateByCust[p.id] ?: Long.MAX_VALUE }
                KasbonSortOption.TERBARU -> activeKasbon.sortedByDescending { p -> maxDateByCust[p.id] ?: 0L }
            }
        }

        if (query.isBlank()) return baseSorted

        return SearchMatcher.rankAndFilter(baseSorted, query) { p ->
            val cleanAlamat = KaryawanScopeHelper.cleanPelangganAlamat(p.alamat)
            val nominalFormatted = FormatUtils.formatRupiah(p.sisa_kasbon)
            val nominalRaw = p.sisa_kasbon.toLong().toString()
            listOf(
                SearchField(p.nama, weight = 24, isPrimaryName = true),
                SearchField(cleanAlamat, weight = 10),
                SearchField(p.no_hp, weight = 14, isPhone = true),
                SearchField(nominalFormatted, weight = 8),
                SearchField(nominalRaw, weight = 8)
            )
        }
    }

    fun getTopRankingPelanggan(
        pelangganList: List<Pelanggan>,
        transaksiList: List<TransaksiDetail>
    ): List<Pair<Pelanggan, Int>> {
        val activeTx = transaksiList.filter {
            !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) && it.transaksi.jumlah > 0
        }
        val stats = activeTx.groupBy { it.transaksi.id_pelanggan }.mapValues { (_, txs) ->
            txs.sumOf { it.transaksi.jumlah }
        }
        return pelangganList
            .filter { !KaryawanScopeHelper.isSoftDeletedPelanggan(it) }
            .map { p -> Pair(p, stats[p.id] ?: 0) }
            .sortedByDescending { it.second }
    }

    fun getPasifPelanggan(
        pelangganList: List<Pelanggan>,
        transaksiList: List<TransaksiDetail>,
        minDays: Long
    ): List<Pair<Pelanggan, Long>> {
        val activeTx = transaksiList.filter {
            !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) && it.transaksi.jumlah > 0
        }
        val lastTxMap = activeTx.groupBy { it.transaksi.id_pelanggan }.mapValues { (_, txs) ->
            txs.maxOf { it.transaksi.tanggal }
        }
        return pelangganList
            .filter { !KaryawanScopeHelper.isSoftDeletedPelanggan(it) }
            .mapNotNull { p ->
                val lastDate = lastTxMap[p.id]
                val days = if (lastDate != null) FormatUtils.daysSince(lastDate) else 999L
                if (days >= minDays) Pair(p, days) else null
            }.sortedByDescending { it.second }
    }

    /**
     * Menandai pelanggan sebagai sudah dihubungi pada perangkat ini dengan timestamp terkini.
     */
    fun markCrmCustomerContacted(pelangganId: Int, contactedAtMillis: Long = System.currentTimeMillis()) {
        val updated = _crmContactedTimestamps.value.toMutableMap()
        updated[pelangganId] = contactedAtMillis
        val pruned = pruneOldCrmContactedEntries(updated, contactedAtMillis)
        _crmContactedTimestamps.value = pruned
        saveCrmContactedTimestamps(pruned)
    }

    /**
     * Menghapus penanda sudah dihubungi untuk [pelangganId] agar kembali masuk daftar tindak lanjut.
     */
    fun clearCrmCustomerContacted(pelangganId: Int) {
        val updated = _crmContactedTimestamps.value.toMutableMap()
        if (updated.remove(pelangganId) != null) {
            _crmContactedTimestamps.value = updated
            saveCrmContactedTimestamps(updated)
        }
    }

    private fun pruneOldCrmContactedEntries(
        raw: Map<Int, Long>,
        nowMillis: Long = System.currentTimeMillis()
    ): Map<Int, Long> {
        val retentionMillis = 7L * 86_400_000L
        return raw.filterValues { ts -> ts > 0L && (nowMillis - ts) <= retentionMillis }
    }

    private fun loadCrmContactedTimestamps(): Map<Int, Long> {
        return try {
            val raw = crmReminderPrefs.getString("contacted_map_json", null).orEmpty()
            if (raw.isBlank()) return emptyMap()
            val json = JSONObject(raw)
            val result = HashMap<Int, Long>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val id = key.toIntOrNull() ?: continue
                val ts = json.optLong(key, 0L)
                if (ts > 0L) result[id] = ts
            }
            pruneOldCrmContactedEntries(result)
        } catch (e: Exception) {
            AppLogger.w("PelangganViewModel", "Gagal memuat riwayat follow-up CRM lokal: ${e.message}")
            emptyMap()
        }
    }

    private fun saveCrmContactedTimestamps(map: Map<Int, Long>) {
        try {
            val json = JSONObject()
            map.forEach { (id, ts) ->
                json.put(id.toString(), ts)
            }
            crmReminderPrefs.edit().putString("contacted_map_json", json.toString()).apply()
        } catch (e: Exception) {
            AppLogger.w("PelangganViewModel", "Gagal menyimpan riwayat follow-up CRM lokal: ${e.message}")
        }
    }
}
