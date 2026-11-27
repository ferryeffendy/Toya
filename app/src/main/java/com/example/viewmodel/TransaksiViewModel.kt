package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.Kurir
import com.example.data.entity.Produk
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.data.repository.AppPreferencesState
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.SyncCollections
import com.example.util.TorenWaterCalculator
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

/**
 * ViewModel domain Transaksi & Kasir POS:
 * Mengisolasi seluruh StateFlow formulir kasir, penyimpanan/ubah/hapus transaksi,
 * riwayat berpaginasi (Paging3), status antrean sinkronisasi transaksi, dan dialog struk.
 */
class TransaksiViewModel(
    application: Application,
    internal val sharedDeps: ToyaSharedDependencies = ToyaSharedDependencies(application)
) : AndroidViewModel(application) {

    private val db get() = sharedDeps.db
    private val repository get() = sharedDeps.repository
    private val syncEngine get() = sharedDeps.syncEngine

    val allProduk: StateFlow<List<Produk>> = sharedDeps.allProduk
    val allKurir: StateFlow<List<Kurir>> = sharedDeps.allKurir
    val allTransaksi: StateFlow<List<TransaksiDetail>> = sharedDeps.allTransaksi
    val depotProfile: StateFlow<DepotProfile> = sharedDeps.depotProfile
    val appPreferences: StateFlow<AppPreferencesState> = sharedDeps.appPreferences
    val isBusyAction: StateFlow<Boolean> = sharedDeps.isBusyAction
    val isKaryawan: StateFlow<Boolean> = sharedDeps.isKaryawan
    val activeKaryawan: StateFlow<Kurir?> = sharedDeps.activeKaryawan

    val receiptDialog: StateFlow<ActiveReceiptDialog?> = sharedDeps.receiptDialog

    fun showReceiptDialog(dialog: ActiveReceiptDialog) = sharedDeps.showReceiptDialog(dialog)
    fun dismissReceiptDialog() = sharedDeps.dismissReceiptDialog()

    // --- Tab Transaksi (0 = Catat Nota, 1 = Riwayat) ---
    private val _transaksiTab = MutableStateFlow(0)
    val transaksiTab: StateFlow<Int> = _transaksiTab.asStateFlow()
    fun setTransaksiTab(tab: Int) {
        _transaksiTab.value = tab
    }

    // --- Stream Transaksi Terfilter Role & Paging3 ---
    val scopedTransaksi: StateFlow<List<TransaksiDetail>> = combine(
        sharedDeps.allTransaksi,
        sharedDeps.isKaryawan,
        sharedDeps.activeKaryawan
    ) { transaksiList, karyawan, kurir ->
        KaryawanScopeHelper.filterTransaksiForRole(transaksiList, karyawan, kurir)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingTransaksiSyncIds: StateFlow<Set<String>> = sharedDeps.allPendingSyncItems
        .map { items ->
            items.asSequence()
                .filter { it.collectionName == SyncCollections.TRANSAKSI }
                .map { it.syncId }
                .toSet()
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    @OptIn(ExperimentalCoroutinesApi::class)
    val transaksiPagingFlow: Flow<PagingData<Transaksi>> = combine(
        sharedDeps.isKaryawan,
        sharedDeps.activeKaryawan
    ) { karyawan, kurir ->
        karyawan to kurir?.id
    }.distinctUntilChanged().flatMapLatest { (karyawan, kurirId) ->
        if (karyawan && kurirId == null) {
            flowOf(PagingData.empty())
        } else {
            Pager(
                config = PagingConfig(pageSize = 30, prefetchDistance = 10, enablePlaceholders = false),
                pagingSourceFactory = {
                    if (karyawan && kurirId != null) {
                        db.transaksiDao().getActiveTransaksiByKurirPaged(kurirId)
                    } else {
                        db.transaksiDao().getActiveTransaksiPaged()
                    }
                }
            ).flow
        }
    }.cachedIn(viewModelScope)

    // --- Isolated POS Form States (never observed by Dashboard or Laporan) ---
    private val _txTanggal = MutableStateFlow(System.currentTimeMillis())
    val txTanggal: StateFlow<Long> = _txTanggal.asStateFlow()

    private val _txPelangganId = MutableStateFlow<Int?>(null)
    val txPelangganId: StateFlow<Int?> = _txPelangganId.asStateFlow()

    private val _txProdukId = MutableStateFlow<Int?>(null)
    val txProdukId: StateFlow<Int?> = _txProdukId.asStateFlow()

    private val _txKurirId = MutableStateFlow<Int?>(null)
    val txKurirId: StateFlow<Int?> = _txKurirId.asStateFlow()

    private val _txJumlah = MutableStateFlow(1)
    val txJumlah: StateFlow<Int> = _txJumlah.asStateFlow()

    private val _txHargaSatuan = MutableStateFlow(6000.0)
    val txHargaSatuan: StateFlow<Double> = _txHargaSatuan.asStateFlow()

    private val _txMetodeBayar = MutableStateFlow(AppPreferencesState.DEFAULT_PAYMENT_CASH)
    val txMetodeBayar: StateFlow<String> = _txMetodeBayar.asStateFlow()

    private val _txStatus = MutableStateFlow("Lunas")
    val txStatus: StateFlow<String> = _txStatus.asStateFlow()

    private val _txUangMuka = MutableStateFlow(0L)
    val txUangMuka: StateFlow<Long> = _txUangMuka.asStateFlow()

    private val _txWaterType = MutableStateFlow(Transaksi.WATER_TYPE_RO)
    val txWaterType: StateFlow<String> = _txWaterType.asStateFlow()

    init {
        viewModelScope.launch {
            sharedDeps.deletedProdukIds.collect { deletedId ->
                if (_txProdukId.value == deletedId) {
                    _txProdukId.value = null
                }
            }
        }
    }

    fun setTxWaterType(type: String) {
        _txWaterType.value = if (type == Transaksi.WATER_TYPE_MINERAL) {
            Transaksi.WATER_TYPE_MINERAL
        } else {
            Transaksi.WATER_TYPE_RO
        }
    }

    fun setTxTanggal(time: Long) {
        _txTanggal.value = time
    }

    fun setTxPelangganId(id: Int?) {
        _txPelangganId.value = id
        val selectedProd = sharedDeps.allProduk.value.find { it.id == _txProdukId.value }
            ?: sharedDeps.allProduk.value.firstOrNull()
        val defaultPrice = selectedProd?.harga ?: 6000.0
        val karyawanKurirId = if (sharedDeps.isUserKaryawan()) {
            sharedDeps.resolveActiveKaryawanImmediate()?.id
        } else {
            null
        }
        if (id != null) {
            val cust = sharedDeps.allPelanggan.value.find { it.id == id }
            if (cust != null) {
                _txHargaSatuan.value = KaryawanScopeHelper.resolveAuthoritativeUnitPrice(
                    pelanggan = cust,
                    produk = selectedProd,
                    fallbackPrice = defaultPrice
                )
                _txKurirId.value = karyawanKurirId ?: cust.id_kurir_langganan
            }
        } else {
            _txHargaSatuan.value = defaultPrice
            _txKurirId.value = karyawanKurirId
        }
    }

    fun onPelangganSelected(id: Int?) = setTxPelangganId(id)

    /**
     * Menerapkan pelanggan yang baru saja dibuat secara cepat dari layar kasir.
     */
    fun applyQuickAddedPelanggan(
        pelangganId: Int,
        effectiveHargaKhusus: Double?,
        effectiveKurirLangganan: Int?
    ) {
        _txPelangganId.value = pelangganId
        val defaultPrice = sharedDeps.allProduk.value.find { it.id == _txProdukId.value }?.harga
            ?: sharedDeps.allProduk.value.firstOrNull()?.harga
            ?: 6000.0
        _txHargaSatuan.value = if (effectiveHargaKhusus != null && effectiveHargaKhusus > 0.0) {
            effectiveHargaKhusus
        } else {
            defaultPrice
        }
        _txKurirId.value = effectiveKurirLangganan
    }

    fun setTxProdukId(id: Int?, defaultPrice: Double? = null) {
        _txProdukId.value = id
        val prod = sharedDeps.allProduk.value.find { it.id == id }
        if (prod != null) {
            if (prod.nama_produk.contains("mineral", ignoreCase = true)) {
                _txWaterType.value = Transaksi.WATER_TYPE_MINERAL
            } else if (prod.nama_produk.contains("ro", ignoreCase = true)) {
                _txWaterType.value = Transaksi.WATER_TYPE_RO
            }
        }
        val activeCust = _txPelangganId.value?.let { custId ->
            sharedDeps.allPelanggan.value.find { it.id == custId }
        }
        val fallback = if (sharedDeps.isUserKaryawan()) {
            prod?.harga ?: defaultPrice ?: 6000.0
        } else {
            defaultPrice ?: prod?.harga ?: 6000.0
        }
        _txHargaSatuan.value = KaryawanScopeHelper.resolveAuthoritativeUnitPrice(
            pelanggan = activeCust,
            produk = prod,
            fallbackPrice = fallback
        )
    }

    fun setTxKurirId(id: Int?) {
        val karyawanKurirId = if (sharedDeps.isUserKaryawan()) {
            sharedDeps.resolveActiveKaryawanImmediate()?.id
        } else {
            null
        }
        _txKurirId.value = karyawanKurirId ?: id
    }

    fun setTxJumlah(jumlah: Int) {
        _txJumlah.value = jumlah.coerceAtLeast(1)
    }

    fun incrementTxJumlah() {
        _txJumlah.update { it + 1 }
    }

    fun decrementTxJumlah() {
        _txJumlah.update { (it - 1).coerceAtLeast(1) }
    }

    fun setTxHargaSatuan(harga: Double) {
        if (sharedDeps.isUserKaryawan()) {
            val activeCust = _txPelangganId.value?.let { cid ->
                sharedDeps.allPelanggan.value.find { it.id == cid }
            }
            val prod = _txProdukId.value?.let { pid ->
                sharedDeps.allProduk.value.find { it.id == pid }
            } ?: sharedDeps.allProduk.value.firstOrNull()
            _txHargaSatuan.value = KaryawanScopeHelper.resolveAuthoritativeUnitPrice(
                pelanggan = activeCust,
                produk = prod,
                fallbackPrice = _txHargaSatuan.value.takeIf { it > 0.0 } ?: 6000.0
            )
            return
        }
        _txHargaSatuan.value = harga.coerceAtLeast(0.0)
    }

    fun setTxUangMuka(nominal: Long) {
        _txUangMuka.value = nominal.coerceAtLeast(0L)
    }

    fun setTxMetodeBayar(metode: String) {
        _txMetodeBayar.value = metode
        if (metode.equals("Bayar Sebagian", ignoreCase = true)) {
            _txStatus.value = "Kasbon"
        } else if (metode.isNotBlank()) {
            _txStatus.value = "Lunas"
            _txUangMuka.value = 0L
        }
    }

    fun setTxStatus(status: String) {
        _txStatus.value = status
        if (status.equals("Kasbon", ignoreCase = true)) {
            _txMetodeBayar.value = ""
            _txUangMuka.value = 0L
        } else if (status.equals("Lunas", ignoreCase = true)) {
            if (_txMetodeBayar.value.isBlank() || _txMetodeBayar.value.equals("Bayar Sebagian", ignoreCase = true)) {
                _txMetodeBayar.value = AppPreferencesState.DEFAULT_PAYMENT_CASH
            }
            _txUangMuka.value = 0L
        }
    }

    fun startQuickOrder(
        pelangganId: Int,
        produkId: Int? = null,
        jumlah: Int = 1
    ) {
        _txTanggal.value = System.currentTimeMillis()
        if (produkId != null && sharedDeps.allProduk.value.any { it.id == produkId }) {
            _txProdukId.value = produkId
        } else if (_txProdukId.value == null) {
            _txProdukId.value = sharedDeps.allProduk.value.firstOrNull()?.id
        }
        setTxPelangganId(pelangganId)
        setTxJumlah(jumlah.coerceAtLeast(1))
        setTxMetodeBayar(AppPreferencesState.DEFAULT_PAYMENT_CASH)
        setTransaksiTab(0)
        sharedDeps.navigateTo(ToyaScreen.TRANSAKSI)
    }

    /**
     * Memilih pelanggan secara langsung pada form kasir dan membuka layar Transaksi.
     */
    fun openTransaksiForPelanggan(pelangganId: Int) {
        onPelangganSelected(pelangganId)
        setTransaksiTab(0)
        sharedDeps.navigateTo(ToyaScreen.TRANSAKSI)
    }

    fun createFastCashTransaksi(idProduk: Int, jumlah: Int = 1) {
        sharedDeps.launchGuardedAction(viewModelScope, "Mencatat penjualan cepat...") {
            try {
                val prod = sharedDeps.allProduk.value.find { it.id == idProduk }
                val currentDepotType = depotProfile.value.depotType
                val effectiveWaterType = when {
                    currentDepotType == DepotProfile.TYPE_MINERAL -> Transaksi.WATER_TYPE_MINERAL
                    prod?.nama_produk?.contains("mineral", ignoreCase = true) == true -> Transaksi.WATER_TYPE_MINERAL
                    currentDepotType == DepotProfile.TYPE_BOTH -> _txWaterType.value
                    else -> Transaksi.WATER_TYPE_RO
                }
                val karyawanKurirId = if (sharedDeps.isUserKaryawan()) {
                    sharedDeps.resolveActiveKaryawanImmediate()?.id
                } else {
                    null
                }
                repository.createFastCashTransaksi(idProduk, jumlah, karyawanKurirId, effectiveWaterType)
                if (effectiveWaterType == Transaksi.WATER_TYPE_MINERAL) {
                    val delta = -(jumlah * TorenWaterCalculator.LITERS_PER_GALLON)
                    val currentUid = depotProfile.value.uid
                    syncEngine.profileStore.adjustTankStock(currentUid, delta)
                    syncEngine.adjustTankStockCloud(delta)
                }
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_fast_cash_sold, jumlah))
            } catch (_: Exception) {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.error_save_local))
            }
        }
    }

    fun submitTransaksi(onSuccess: (TransaksiDetail?) -> Unit) {
        if (isBusyAction.value) return
        val pelangganId = _txPelangganId.value
        val produkId = _txProdukId.value
        if (produkId == null) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_select_product_first))
            return
        }

        val karyawanMode = sharedDeps.isUserKaryawan()
        val activeCust = pelangganId?.let { id -> sharedDeps.allPelanggan.value.find { it.id == id } }
        val activeProd = sharedDeps.allProduk.value.find { it.id == produkId }
            ?: sharedDeps.allProduk.value.firstOrNull()
        val effectiveHargaSatuan = if (karyawanMode) {
            KaryawanScopeHelper.resolveAuthoritativeUnitPrice(
                pelanggan = activeCust,
                produk = activeProd,
                fallbackPrice = _txHargaSatuan.value.takeIf { it > 0.0 } ?: 6000.0
            )
        } else {
            _txHargaSatuan.value
        }

        val currentDepotType = depotProfile.value.depotType
        val effectiveWaterType = when {
            currentDepotType == DepotProfile.TYPE_MINERAL -> Transaksi.WATER_TYPE_MINERAL
            activeProd?.nama_produk?.contains("mineral", ignoreCase = true) == true -> Transaksi.WATER_TYPE_MINERAL
            currentDepotType == DepotProfile.TYPE_BOTH -> _txWaterType.value
            else -> Transaksi.WATER_TYPE_RO
        }

        val totalBelanjaLong = (_txJumlah.value * effectiveHargaSatuan).roundToLong().coerceAtLeast(0L)
        val isBayarSebagian = _txMetodeBayar.value.equals("Bayar Sebagian", ignoreCase = true)
        val dpInput = _txUangMuka.value

        if (isBayarSebagian) {
            if (dpInput <= 0L) {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_dp_zero_error))
                return
            }
            if (dpInput > totalBelanjaLong) {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_dp_exceeds_total))
                return
            }
        }

        val isFullPaidByDp = isBayarSebagian && dpInput >= totalBelanjaLong
        val statusVal = when {
            isFullPaidByDp -> "Lunas"
            isBayarSebagian -> "Kasbon"
            else -> _txStatus.value
        }
        if (pelangganId == null && statusVal.equals("Kasbon", ignoreCase = true)) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_select_customer_first))
            return
        }
        val metodeVal = when {
            isFullPaidByDp -> "Cash"
            isBayarSebagian -> "Bayar Sebagian"
            statusVal.equals("Kasbon", ignoreCase = true) -> "-"
            else -> _txMetodeBayar.value.ifBlank { "Cash" }
        }
        val uangMukaVal = when {
            isFullPaidByDp -> totalBelanjaLong
            isBayarSebagian -> dpInput
            else -> 0L
        }
        val sisaKasbonVal = when {
            isFullPaidByDp -> 0L
            isBayarSebagian -> (totalBelanjaLong - dpInput).coerceAtLeast(0L)
            statusVal.equals("Kasbon", ignoreCase = true) -> totalBelanjaLong.coerceAtLeast(0L)
            else -> 0L
        }

        val karyawanKurirId = if (karyawanMode) sharedDeps.resolveActiveKaryawanImmediate()?.id else null
        val effectiveKurirId = karyawanKurirId ?: _txKurirId.value

        sharedDeps.launchGuardedAction(viewModelScope, "Menyimpan nota...") {
            val resolvedPelangganId = pelangganId ?: repository.ensureGeneralCustomer().id
            val newId = repository.recordTransaksi(
                tanggal = _txTanggal.value,
                idPelanggan = resolvedPelangganId,
                idKurir = effectiveKurirId,
                idProduk = produkId,
                jumlah = _txJumlah.value,
                hargaSatuan = effectiveHargaSatuan,
                metodeBayar = metodeVal,
                status = statusVal,
                uangMuka = uangMukaVal,
                sisaKasbon = sisaKasbonVal,
                waterType = effectiveWaterType
            )
            if (effectiveWaterType == Transaksi.WATER_TYPE_MINERAL) {
                val delta = -(_txJumlah.value * TorenWaterCalculator.LITERS_PER_GALLON)
                val currentUid = depotProfile.value.uid
                syncEngine.profileStore.adjustTankStock(currentUid, delta)
                syncEngine.adjustTankStockCloud(delta)
            }
            val savedDetail = repository.getTransaksiDetailById(newId.toInt())
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_tx_saved))
            val defaultPrice = sharedDeps.allProduk.value.find { it.id == _txProdukId.value }?.harga
                ?: sharedDeps.allProduk.value.firstOrNull()?.harga
                ?: 6000.0
            _txPelangganId.value = null
            _txKurirId.value = if (sharedDeps.isUserKaryawan()) {
                sharedDeps.resolveActiveKaryawanImmediate()?.id
            } else {
                null
            }
            _txHargaSatuan.value = defaultPrice
            _txJumlah.value = 1
            _txTanggal.value = System.currentTimeMillis()
            _txStatus.value = "Lunas"
            _txMetodeBayar.value = AppPreferencesState.DEFAULT_PAYMENT_CASH
            _txUangMuka.value = 0L
            onSuccess(savedDetail)
        }
    }

    fun onSaveTransaksi(
        idPelanggan: Int,
        idProduk: Int,
        jumlah: Int,
        hargaSatuan: Double,
        metodeBayar: String,
        uangMuka: Long = 0L,
        idKurir: Int? = null,
        onSuccess: (TransaksiDetail?) -> Unit = {}
    ) {
        setTxPelangganId(idPelanggan)
        setTxProdukId(idProduk, hargaSatuan)
        if (idKurir != null) setTxKurirId(idKurir)
        setTxJumlah(jumlah)
        setTxHargaSatuan(hargaSatuan)
        setTxMetodeBayar(metodeBayar)
        setTxUangMuka(uangMuka)
        submitTransaksi(onSuccess)
    }

    fun markTransaksiLunas(transaksiId: Int, metodeBayar: String = "Cash") {
        sharedDeps.launchGuardedAction(viewModelScope, "Menandai lunas...") {
            repository.markTransaksiLunas(transaksiId, metodeBayar)
            sharedDeps.showSnackbar(
                sharedDeps.appString(R.string.msg_tx_marked_paid, FormatUtils.formatMetodeBayarLabel(metodeBayar))
            )
        }
    }

    fun deleteTransaksi(transaksi: Transaksi) {
        sharedDeps.launchGuardedAction(viewModelScope, "Menghapus nota...") {
            val preDeleteTx = db.transaksiDao().getDetailById(transaksi.id)?.transaksi ?: transaksi
            if (sharedDeps.isUserKaryawan()) {
                val karyawanName = sharedDeps.resolveActiveKaryawanImmediate()?.nama ?: "Karyawan"
                repository.softDeleteTransaksiByKaryawan(preDeleteTx, karyawanName)
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_tx_deleted_staff, karyawanName))
            } else {
                repository.deleteTransaksi(preDeleteTx)
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_tx_deleted))
            }
            val postDeleteTx = db.transaksiDao().getDetailById(preDeleteTx.id)?.transaksi
            val delta = TorenWaterCalculator.calculateDeltaStockForTransaksi(preDeleteTx, postDeleteTx)
            if (delta != 0.0) {
                val currentUid = depotProfile.value.uid
                syncEngine.profileStore.adjustTankStock(currentUid, delta)
                syncEngine.adjustTankStockCloud(delta)
            }
        }
    }

    fun restoreTransaksi(transaksi: Transaksi) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_tx_restore))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Memulihkan nota...") {
            val preRestoreTx = db.transaksiDao().getDetailById(transaksi.id)?.transaksi ?: transaksi
            repository.restoreTransaksi(preRestoreTx)
            val postRestoreTx = db.transaksiDao().getDetailById(preRestoreTx.id)?.transaksi
            val delta = TorenWaterCalculator.calculateDeltaStockForTransaksi(preRestoreTx, postRestoreTx)
            if (delta != 0.0) {
                val currentUid = depotProfile.value.uid
                syncEngine.profileStore.adjustTankStock(currentUid, delta)
                syncEngine.adjustTankStockCloud(delta)
            }
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_tx_restored))
        }
    }

    fun permanentDeleteTransaksi(transaksi: Transaksi) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_delete_perm))
            return
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Menghapus permanen...") {
            val preDeleteTx = db.transaksiDao().getDetailById(transaksi.id)?.transaksi ?: transaksi
            repository.permanentDeleteTransaksi(preDeleteTx)
            val delta = TorenWaterCalculator.calculateDeltaStockForTransaksi(preDeleteTx, null)
            if (delta != 0.0) {
                val currentUid = depotProfile.value.uid
                syncEngine.profileStore.adjustTankStock(currentUid, delta)
                syncEngine.adjustTankStockCloud(delta)
            }
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_tx_deleted_perm))
        }
    }

    fun updateTransaksi(
        id: Int,
        tanggal: Long,
        idPelanggan: Int,
        idKurir: Int?,
        idProduk: Int?,
        jumlah: Int,
        hargaSatuan: Double,
        metodeBayar: String,
        status: String,
        uangMuka: Long = 0L,
        waterType: String? = null,
        onSuccess: () -> Unit
    ) {
        val karyawanMode = sharedDeps.isUserKaryawan()
        val karyawanKurirId = if (karyawanMode) sharedDeps.resolveActiveKaryawanImmediate()?.id else null
        val effectiveKurirId = karyawanKurirId ?: idKurir
        val effectiveHargaSatuan = if (karyawanMode) {
            val cust = sharedDeps.allPelanggan.value.find { it.id == idPelanggan }
            val prod = idProduk?.let { pid -> sharedDeps.allProduk.value.find { it.id == pid } }
                ?: sharedDeps.allProduk.value.firstOrNull()
            KaryawanScopeHelper.resolveAuthoritativeUnitPrice(
                pelanggan = cust,
                produk = prod,
                fallbackPrice = hargaSatuan.takeIf { it > 0.0 } ?: 6000.0
            )
        } else {
            hargaSatuan
        }
        sharedDeps.launchGuardedAction(viewModelScope, "Memperbarui nota...") {
            val oldTx = db.transaksiDao().getDetailById(id)?.transaksi
            repository.updateTransaksi(
                id = id,
                tanggal = tanggal,
                idPelanggan = idPelanggan,
                idKurir = effectiveKurirId,
                idProduk = idProduk,
                jumlah = jumlah,
                hargaSatuan = effectiveHargaSatuan,
                metodeBayar = metodeBayar,
                status = status,
                uangMuka = uangMuka,
                waterType = waterType
            )
            val newTx = db.transaksiDao().getDetailById(id)?.transaksi
            val delta = TorenWaterCalculator.calculateDeltaStockForTransaksi(oldTx, newTx)
            if (delta != 0.0) {
                val currentUid = depotProfile.value.uid
                syncEngine.profileStore.adjustTankStock(currentUid, delta)
                syncEngine.adjustTankStockCloud(delta)
            }
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_tx_updated))
            onSuccess()
        }
    }
}
