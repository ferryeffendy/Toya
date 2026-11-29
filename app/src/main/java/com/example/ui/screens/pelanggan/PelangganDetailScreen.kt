package com.example.ui.screens.pelanggan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.entity.KasbonLog
import com.example.data.entity.Kurir
import com.example.data.entity.TransaksiDetail
import com.example.ui.theme.ToyaBreakpoint
import com.example.util.CrmFollowUpHelper
import com.example.util.CustomerSpendStats
import com.example.util.KaryawanScopeHelper
import com.example.util.KasbonReconcileHelper
import com.example.viewmodel.PelangganUiModel
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch

/**
 * Layar penuh modal Detail Pelanggan dengan TopAppBar + tombol kembali yang jelas
 * dan 3 tab ringkas (Ringkasan, Kasbon, Riwayat) agar daftar riwayat dapat digulir
 * tanpa konflik gestur geser bottom sheet.
 */
@Composable
fun PelangganDetailScreen(
    pelangganUiModel: PelangganUiModel,
    customerTransactions: List<TransaksiDetail>,
    kasbonLogs: List<KasbonLog>,
    stats: CustomerSpendStats?,
    kurirList: List<Kurir> = emptyList(),
    kurirById: Map<Int, String> = emptyMap(),
    onDismiss: () -> Unit,
    onPesanGalon: () -> Unit,
    onBayarKasbon: () -> Unit,
    onEdit: () -> Unit,
    onPrintTagihan: () -> Unit,
    onShareTagihan: () -> Unit,
    onWhatsAppFollowUp: (() -> Unit)? = null,
    onAddContactPhone: (() -> Unit)? = null,
    lastContactedMillis: Long? = null,
    isPassiveContext: Boolean = false,
    onMarkContacted: (Int) -> Unit = {},
    onClearContacted: (Int) -> Unit = {},
    depotName: String? = null,
    initialTabIndex: Int = 0
) {
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }

    LaunchedEffect(visibleState.currentState, visibleState.targetState) {
        if (!visibleState.targetState && !visibleState.currentState) {
            onDismiss()
        }
    }

    val requestAnimatedDismiss: () -> Unit = {
        visibleState.targetState = false
    }

    Dialog(
        onDismissRequest = requestAnimatedDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(enabled = visibleState.targetState) {
            requestAnimatedDismiss()
        }
        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                slideInHorizontally(
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    initialOffsetX = { fullWidth -> (fullWidth * 0.08f).toInt() }
                ),
            exit = fadeOut(animationSpec = tween(170, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(
                    animationSpec = tween(170, easing = FastOutSlowInEasing),
                    targetOffsetX = { fullWidth -> (fullWidth * 0.08f).toInt() }
                ),
            modifier = Modifier.fillMaxSize()
        ) {
            PelangganDetailContent(
                pelangganUiModel = pelangganUiModel,
                customerTransactions = customerTransactions,
                kasbonLogs = kasbonLogs,
                stats = stats,
                kurirList = kurirList,
                kurirById = kurirById,
                onBack = requestAnimatedDismiss,
                onPesanGalon = onPesanGalon,
                onBayarKasbon = onBayarKasbon,
                onEdit = onEdit,
                onPrintTagihan = onPrintTagihan,
                onShareTagihan = onShareTagihan,
                onWhatsAppFollowUp = onWhatsAppFollowUp,
                onAddContactPhone = onAddContactPhone,
                lastContactedMillis = lastContactedMillis,
                isPassiveContext = isPassiveContext,
                onMarkContacted = onMarkContacted,
                onClearContacted = onClearContacted,
                depotName = depotName,
                initialTabIndex = initialTabIndex
            )
        }
    }
}

/**
 * Konten utama layar penuh Detail Pelanggan (stateless terhadap sumber data) yang dapat
 * ditampilkan di dalam modal penuh maupun langsung di dalam uji UI Compose.
 */
@Composable
fun PelangganDetailContent(
    pelangganUiModel: PelangganUiModel,
    customerTransactions: List<TransaksiDetail>,
    kasbonLogs: List<KasbonLog>,
    stats: CustomerSpendStats?,
    kurirList: List<Kurir> = emptyList(),
    kurirById: Map<Int, String> = emptyMap(),
    onBack: () -> Unit,
    onPesanGalon: () -> Unit,
    onBayarKasbon: () -> Unit,
    onEdit: () -> Unit,
    onPrintTagihan: () -> Unit,
    onShareTagihan: () -> Unit,
    onWhatsAppFollowUp: (() -> Unit)? = null,
    onAddContactPhone: (() -> Unit)? = null,
    lastContactedMillis: Long? = null,
    isPassiveContext: Boolean = false,
    onMarkContacted: (Int) -> Unit = {},
    onClearContacted: (Int) -> Unit = {},
    depotName: String? = null,
    initialTabIndex: Int = 0,
    isEmbeddedPane: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val pelanggan = pelangganUiModel.pelanggan
    val cleanAlamat = remember(pelanggan.alamat) {
        KaryawanScopeHelper.cleanPelangganAlamat(pelanggan.alamat)
    }
    val pagerState = rememberPagerState(
        initialPage = initialTabIndex.coerceIn(0, 2),
        pageCount = { 3 }
    )
    val coroutineScope = rememberCoroutineScope()

    val sortedTxs = remember(customerTransactions) {
        customerTransactions
            .filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
            .sortedByDescending { it.transaksi.tanggal }
    }
    val sortedLogs = remember(kasbonLogs) {
        kasbonLogs.sortedByDescending { it.tanggal }
    }
    val unpaidNotesCount = remember(sortedTxs) {
        sortedTxs.count { it.transaksi.status.equals("Kasbon", ignoreCase = true) }
    }
    val kurirName = remember(pelanggan.id_kurir_langganan, kurirById, kurirList) {
        pelanggan.id_kurir_langganan?.let { kid ->
            kurirById[kid] ?: kurirList.find { it.id == kid }?.nama?.takeIf { it.isNotBlank() }
        }
    }
    val loyaltyTier = remember(stats, pelangganUiModel.crmPrediction) {
        CrmFollowUpHelper.classifyLoyaltyTier(
            totalOrderAllTime = stats?.totalOrder ?: 0,
            totalGalonAllTime = stats?.totalGalon ?: 0,
            prediction = pelangganUiModel.crmPrediction
        )
    }

    val triggerWhatsApp: () -> Unit = {
        if (onWhatsAppFollowUp != null) {
            onWhatsAppFollowUp()
        } else {
            val followUpCtx = CrmFollowUpHelper.resolveFollowUpContext(
                prediction = pelangganUiModel.crmPrediction,
                isPassiveTab = isPassiveContext
            )
            val passiveDays = if (isPassiveContext || CrmFollowUpHelper.isChurnRiskPrediction(pelangganUiModel.crmPrediction)) {
                CrmFollowUpHelper.calculatePassiveDays(stats?.lastOrderMillis)
            } else null
            val msg = CrmFollowUpHelper.buildContextualWhatsAppMessage(
                customerName = pelanggan.nama,
                prediction = pelangganUiModel.crmPrediction,
                followUpContext = followUpCtx,
                passiveDays = passiveDays,
                depotName = depotName,
                sisaKasbon = pelanggan.sisa_kasbon
            )
            CrmFollowUpHelper.launchWhatsAppFollowUp(
                context = context,
                pelanggan = pelanggan,
                message = msg,
                onMarkContacted = { onMarkContacted(pelanggan.id) }
            )
        }
    }

    val hasDebt = pelanggan.sisa_kasbon > KasbonReconcileHelper.KASBON_EPSILON || unpaidNotesCount > 0

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .then(if (isEmbeddedPane) Modifier else Modifier.imePadding())
            .testTag("pelanggan_detail_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            PelangganDetailTopBar(
                customerName = pelanggan.nama,
                onBack = onBack,
                onEdit = onEdit,
                isEmbeddedPane = isEmbeddedPane
            )
        },
        bottomBar = {
            PelangganDetailBottomActionBar(
                hasDebt = hasDebt,
                onPesanGalon = onPesanGalon,
                onBayarKasbon = onBayarKasbon,
                isEmbeddedPane = isEmbeddedPane
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PelangganDetailProfileHeader(
                pelangganUiModel = pelangganUiModel,
                cleanAlamat = cleanAlamat,
                stats = stats,
                unpaidNotesCount = unpaidNotesCount,
                transactionCount = sortedTxs.size,
                selectedTabIndex = pagerState.currentPage,
                onSelectTab = { targetIndex ->
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(targetIndex.coerceIn(0, 2))
                    }
                }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                    .fillMaxWidth()
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                alpha = (1f - (pageOffset.absoluteValue * 0.35f)).coerceIn(0.5f, 1f)
                                val pageScale = (1f - (pageOffset.absoluteValue * 0.04f)).coerceIn(0.96f, 1f)
                                scaleX = pageScale
                                scaleY = pageScale
                            }
                    ) {
                        when (page) {
                            0 -> PelangganDetailRingkasanTab(
                                pelangganUiModel = pelangganUiModel,
                                cleanAlamat = cleanAlamat,
                                kurirName = kurirName,
                                loyaltyTier = loyaltyTier,
                                lastContactedMillis = lastContactedMillis,
                                isPassiveContext = isPassiveContext,
                                onWhatsAppClick = triggerWhatsApp,
                                onEdit = onEdit,
                                onPesanGalon = onPesanGalon,
                                onAddContactPhone = onAddContactPhone,
                                onMarkContacted = onMarkContacted,
                                onClearContacted = onClearContacted
                            )
                            1 -> PelangganDetailKasbonTab(
                                sisaKasbon = pelanggan.sisa_kasbon,
                                unpaidNotesCount = unpaidNotesCount,
                                sortedLogs = sortedLogs,
                                onBayarKasbon = onBayarKasbon,
                                onCatatKasbon = onPesanGalon,
                                onPrintTagihan = onPrintTagihan,
                                onShareTagihan = onShareTagihan
                            )
                            else -> PelangganDetailRiwayatTab(
                                sortedTxs = sortedTxs,
                                stats = stats,
                                estimatedIntervalDays = pelangganUiModel.estimatedIntervalDays,
                                avgGallonsPerOrder = pelangganUiModel.crmPrediction.avgGallonsPerOrder
                            )
                        }
                    }
                }
            }
        }
    }
}
