package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Pengeluaran
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.DashboardTdsSnapshot
import com.example.ui.components.DepotProfileEditSheet
import com.example.ui.components.QuickTdsInputDialog
import com.example.ui.components.ToyaConfirmDialog
import com.example.ui.components.ToyaSyncInfoBottomSheet
import com.example.ui.icons.*
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.util.DepotRole
import com.example.util.FormatUtils
import com.example.util.GoogleSignInHelper
import com.example.util.KaryawanScopeHelper
import com.example.util.LaporanFinanceCalculator
import com.example.util.RealtimeSyncState
import com.example.util.RoMembraneCalculator
import com.example.viewmodel.DashboardSummaryUiState
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.PelangganUiModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.PerawatanViewModel
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlin.math.roundToInt

@Composable
internal fun rememberDashboardOverrideSummaryState(
    viewModel: ToyaViewModel,
    transaksiViewModel: TransaksiViewModel,
    pelangganViewModel: PelangganViewModel,
    laporanViewModel: LaporanViewModel,
    transaksiList: List<TransaksiDetail>?,
    pelangganList: List<Pelanggan>?,
    pengeluaranList: List<Pengeluaran>?,
    pelangganUiModels: List<PelangganUiModel>?,
    scopedPelangganUiModelsFromVm: List<PelangganUiModel>,
    isKaryawan: Boolean,
    activeKaryawan: Kurir?,
    currentDateTick: Long
): DashboardSummaryUiState {
    val scopedTransactionsFromVm by transaksiViewModel.scopedTransaksi.collectAsStateWithLifecycle()
    val scopedPelangganFromVm by pelangganViewModel.scopedPelanggan.collectAsStateWithLifecycle()
    val allKasbonLogsFromVm by pelangganViewModel.allKasbonLogs.collectAsStateWithLifecycle()
    val scopedPengeluaranFromVm by laporanViewModel.scopedPengeluaran.collectAsStateWithLifecycle()
    val allProdukFromVm by viewModel.allProduk.collectAsStateWithLifecycle()
    val allKurirFromVm by viewModel.allKurir.collectAsStateWithLifecycle()
    val activeKaryawanFromVm by viewModel.activeKaryawan.collectAsStateWithLifecycle()

    val effectiveActiveKaryawan = activeKaryawan ?: activeKaryawanFromVm
    val rawTransaksiList = transaksiList ?: scopedTransactionsFromVm
    val rawPelangganList = pelangganList ?: scopedPelangganFromVm
    val roleScopedTransaksiList = remember(rawTransaksiList, isKaryawan, effectiveActiveKaryawan) {
        KaryawanScopeHelper.filterTransaksiForRole(rawTransaksiList, isKaryawan, effectiveActiveKaryawan)
    }
    val roleScopedPelangganList = remember(rawPelangganList, isKaryawan, effectiveActiveKaryawan) {
        KaryawanScopeHelper.filterPelangganForRole(rawPelangganList, isKaryawan, effectiveActiveKaryawan)
    }
    val effectiveTransaksiList = remember(roleScopedTransaksiList) {
        roleScopedTransaksiList.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
    }
    val effectivePelangganList = remember(roleScopedPelangganList) {
        roleScopedPelangganList.filter { !KaryawanScopeHelper.isSoftDeletedPelanggan(it) }
    }
    val effectivePengeluaranList = if (isKaryawan) emptyList() else (pengeluaranList ?: scopedPengeluaranFromVm)

    val todayStart = remember(currentDateTick) { FormatUtils.getStartOfDay() }
    val todayEnd = remember(todayStart) { FormatUtils.getEndOfDay(todayStart) }

    val todayTransactions = remember(effectiveTransaksiList, todayStart, todayEnd) {
        effectiveTransaksiList.filter { it.transaksi.tanggal in todayStart..todayEnd }
    }
    val ownedPelangganIds = remember(effectivePelangganList) {
        effectivePelangganList.mapTo(hashSetOf()) { it.id }
    }
    val karyawanMetrics = remember(
        rawTransaksiList,
        effectiveActiveKaryawan,
        currentDateTick,
        allKasbonLogsFromVm,
        ownedPelangganIds,
        isKaryawan
    ) {
        KaryawanScopeHelper.summarizeKaryawanDashboardMetrics(
            transaksiList = rawTransaksiList,
            activeKurir = effectiveActiveKaryawan,
            kasbonLogs = allKasbonLogsFromVm,
            ownedPelangganIds = ownedPelangganIds,
            isKaryawan = isKaryawan
        )
    }
    val todaySummary = remember(
        roleScopedTransaksiList,
        effectivePengeluaranList,
        allKasbonLogsFromVm,
        effectivePelangganList,
        todayStart,
        todayEnd
    ) {
        LaporanFinanceCalculator.summarizePeriod(
            allTransaksi = roleScopedTransaksiList,
            allPengeluaran = effectivePengeluaranList,
            allKasbonLogs = allKasbonLogsFromVm,
            allPelanggan = effectivePelangganList,
            startTime = todayStart,
            endTime = todayEnd
        )
    }
    val effectiveUiModels = remember(
        pelangganUiModels,
        scopedPelangganUiModelsFromVm,
        effectivePelangganList,
        effectiveTransaksiList
    ) {
        pelangganUiModels
            ?: if (pelangganList == null && transaksiList == null) {
                scopedPelangganUiModelsFromVm
            } else {
                pelangganViewModel.getPelangganUiModels(effectivePelangganList, effectiveTransaksiList)
            }
    }
    return remember(
        todaySummary,
        todayTransactions,
        effectiveUiModels,
        effectivePelangganList,
        roleScopedTransaksiList,
        allKurirFromVm,
        allProdukFromVm,
        karyawanMetrics,
        allKasbonLogsFromVm,
        isKaryawan
    ) {
        val ownerMarginInt = if (todaySummary.totalKasMasuk > 0.0) {
            todaySummary.marginLabaPersen.roundToInt().coerceIn(0, 100)
        } else {
            0
        }
        val marginPercentText = LaporanFinanceCalculator.formatDashboardMarginPercent(
            totalKasMasuk = todaySummary.totalKasMasuk,
            marginLabaPersen = todaySummary.marginLabaPersen
        )
        val (overrideMonthGalon, overrideProjectedGalon) = LaporanFinanceCalculator.calculateMonthlyGallonProjection(
            allTransaksi = effectiveTransaksiList
        )
        val overrideSevenDayTrend = LaporanFinanceCalculator.buildSevenDayDashboardTrend(
            allTransaksi = roleScopedTransaksiList,
            allKasbonLogs = if (isKaryawan) emptyList() else allKasbonLogsFromVm
        )
        DashboardSummaryUiState(
            todayKasMasuk = todaySummary.totalKasMasuk,
            todayLabaBersih = todaySummary.labaBersih,
            todayPengeluaran = todaySummary.totalPengeluaran,
            ownerMarginPercent = ownerMarginInt,
            marginPercentText = marginPercentText,
            todayGallons = todayTransactions.sumOf { it.transaksi.jumlah },
            todayOrderCount = todayTransactions.size,
            monthGallons = overrideMonthGalon,
            projectedMonthGallons = overrideProjectedGalon,
            totalPiutangAktif = effectiveUiModels
                .asSequence()
                .filter { !KaryawanScopeHelper.isSoftDeletedPelanggan(it.pelanggan) }
                .sumOf { it.pelanggan.sisa_kasbon.coerceAtLeast(0.0) },
            customerCountText = FormatUtils.formatNumber(effectivePelangganList.size),
            activeKurirCount = allKurirFromVm.count { !it.isDeleted && it.akses_aktif },
            produkCount = allProdukFromVm.size,
            activeTransaksiCount = effectiveTransaksiList.size,
            activePelangganCount = effectivePelangganList.size,
            karyawanMetrics = karyawanMetrics,
            sevenDayTrend = overrideSevenDayTrend
        )
    }
}

@Composable
internal fun DashboardDialogsAndSheetsHost(
    showQuickTdsDialog: Boolean,
    onDismissQuickTdsDialog: () -> Unit,
    showKaryawanSignOutDialog: Boolean,
    onDismissKaryawanSignOutDialog: () -> Unit,
    showSyncInfoSheet: Boolean,
    onDismissSyncInfoSheet: () -> Unit,
    showDepotProfileSheet: Boolean,
    onDismissDepotProfileSheet: () -> Unit,
    isKaryawan: Boolean,
    isOfflineMode: Boolean,
    isBusyAction: Boolean,
    tdsSnapshot: DashboardTdsSnapshot,
    syncState: RealtimeSyncState,
    depotProfile: DepotProfile,
    onSignOut: (() -> Unit)?,
    onOpenSyncInfoSheet: (() -> Unit)?,
    onNavigateToSettings: () -> Unit,
    onGoogleLinked: () -> Unit,
    context: Context,
    haptic: HapticFeedback,
    effectiveCredentialManager: CredentialManager,
    coroutineScope: CoroutineScope,
    viewModel: ToyaViewModel,
    perawatanViewModel: PerawatanViewModel
) {
    if (showQuickTdsDialog && !isKaryawan) {
        val roSnapshot by perawatanViewModel.roMembraneUiState.collectAsStateWithLifecycle()
        val initialBaku = tdsSnapshot.tdsBakuPpm?.let { RoMembraneCalculator.formatDecimalId(it, 0) }
            ?: roSnapshot.tdsBakuInput
        val initialJadi = tdsSnapshot.tdsJadiPpm?.let { RoMembraneCalculator.formatDecimalId(it, 1) }
            ?: roSnapshot.tdsJadiInput
        QuickTdsInputDialog(
            initialTdsBaku = initialBaku,
            initialTdsJadi = initialJadi,
            onDismiss = onDismissQuickTdsDialog,
            onSaveQuickTds = { bakuRaw, jadiRaw ->
                perawatanViewModel.recordQuickTdsFromDashboard(
                    tdsBakuRaw = bakuRaw,
                    tdsJadiRaw = jadiRaw,
                    onSuccess = onDismissQuickTdsDialog
                )
            },
            onOpenFullCalculator = {
                onDismissQuickTdsDialog()
                perawatanViewModel.openPerawatanCekMembran()
            }
        )
    }

    if (showKaryawanSignOutDialog && onSignOut != null) {
        val pendingCount = syncState.pendingCount
        var isFlushingBeforeExit by remember { mutableStateOf(false) }
        ToyaConfirmDialog(
            title = if (pendingCount > 0) {
                stringResource(R.string.sign_out_pending_warning_title, pendingCount)
            } else {
                stringResource(R.string.dashboard_staff_sign_out_title)
            },
            message = if (pendingCount > 0) {
                stringResource(R.string.sign_out_pending_warning_msg, pendingCount)
            } else {
                stringResource(R.string.dashboard_staff_sign_out_message)
            },
            confirmLabel = if (pendingCount > 0) {
                stringResource(R.string.sign_out_btn_force_exit)
            } else {
                stringResource(R.string.action_sign_out)
            },
            isDestructive = true,
            confirmEnabled = !isFlushingBeforeExit,
            icon = IconixtoIcons.Linear.Logout,
            onDismiss = {
                if (!isFlushingBeforeExit) {
                    onDismissKaryawanSignOutDialog()
                }
            },
            onConfirm = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onDismissKaryawanSignOutDialog()
                onSignOut()
            },
            bodyContent = if (pendingCount > 0) {
                {
                    OutlinedButton(
                        onClick = { viewModel.exportEmergencyBackupJson(context) },
                        enabled = !isFlushingBeforeExit,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_staff_sign_out_backup_json")
                    ) {
                        Text(
                            text = stringResource(R.string.sign_out_btn_backup_json),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        onClick = {
                            isFlushingBeforeExit = true
                            viewModel.flushPendingBeforeSignOut { remaining ->
                                isFlushingBeforeExit = false
                                if (remaining == 0) {
                                    onDismissKaryawanSignOutDialog()
                                    onSignOut()
                                } else {
                                    viewModel.showSnackbar(
                                        context.getString(R.string.sign_out_flush_failed_snackbar, remaining)
                                    )
                                }
                            }
                        },
                        enabled = !isFlushingBeforeExit,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_staff_sign_out_sync_first")
                    ) {
                        if (isFlushingBeforeExit) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.sign_out_flushing_pending_msg))
                        } else {
                            Text(
                                text = stringResource(R.string.sign_out_btn_sync_and_exit),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else null
        )
    }

    if (showSyncInfoSheet && onOpenSyncInfoSheet == null) {
        val currentUser = Firebase.auth.currentUser
        val currentUserId = currentUser?.uid
        val isConfirmedOwner = !isKaryawan &&
            syncState.role == DepotRole.OWNER &&
            depotProfile.hasConfiguredDepotName()
        val canSwitchToStaffWaiting = !isOfflineMode && currentUser != null && !isConfirmedOwner
        ToyaSyncInfoBottomSheet(
            syncState = syncState,
            isOfflineLocalMode = isOfflineMode,
            onDismiss = onDismissSyncInfoSheet,
            onSyncNow = {
                currentUserId?.let { uid ->
                    viewModel.syncToCloud(context, uid)
                }
            },
            onForcePushAll = if (!isOfflineMode && currentUserId != null) {
                {
                    viewModel.forcePushAllLocalToCloud(context, currentUserId)
                }
            } else {
                null
            },
            onConnectGoogleAccount = if (isOfflineMode) {
                {
                    GoogleSignInHelper.signIn(
                        context = context,
                        credentialManager = effectiveCredentialManager,
                        coroutineScope = coroutineScope,
                        onLoadingChange = {},
                        onSuccess = onGoogleLinked,
                        onError = { msg -> viewModel.showSnackbar(msg) }
                    )
                }
            } else {
                null
            },
            onNavigateToSettings = if (!isKaryawan) {
                {
                    onDismissSyncInfoSheet()
                    onNavigateToSettings()
                }
            } else {
                null
            },
            onSwitchToStaffWaiting = if (canSwitchToStaffWaiting) {
                {
                    onDismissSyncInfoSheet()
                    viewModel.switchToStaffWaitingMode()
                }
            } else {
                null
            },
            onRetryFailedItems = if (!isOfflineMode && syncState.failedCount > 0) {
                { viewModel.retryFailedSyncItems() }
            } else {
                null
            },
            onDismissFailedItems = if (!isOfflineMode && syncState.failedCount > 0) {
                { viewModel.dismissFailedSyncItems() }
            } else {
                null
            }
        )
    }

    if (showDepotProfileSheet) {
        val isOwnerProfile = !isKaryawan && depotProfile.isOwnerRole()
        DepotProfileEditSheet(
            profile = depotProfile,
            isOwner = isOwnerProfile,
            isSaving = isBusyAction,
            onDismiss = onDismissDepotProfileSheet,
            onSave = { owner, depot, phone, addr, footer ->
                viewModel.saveDepotProfile(
                    ownerName = owner,
                    depotName = depot,
                    phoneNumber = phone,
                    address = addr,
                    receiptFooter = footer,
                    onComplete = { ok ->
                        if (ok) {
                            onDismissDepotProfileSheet()
                        }
                    }
                )
            }
        )
    }
}
