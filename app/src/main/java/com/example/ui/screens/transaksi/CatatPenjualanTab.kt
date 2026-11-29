package com.example.ui.screens.transaksi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Produk
import com.example.ui.components.PelangganFormDialog
import com.example.ui.components.ToyaDatePickerDialog
import com.example.ui.screens.transaksi.components.PosCustomerSelectorSection
import com.example.ui.screens.transaksi.components.PosItemStepperSection
import com.example.ui.screens.transaksi.components.PosPaymentOptionsSection
import com.example.ui.screens.transaksi.components.PosStickyCheckoutBar
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaSpacing
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.TransaksiViewModel
import java.util.Calendar

private fun isSameDay(timestamp1: Long, timestamp2: Long): Boolean {
    val cal1 = Calendar.getInstance().apply { timeInMillis = timestamp1 }
    val cal2 = Calendar.getInstance().apply { timeInMillis = timestamp2 }
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
        cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

/**
 * Formulir Kasir Penjualan Santoya RO (Orchestrator Ramping):
 * Mengoordinasikan 4 komponen stateless dengan isolasi rekomposisi:
 * 1. [PosCustomerSelectorSection]: Pencarian pelanggan, tambah cepat, badge harga & kurir, info kasbon
 * 2. [PosItemStepperSection]: Pilihan produk & stepper `+`/`-` + preset cepat (`PosQuickControls.kt`)
 * 3. [PosPaymentOptionsSection]: Tanggal mundur, kurir pengantar, metode bayar, status Lunas/Kasbon & DP
 * 4. [PosStickyCheckoutBar]: Bar bawah tetap ramah ibu jari dengan total font monospace & tombol Simpan >= 48.dp
 *
 * State `txJumlah` & `txHargaSatuan` dikoleksi sebagai `State<T>` dan dibaca lewat lambda
 * di dalam sub-komponen agar ketukan stepper tidak merekomposisi kartu pelanggan maupun seluruh formulir.
 */
@Composable
fun CatatPenjualanTab(
    transaksiViewModel: TransaksiViewModel,
    pelangganViewModel: PelangganViewModel,
    pelangganList: List<Pelanggan>,
    produkList: List<Produk>,
    kurirList: List<Kurir>,
    effectiveKasbonByCustomer: Map<Int, Double> = emptyMap(),
    isKaryawan: Boolean = false,
    activeKaryawan: Kurir? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val tanggal by transaksiViewModel.txTanggal.collectAsStateWithLifecycle()
    val selectedPelangganId by transaksiViewModel.txPelangganId.collectAsStateWithLifecycle()
    val selectedProdukId by transaksiViewModel.txProdukId.collectAsStateWithLifecycle()
    val selectedKurirId by transaksiViewModel.txKurirId.collectAsStateWithLifecycle()
    // Koleksi tanpa delegasi `by` agar pembacaan nilai terjadi hanya pada child scope yang membutuhkan
    val jumlahState = transaksiViewModel.txJumlah.collectAsStateWithLifecycle()
    val hargaSatuanState = transaksiViewModel.txHargaSatuan.collectAsStateWithLifecycle()
    val metodeBayar by transaksiViewModel.txMetodeBayar.collectAsStateWithLifecycle()
    val status by transaksiViewModel.txStatus.collectAsStateWithLifecycle()
    val uangMuka by transaksiViewModel.txUangMuka.collectAsStateWithLifecycle()
    val isBusyAction by transaksiViewModel.isBusyAction.collectAsStateWithLifecycle()

    val jumlahProvider = remember(jumlahState) { { jumlahState.value } }
    val hargaSatuanProvider = remember(hargaSatuanState) { { hargaSatuanState.value } }
    val totalHargaProvider = remember(jumlahState, hargaSatuanState) {
        { jumlahState.value * hargaSatuanState.value }
    }

    val formScrollState = rememberScrollState()
    val kurirNameById = remember(kurirList) { kurirList.associate { it.id to it.nama } }

    LaunchedEffect(isKaryawan, activeKaryawan?.id, selectedKurirId) {
        if (isKaryawan && activeKaryawan != null && selectedKurirId != activeKaryawan.id) {
            transaksiViewModel.setTxKurirId(activeKaryawan.id)
        }
    }

    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var showDatePickerDialog by remember { mutableStateOf(false) }

    val selectedPelanggan = remember(selectedPelangganId, pelangganList) {
        pelangganList.find { it.id == selectedPelangganId }
    }
    val selectedKurir = remember(selectedKurirId, kurirList) {
        kurirList.find { it.id == selectedKurirId }
    }

    val initialCustomerName = remember(selectedPelangganId, pelangganList) {
        pelangganList.find { it.id == selectedPelangganId }?.nama ?: ""
    }
    var searchQuery by remember { mutableStateOf(initialCustomerName) }
    var isDropdownExpanded by remember { mutableStateOf(false) }
    var showAllDropdownMatches by remember { mutableStateOf(false) }

    LaunchedEffect(selectedPelangganId, pelangganList) {
        val matchedName = pelangganList.find { it.id == selectedPelangganId }?.nama
        if (matchedName != null) {
            searchQuery = matchedName
        } else if (selectedPelangganId == null && pelangganList.any { it.nama.equals(searchQuery.trim(), ignoreCase = true) }) {
            searchQuery = ""
        }
    }

    val activeFilterQuery = remember(searchQuery, selectedPelanggan) {
        if (searchQuery.isBlank() || (selectedPelanggan != null && searchQuery.trim() == selectedPelanggan.nama.trim())) {
            ""
        } else {
            searchQuery
        }
    }

    val filteredPelanggan = remember(activeFilterQuery, pelangganList, kurirList) {
        pelangganViewModel.getFilteredPelangganForPicker(activeFilterQuery, pelangganList, kurirList)
    }

    LaunchedEffect(selectedProdukId, produkList) {
        if (selectedProdukId == null && produkList.isNotEmpty()) {
            val preferred = produkList.first()
            transaksiViewModel.setTxProdukId(preferred.id, preferred.harga)
        }
    }

    val isToday = remember(tanggal) { isSameDay(tanggal, System.currentTimeMillis()) }

    val openDatePicker = remember {
        { showDatePickerDialog = true }
    }

    val performSaveAndReset = remember(transaksiViewModel, haptic, focusManager, keyboardController) {
        {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            focusManager.clearFocus()
            keyboardController?.hide()
            transaksiViewModel.submitTransaksi { _ ->
                searchQuery = ""
                isDropdownExpanded = false
                transaksiViewModel.onPelangganSelected(null)
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoColumnTablet = maxWidth >= ToyaBreakpoint.mediumMax
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                if (isTwoColumnTablet) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                            .verticalScroll(formScrollState)
                            .padding(
                                start = ToyaSpacing.pageHorizontal,
                                end = ToyaSpacing.pageHorizontal,
                                top = 8.dp,
                                bottom = 16.dp
                            ),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.spacedBy(ToyaSpacing.cardGap)
                        ) {
                            PosCustomerSelectorSection(
                                searchQuery = searchQuery,
                                activeFilterQuery = activeFilterQuery,
                                isDropdownExpanded = isDropdownExpanded,
                                showAllDropdownMatches = showAllDropdownMatches,
                                selectedPelangganId = selectedPelangganId,
                                selectedPelanggan = selectedPelanggan,
                                filteredPelanggan = filteredPelanggan,
                                effectiveKasbonByCustomer = effectiveKasbonByCustomer,
                                kurirNameById = kurirNameById,
                                hargaSatuanProvider = hargaSatuanProvider,
                                onSearchQueryChange = { text ->
                                    searchQuery = text
                                    showAllDropdownMatches = false
                                    isDropdownExpanded = true
                                    if (selectedPelanggan != null && selectedPelanggan.nama != text) {
                                        transaksiViewModel.onPelangganSelected(null)
                                    }
                                },
                                onDropdownExpandedChange = { isDropdownExpanded = it },
                                onShowAllDropdownMatches = { showAllDropdownMatches = true },
                                onSelectPelanggan = { cust ->
                                    searchQuery = cust.nama
                                    isDropdownExpanded = false
                                    showAllDropdownMatches = false
                                    transaksiViewModel.onPelangganSelected(cust.id)
                                },
                                onClearPelanggan = {
                                    searchQuery = ""
                                    showAllDropdownMatches = false
                                    isDropdownExpanded = true
                                    transaksiViewModel.onPelangganSelected(null)
                                },
                                onOpenAddCustomerDialog = { showAddCustomerDialog = true }
                            )

                            PosItemStepperSection(
                                produkList = produkList,
                                selectedProdukId = selectedProdukId,
                                hargaSatuanProvider = hargaSatuanProvider,
                                jumlahProvider = jumlahProvider,
                                onSelectProduk = { prod -> transaksiViewModel.setTxProdukId(prod.id, prod.harga) },
                                onIncrementJumlah = transaksiViewModel::incrementTxJumlah,
                                onDecrementJumlah = transaksiViewModel::decrementTxJumlah,
                                onSetJumlah = transaksiViewModel::setTxJumlah
                            )
                        }

                        Column(
                            modifier = Modifier.weight(0.9f),
                            verticalArrangement = Arrangement.spacedBy(ToyaSpacing.cardGap)
                        ) {
                            PosPaymentOptionsSection(
                                tanggal = tanggal,
                                isToday = isToday,
                                isKaryawan = isKaryawan,
                                activeKaryawan = activeKaryawan,
                                selectedKurir = selectedKurir,
                                kurirList = kurirList,
                                metodeBayar = metodeBayar,
                                status = status,
                                uangMuka = uangMuka,
                                totalHargaProvider = totalHargaProvider,
                                onOpenDatePicker = openDatePicker,
                                onSelectKurir = transaksiViewModel::setTxKurirId,
                                onSelectMetodeBayar = transaksiViewModel::setTxMetodeBayar,
                                onSelectStatus = transaksiViewModel::setTxStatus,
                                onSetUangMuka = transaksiViewModel::setTxUangMuka
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                            .verticalScroll(formScrollState)
                            .padding(
                                start = ToyaSpacing.pageHorizontal,
                                end = ToyaSpacing.pageHorizontal,
                                top = 8.dp,
                                bottom = 16.dp
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(ToyaSpacing.cardGap)
                    ) {
                        PosCustomerSelectorSection(
                            searchQuery = searchQuery,
                            activeFilterQuery = activeFilterQuery,
                            isDropdownExpanded = isDropdownExpanded,
                            showAllDropdownMatches = showAllDropdownMatches,
                            selectedPelangganId = selectedPelangganId,
                            selectedPelanggan = selectedPelanggan,
                            filteredPelanggan = filteredPelanggan,
                            effectiveKasbonByCustomer = effectiveKasbonByCustomer,
                            kurirNameById = kurirNameById,
                            hargaSatuanProvider = hargaSatuanProvider,
                            onSearchQueryChange = { text ->
                                searchQuery = text
                                showAllDropdownMatches = false
                                isDropdownExpanded = true
                                if (selectedPelanggan != null && selectedPelanggan.nama != text) {
                                    transaksiViewModel.onPelangganSelected(null)
                                }
                            },
                            onDropdownExpandedChange = { isDropdownExpanded = it },
                            onShowAllDropdownMatches = { showAllDropdownMatches = true },
                            onSelectPelanggan = { cust ->
                                searchQuery = cust.nama
                                isDropdownExpanded = false
                                showAllDropdownMatches = false
                                transaksiViewModel.onPelangganSelected(cust.id)
                            },
                            onClearPelanggan = {
                                searchQuery = ""
                                showAllDropdownMatches = false
                                isDropdownExpanded = true
                                transaksiViewModel.onPelangganSelected(null)
                            },
                            onOpenAddCustomerDialog = { showAddCustomerDialog = true }
                        )

                        PosItemStepperSection(
                            produkList = produkList,
                            selectedProdukId = selectedProdukId,
                            hargaSatuanProvider = hargaSatuanProvider,
                            jumlahProvider = jumlahProvider,
                            onSelectProduk = { prod -> transaksiViewModel.setTxProdukId(prod.id, prod.harga) },
                            onIncrementJumlah = transaksiViewModel::incrementTxJumlah,
                            onDecrementJumlah = transaksiViewModel::decrementTxJumlah,
                            onSetJumlah = transaksiViewModel::setTxJumlah
                        )

                        PosPaymentOptionsSection(
                            tanggal = tanggal,
                            isToday = isToday,
                            isKaryawan = isKaryawan,
                            activeKaryawan = activeKaryawan,
                            selectedKurir = selectedKurir,
                            kurirList = kurirList,
                            metodeBayar = metodeBayar,
                            status = status,
                            uangMuka = uangMuka,
                            totalHargaProvider = totalHargaProvider,
                            onOpenDatePicker = openDatePicker,
                            onSelectKurir = transaksiViewModel::setTxKurirId,
                            onSelectMetodeBayar = transaksiViewModel::setTxMetodeBayar,
                            onSelectStatus = transaksiViewModel::setTxStatus,
                            onSetUangMuka = transaksiViewModel::setTxUangMuka
                        )
                    }
                }
            }

            PosStickyCheckoutBar(
                jumlahProvider = jumlahProvider,
                totalHargaProvider = totalHargaProvider,
                isBusyAction = isBusyAction,
                onSaveClick = performSaveAndReset,
                metodeBayar = metodeBayar,
                status = status,
                uangMuka = uangMuka
            )
        }
    }

    if (showDatePickerDialog) {
        ToyaDatePickerDialog(
            initialDateMillis = tanggal,
            onDateSelected = { year, month, dayOfMonth ->
                val selectedCal = Calendar.getInstance().apply {
                    timeInMillis = tanggal
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                transaksiViewModel.setTxTanggal(selectedCal.timeInMillis)
                showDatePickerDialog = false
            },
            onDismiss = { showDatePickerDialog = false }
        )
    }

    if (showAddCustomerDialog) {
        val initialNama = if (pelangganList.none { it.nama.equals(searchQuery.trim(), ignoreCase = true) }) {
            searchQuery.trim()
        } else {
            ""
        }
        PelangganFormDialog(
            title = stringResource(R.string.tx_add_customer_title),
            pelanggan = null,
            existingPelanggan = pelangganList,
            kurirList = kurirList,
            isKaryawan = isKaryawan,
            activeKaryawan = activeKaryawan,
            initialNama = initialNama,
            onDismiss = { showAddCustomerDialog = false },
            onConfirm = { namaBaru, alamatBaru, noHpBaru, hKhusus, selectedKurirBaruId ->
                pelangganViewModel.addPelanggan(
                    nama = namaBaru,
                    alamat = alamatBaru,
                    noHp = noHpBaru,
                    hargaKhusus = hKhusus,
                    idKurirLangganan = selectedKurirBaruId,
                    onCreated = { newId, hargaKhusus, kurirId ->
                        transaksiViewModel.applyQuickAddedPelanggan(newId, hargaKhusus, kurirId)
                    }
                )
                searchQuery = namaBaru.trim()
                isDropdownExpanded = false
                focusManager.clearFocus()
                keyboardController?.hide()
                showAddCustomerDialog = false
            }
        )
    }
}
