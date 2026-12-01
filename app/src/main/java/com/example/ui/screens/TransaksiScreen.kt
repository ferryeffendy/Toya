package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Produk
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.ToyaAdaptiveTabPillRow
import com.example.ui.components.ToyaTabPillItem
import com.example.ui.components.toyaAmbientWaterGlow
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.PointOfSale
import com.example.ui.icons.ReceiptLong
import com.example.ui.screens.transaksi.CatatPenjualanTab
import com.example.ui.screens.transaksi.RiwayatTransaksiTab
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaSpacing
import com.example.util.KaryawanScopeHelper
import com.example.util.KasbonReconcileHelper
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import kotlin.math.absoluteValue
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("UNUSED_PARAMETER")
fun TransaksiScreen(
    viewModel: ToyaViewModel,
    transaksiViewModel: TransaksiViewModel,
    pelangganViewModel: PelangganViewModel,
    transaksiList: List<TransaksiDetail>? = null,
    pelangganList: List<Pelanggan>? = null,
    produkList: List<Produk>? = null,
    kurirList: List<Kurir>? = null,
    isKaryawan: Boolean? = null,
    activeKaryawan: Kurir? = null,
    isOfflineMode: Boolean = false,
    onOpenSyncInfoSheet: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val vmTransaksiList by transaksiViewModel.scopedTransaksi.collectAsStateWithLifecycle()
    val vmPelangganList by pelangganViewModel.scopedPelanggan.collectAsStateWithLifecycle()
    val vmProdukList by viewModel.allProduk.collectAsStateWithLifecycle()
    val vmKurirList by viewModel.allKurir.collectAsStateWithLifecycle()
    val effectiveTransaksiList = transaksiList ?: vmTransaksiList
    val effectivePelangganList = pelangganList ?: vmPelangganList
    val effectiveProdukList = produkList ?: vmProdukList
    val effectiveKurirList = kurirList ?: vmKurirList

    val selectedTab by transaksiViewModel.transaksiTab.collectAsStateWithLifecycle()
    val vmIsKaryawan by viewModel.isKaryawan.collectAsStateWithLifecycle()
    val vmActiveKaryawan by viewModel.activeKaryawan.collectAsStateWithLifecycle()
    val pendingTransaksiSyncIds by transaksiViewModel.pendingTransaksiSyncIds.collectAsStateWithLifecycle()
    val currentDateTick by viewModel.currentDateTick.collectAsStateWithLifecycle()

    val effectiveIsKaryawan = isKaryawan ?: vmIsKaryawan
    val effectiveActiveKaryawan = activeKaryawan ?: vmActiveKaryawan
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = selectedTab.coerceIn(0, 1), pageCount = { 2 })

    LaunchedEffect(selectedTab) {
        if (pagerState.currentPage != selectedTab) {
            pagerState.animateScrollToPage(selectedTab)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                if (selectedTab != settled) {
                    transaksiViewModel.setTransaksiTab(settled)
                }
            }
    }

    val activePelangganList = remember(effectivePelangganList) {
        effectivePelangganList.filter { !KaryawanScopeHelper.isSoftDeletedPelanggan(it) }
    }

    val activeTransaksiCount = remember(effectiveTransaksiList) {
        effectiveTransaksiList.count { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
    }

    val effectiveKasbonByCustomer = remember(activePelangganList, effectiveTransaksiList) {
        val activeTxByCustomer = effectiveTransaksiList
            .filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
            .groupBy { it.transaksi.id_pelanggan }
        activePelangganList.associate { p ->
            p.id to KasbonReconcileHelper.resolveEffectiveCustomerKasbon(
                pelanggan = p,
                customerTransactions = activeTxByCustomer[p.id].orEmpty()
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .toyaAmbientWaterGlow(
                topYFraction = 0f,
                primaryLightAlpha = 0.065f,
                primaryDarkAlpha = 0.12f,
                cyanLightAlpha = 0.045f,
                cyanDarkAlpha = 0.08f
            )
            .imePadding()
            .testTag("transaksi_screen")
    ) {
        // Tab Switcher terpusat di bawah shared TopAppBar MainActivity
        Surface(
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                        .wrapContentHeight()
                        .padding(horizontal = ToyaSpacing.pageHorizontal, vertical = 5.dp)
                ) {
                    val catatTabLabel = stringResource(R.string.tx_tab_catat_nota)
                    val riwayatTabLabel = stringResource(R.string.tx_tab_riwayat_count, activeTransaksiCount)
                    val transaksiTabItems = remember(catatTabLabel, riwayatTabLabel) {
                        listOf(
                            ToyaTabPillItem(
                                label = catatTabLabel,
                                testTag = "tab_catat_penjualan",
                                icon = IconixtoIcons.Linear.PointOfSale,
                                selectedIcon = IconixtoIcons.Bulk.PointOfSale
                            ),
                            ToyaTabPillItem(
                                label = riwayatTabLabel,
                                testTag = "tab_riwayat_penjualan",
                                icon = IconixtoIcons.Linear.ReceiptLong,
                                selectedIcon = IconixtoIcons.Bulk.ReceiptLong
                            )
                        )
                    }
                    ToyaAdaptiveTabPillRow(
                        items = transaksiTabItems,
                        selectedIndex = pagerState.currentPage.coerceIn(0, 1),
                        onSelect = { idx ->
                            transaksiViewModel.setTransaksiTab(idx)
                            coroutineScope.launch { pagerState.animateScrollToPage(idx) }
                        },
                        horizontalPadding = 0.dp,
                        verticalPadding = 0.dp
                    )
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        alpha = (1f - (pageOffset.absoluteValue * 0.35f)).coerceIn(0.5f, 1f)
                        val scale = (1f - (pageOffset.absoluteValue * 0.04f)).coerceIn(0.96f, 1f)
                        scaleX = scale
                        scaleY = scale
                    }
            ) {
                if (page == 0) {
                    CatatPenjualanTab(
                        transaksiViewModel = transaksiViewModel,
                        pelangganViewModel = pelangganViewModel,
                        pelangganList = activePelangganList,
                        produkList = effectiveProdukList,
                        kurirList = effectiveKurirList,
                        effectiveKasbonByCustomer = effectiveKasbonByCustomer,
                        isKaryawan = effectiveIsKaryawan,
                        activeKaryawan = effectiveActiveKaryawan
                    )
                } else {
                    RiwayatTransaksiTab(
                        transaksiViewModel = transaksiViewModel,
                        onQuickSaveDepotProfile = viewModel::quickSaveDepotProfile,
                        transaksiList = effectiveTransaksiList,
                        pelangganList = activePelangganList,
                        kurirList = effectiveKurirList,
                        produkList = effectiveProdukList,
                        effectiveKasbonByCustomer = effectiveKasbonByCustomer,
                        pendingSyncIds = pendingTransaksiSyncIds,
                        dateTick = currentDateTick,
                        isKaryawan = effectiveIsKaryawan,
                        activeKaryawan = effectiveActiveKaryawan
                    )
                }
            }
        }
    }
}
