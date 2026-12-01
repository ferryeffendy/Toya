package com.example.ui.screens.transaksi

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Produk
import com.example.ui.components.PelangganFormDialog
import com.example.ui.components.ToyaDatePickerDialog
import com.example.ui.screens.transaksi.components.PosCashChangeSheet
import com.example.ui.screens.transaksi.components.PosCustomerSelectorSection
import com.example.ui.screens.transaksi.components.PosItemStepperSection
import com.example.ui.screens.transaksi.components.PosPaymentOptionsSection
import com.example.ui.screens.transaksi.components.PosQuickPriceEditDialog
import com.example.ui.screens.transaksi.components.PosStickyCheckoutBar
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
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
 * Formulir Kasir Penjualan Santoya RO — Single-Screen Pure Azure Cockpit:
 * Dirancang agar seluruh alur kasir (Pelanggan + Tanggal/Kurir, Hero Produk + Stepper + Preset,
 * Status Lunas/Kasbon + Metode Bayar, dan Sticky Checkout Dock + Kalkulator Kembalian)
 * muat rapi dalam 1 layar tanpa scroll down pada ponsel standar, sambil tetap menyediakan
 * gulir darurat untuk font besar (1.3x), panel DP Kasbon, atau keyboard aktif.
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
    var showCashChangeSheet by remember { mutableStateOf(false) }
    var showQuickPriceDialog by remember { mutableStateOf(false) }

    val selectedPelanggan = remember(selectedPelangganId, pelangganList) {
        pelangganList.find { it.id == selectedPelangganId }
    }
    val selectedKurir = remember(selectedKurirId, kurirList) {
        kurirList.find { it.id == selectedKurirId }
    }
    val selectedProduk = remember(selectedProdukId, produkList) {
        produkList.find { it.id == selectedProdukId }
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
    val openDatePicker = remember { { showDatePickerDialog = true } }
    val openCashCalculator = remember { { showCashChangeSheet = true } }
    val openQuickPriceEdit = remember(isKaryawan) {
        if (!isKaryawan) {
            { showQuickPriceDialog = true }
        } else {
            null
        }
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
        val isCompactHeight = maxHeight < 580.dp
        val sectionGap = if (isCompactHeight) 6.dp else 10.dp
        val topPad = if (isCompactHeight) 4.dp else 8.dp
        val bottomPad = if (isCompactHeight) 6.dp else 10.dp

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
                val customerSection: @Composable () -> Unit = {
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
                        tanggal = tanggal,
                        isToday = isToday,
                        isKaryawan = isKaryawan,
                        activeKaryawan = activeKaryawan,
                        selectedKurir = selectedKurir,
                        kurirList = kurirList,
                        isCompactHeight = isCompactHeight,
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
                        onOpenAddCustomerDialog = { showAddCustomerDialog = true },
                        onOpenDatePicker = openDatePicker,
                        onSelectKurir = transaksiViewModel::setTxKurirId
                    )
                }

                val itemStepperSection: @Composable () -> Unit = {
                    PosItemStepperSection(
                        produkList = produkList,
                        selectedProdukId = selectedProdukId,
                        hargaSatuanProvider = hargaSatuanProvider,
                        jumlahProvider = jumlahProvider,
                        onSelectProduk = { prod -> transaksiViewModel.setTxProdukId(prod.id, prod.harga) },
                        onIncrementJumlah = transaksiViewModel::incrementTxJumlah,
                        onDecrementJumlah = transaksiViewModel::decrementTxJumlah,
                        onSetJumlah = transaksiViewModel::setTxJumlah,
                        canEditUnitPrice = !isKaryawan,
                        onOpenEditPrice = openQuickPriceEdit,
                        isCompactHeight = isCompactHeight
                    )
                }

                val paymentOptionsSection: @Composable () -> Unit = {
                    PosPaymentOptionsSection(
                        metodeBayar = metodeBayar,
                        status = status,
                        uangMuka = uangMuka,
                        hasSelectedCustomer = selectedPelanggan != null,
                        isCompactHeight = isCompactHeight,
                        totalHargaProvider = totalHargaProvider,
                        onSelectMetodeBayar = transaksiViewModel::setTxMetodeBayar,
                        onSelectStatus = transaksiViewModel::setTxStatus,
                        onSetUangMuka = transaksiViewModel::setTxUangMuka
                    )
                }

                if (isTwoColumnTablet) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                            .verticalScroll(formScrollState)
                            .padding(
                                start = ToyaSpacing.pageHorizontal,
                                end = ToyaSpacing.pageHorizontal,
                                top = topPad,
                                bottom = bottomPad
                            ),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.spacedBy(sectionGap)
                        ) {
                            customerSection()
                            itemStepperSection()
                        }

                        Column(
                            modifier = Modifier.weight(0.9f),
                            verticalArrangement = Arrangement.spacedBy(sectionGap)
                        ) {
                            paymentOptionsSection()
                            PosTabletSummaryPreviewCard(
                                customerName = selectedPelanggan?.nama ?: stringResource(R.string.tx_history_general_customer),
                                productName = selectedProduk?.nama_produk ?: stringResource(R.string.tx_history_default_galon_ro),
                                jumlahProvider = jumlahProvider,
                                courierName = if (isKaryawan && activeKaryawan != null) {
                                    activeKaryawan.nama
                                } else {
                                    selectedKurir?.nama ?: stringResource(R.string.tx_kurir_none)
                                },
                                tanggal = tanggal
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
                                top = topPad,
                                bottom = bottomPad
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(sectionGap)
                    ) {
                        customerSection()
                        itemStepperSection()
                        paymentOptionsSection()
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
                uangMuka = uangMuka,
                onOpenCashCalculator = openCashCalculator
            )
        }
    }

    if (showCashChangeSheet) {
        PosCashChangeSheet(
            totalHarga = totalHargaProvider(),
            jumlahGalon = jumlahProvider(),
            isBusyAction = isBusyAction,
            onDismiss = { showCashChangeSheet = false },
            onSaveTransaksi = performSaveAndReset
        )
    }

    if (showQuickPriceDialog && !isKaryawan) {
        PosQuickPriceEditDialog(
            currentPrice = hargaSatuanProvider(),
            defaultProductPrice = selectedProduk?.harga ?: 6000.0,
            onDismiss = { showQuickPriceDialog = false },
            onApplyPrice = { newPrice ->
                transaksiViewModel.setTxHargaSatuan(newPrice)
            }
        )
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

@Composable
private fun PosTabletSummaryPreviewCard(
    customerName: String,
    productName: String,
    jumlahProvider: () -> Int,
    courierName: String,
    tanggal: Long
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.pos_tablet_summary_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            PosTabletSummaryRow(
                label = stringResource(R.string.pos_tablet_summary_customer),
                value = customerName
            )
            PosTabletSummaryRow(
                label = stringResource(R.string.pos_tablet_summary_product),
                value = stringResource(R.string.tx_history_product_qty_fmt, productName, jumlahProvider())
            )
            PosTabletSummaryRow(
                label = stringResource(R.string.pos_tablet_summary_courier),
                value = courierName
            )
            PosTabletSummaryRow(
                label = stringResource(R.string.pos_tablet_summary_date),
                value = FormatUtils.formatDateShort(tanggal)
            )
        }
    }
}

@Composable
private fun PosTabletSummaryRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
