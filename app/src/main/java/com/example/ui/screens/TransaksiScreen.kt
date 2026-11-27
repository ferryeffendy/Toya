package com.example.ui.screens

import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Produk
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.RealtimeSyncStatusPill
import com.example.ui.components.ToyaSyncInfoBottomSheet
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.PointOfSale
import com.example.ui.icons.ReceiptLong
import com.example.ui.screens.transaksi.CatatPenjualanTab
import com.example.ui.screens.transaksi.RiwayatTransaksiTab
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.DepotRole
import com.example.util.GoogleSignInHelper
import com.example.util.KaryawanScopeHelper
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlin.math.absoluteValue
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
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
    val context = LocalContext.current
    val toyaColors = MaterialTheme.toyaColors
    val borderColor = MaterialTheme.colorScheme.outlineVariant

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
    val syncState by viewModel.realtimeSyncState.collectAsStateWithLifecycle()
    val depotProfile by viewModel.depotProfile.collectAsStateWithLifecycle()

    val effectiveIsKaryawan = isKaryawan ?: vmIsKaryawan
    val effectiveActiveKaryawan = activeKaryawan ?: vmActiveKaryawan
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = selectedTab.coerceIn(0, 1), pageCount = { 2 })

    var showSyncInfoSheet by remember { mutableStateOf(false) }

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
            val customerTxs = activeTxByCustomer[p.id] ?: emptyList()
            val unpaidNotes = customerTxs.filter {
                it.transaksi.status.equals("Kasbon", ignoreCase = true)
            }
            val unpaidSum = unpaidNotes.sumOf { it.transaksi.remainingKasbonAmount() }
            val hasSettledKasbonNote = customerTxs.any { detail ->
                val tx = detail.transaksi
                tx.status.equals("Lunas", ignoreCase = true) &&
                    tx.tanggalBayar != null &&
                    tx.tanggalBayar != tx.tanggal
            }
            val effectiveKasbon = when {
                unpaidNotes.isNotEmpty() -> unpaidSum
                hasSettledKasbonNote -> 0.0
                else -> p.sisa_kasbon
            }
            p.id to effectiveKasbon
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .testTag("transaksi_screen")
    ) {
        // Shared Sticky Header (Tema Aqua Clean)
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .statusBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                        .wrapContentHeight()
                        .padding(horizontal = ToyaSpacing.pageHorizontal, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Baris Judul & Status Sinkronisasi
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.tx_header_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.tx_header_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        RealtimeSyncStatusPill(
                            syncState = syncState,
                            compact = true,
                            onClick = {
                                if (onOpenSyncInfoSheet != null) {
                                    onOpenSyncInfoSheet()
                                } else {
                                    showSyncInfoSheet = true
                                }
                            },
                            modifier = Modifier.testTag("transaksi_sync_pill")
                        )
                    }

                    // Segmented Tab Switcher (Catat Nota vs Riwayat) — tinggi eksplisit agar tidak meregang
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = toyaColors.surfaceContainerLow,
                        border = BorderStroke(1.dp, borderColor),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Tab 0: Catat Nota
                            val isTab0 = pagerState.currentPage == 0
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = if (isTab0) toyaColors.surfaceContainerLowest else Color.Transparent,
                                border = if (isTab0) BorderStroke(1.dp, borderColor) else null,
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(ToyaRadius.pill))
                                    .clickable {
                                        transaksiViewModel.setTransaksiTab(0)
                                        coroutineScope.launch { pagerState.animateScrollToPage(0) }
                                    }
                                    .semantics {
                                        this.selected = isTab0
                                        this.role = Role.Tab
                                    }
                                    .testTag("tab_catat_penjualan")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.PointOfSale,
                                        contentDescription = null,
                                        tint = if (isTab0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.tx_tab_catat_nota),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isTab0) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isTab0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Tab 1: Riwayat
                            val isTab1 = pagerState.currentPage == 1
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = if (isTab1) toyaColors.surfaceContainerLowest else Color.Transparent,
                                border = if (isTab1) BorderStroke(1.dp, borderColor) else null,
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(ToyaRadius.pill))
                                    .clickable {
                                        transaksiViewModel.setTransaksiTab(1)
                                        coroutineScope.launch { pagerState.animateScrollToPage(1) }
                                    }
                                    .semantics {
                                        this.selected = isTab1
                                        this.role = Role.Tab
                                    }
                                    .testTag("tab_riwayat_penjualan")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.ReceiptLong,
                                        contentDescription = null,
                                        tint = if (isTab1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.tx_tab_riwayat_count, activeTransaksiCount),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = ToyaNumericFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = if (isTab1) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isTab1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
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
                        isKaryawan = effectiveIsKaryawan,
                        activeKaryawan = effectiveActiveKaryawan
                    )
                }
            }
        }
    }

    if (showSyncInfoSheet) {
        val currentUser = Firebase.auth.currentUser
        val currentUserId = currentUser?.uid
        val isConfirmedOwner = !effectiveIsKaryawan &&
            syncState.role == DepotRole.OWNER &&
            depotProfile.hasConfiguredDepotName()
        val canSwitchToStaffWaiting = currentUser != null && !isConfirmedOwner
        ToyaSyncInfoBottomSheet(
            syncState = syncState,
            isOfflineLocalMode = isOfflineMode,
            onDismiss = { showSyncInfoSheet = false },
            onSyncNow = {
                currentUserId?.let { uid ->
                    viewModel.syncToCloud(context, uid)
                }
            },
            onForcePushAll = if (currentUserId != null) {
                { viewModel.forcePushAllLocalToCloud(context, currentUserId) }
            } else null,
            onConnectGoogleAccount = null,
            onNavigateToSettings = if (!effectiveIsKaryawan) {
                {
                    showSyncInfoSheet = false
                    viewModel.navigateTo(com.example.viewmodel.ToyaScreen.SETTINGS)
                }
            } else null,
            onSwitchToStaffWaiting = if (canSwitchToStaffWaiting) {
                {
                    showSyncInfoSheet = false
                    viewModel.switchToStaffWaitingMode()
                }
            } else null
        )
    }
}
