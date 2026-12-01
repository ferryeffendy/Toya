package com.example.ui.navigation

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.FinWiseSheetSurface
import com.example.ui.components.FloatingBottomNav
import com.example.ui.components.RealtimeSyncStatusPill
import com.example.ui.components.ReceiptDialog
import com.example.ui.components.ToyaBusyStatusBanner
import com.example.ui.components.ToyaGlobalSyncErrorBanner
import com.example.ui.components.ToyaHelpCapsuleButton
import com.example.ui.components.ToyaSettingsCapsuleButton
import com.example.ui.components.ToyaSyncInfoBottomSheet
import com.example.ui.components.ToyaTopBarIconButton
import com.example.ui.components.rememberIsImeVisible
import com.example.ui.icons.ArrowBack
import com.example.ui.icons.CheckCircle
import com.example.ui.icons.CloudDone
import com.example.ui.icons.ErrorOutline
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.WarningAmber
import com.example.ui.screens.RevokedAccessDialog
import com.example.ui.screens.RoleConfirmationDialog
import com.example.ui.screens.SessionPreparingDialog
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaElevation
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.toyaColors
import com.example.util.AppLogger
import com.example.util.DepotRole
import com.example.util.GoogleSignInHelper
import com.example.util.SyncConnectionStatus
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.PerawatanViewModel
import com.example.viewmodel.ToyaScreen
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

/**
 * Kerangka utama sesi TOYA yang mengelola chrome adaptif (NavigationRail/FloatingBottomNav),
 * TopAppBar, SnackbarHost, gerbang akses peran/revoked, dialog struk, dan bottom sheet sinkronisasi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToyaAppShell(
    viewModel: ToyaViewModel,
    transaksiViewModel: TransaksiViewModel,
    pelangganViewModel: PelangganViewModel,
    laporanViewModel: LaporanViewModel,
    perawatanViewModel: PerawatanViewModel,
    auth: FirebaseAuth,
    activeUser: FirebaseUser?,
    isOfflineMode: Boolean,
    credentialManager: CredentialManager,
    onExitOfflineToAuth: () -> Unit,
    onGoogleLinked: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val receiptDialogData by transaksiViewModel.receiptDialog.collectAsStateWithLifecycle()
    val snackbarEvent by viewModel.snackbarEvent.collectAsStateWithLifecycle()
    val isKaryawan by viewModel.isKaryawan.collectAsStateWithLifecycle()
    val isBusyAction by viewModel.isBusyAction.collectAsStateWithLifecycle()
    val busyActionMessage by viewModel.busyActionMessage.collectAsStateWithLifecycle()
    val syncState by viewModel.realtimeSyncState.collectAsStateWithLifecycle()
    val depotProfile by viewModel.depotProfile.collectAsStateWithLifecycle()
    val appPreferences by viewModel.appPreferences.collectAsStateWithLifecycle()
    var showSyncInfoSheet by remember { mutableStateOf(false) }

    val signOutAndClear: () -> Unit = remember(viewModel, credentialManager, auth) {
        {
            coroutineScope.launch {
                viewModel.clearLocalDataForLogout()
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    AppLogger.w("ToyaAppShell", "Failed to clear credential state on sign out", e)
                }
                auth.signOut()
            }
        }
    }

    if (syncState.isSwitchingOwner) {
        SessionPreparingDialog()
    }

    if (!isOfflineMode && syncState.status == SyncConnectionStatus.REVOKED) {
        RevokedAccessDialog(
            ownerEmail = syncState.ownerEmail,
            onSignOut = signOutAndClear
        )
    }

    if (!isOfflineMode && syncState.status == SyncConnectionStatus.AWAITING_ROLE_CONFIRMATION) {
        RoleConfirmationDialog(
            userEmail = activeUser?.email.orEmpty(),
            onRecheckStaffLink = { onDone ->
                viewModel.recheckStaffConnection(onDone)
            },
            onConfirmAsOwner = {
                viewModel.confirmAsNewOwner()
            },
            onSignOut = signOutAndClear
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarEvent) {
        snackbarEvent?.let { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.actionLabel,
                withDismissAction = event.actionLabel != null,
                duration = if (event.isLongDuration || event.actionLabel != null) {
                    SnackbarDuration.Long
                } else {
                    SnackbarDuration.Short
                }
            )
            viewModel.clearSnackbar()
            if (result == SnackbarResult.ActionPerformed) {
                event.onAction?.invoke()
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedWidth = maxWidth >= ToyaBreakpoint.mediumMax
        val isShortHeight = maxHeight < ToyaBreakpoint.shortHeightMax
        val showNavRail = isExpandedWidth &&
            (isOfflineMode ||
                (syncState.status != SyncConnectionStatus.REVOKED &&
                    syncState.status != SyncConnectionStatus.AWAITING_ROLE_CONFIRMATION))

        val extendedColors = MaterialTheme.toyaColors
        Row(modifier = Modifier.fillMaxSize()) {
            if (showNavRail) {
                ToyaNavigationRail(
                    currentScreen = currentScreen,
                    isKaryawan = isKaryawan,
                    onNavigate = { viewModel.navigateTo(it) }
                )
            }

            Scaffold(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = {
                    ToyaSnackbarHost(
                        snackbarHostState = snackbarHostState,
                        currentScreen = currentScreen
                    )
                },
                contentWindowInsets = if (showNavRail) {
                    ScaffoldDefaults.contentWindowInsets.only(
                        WindowInsetsSides.Vertical + WindowInsetsSides.End
                    )
                } else {
                    ScaffoldDefaults.contentWindowInsets
                },
                topBar = {
                    if (currentScreen != ToyaScreen.DASHBOARD) {
                        ToyaSecondaryTopBar(
                            currentScreen = currentScreen,
                            isKaryawan = isKaryawan,
                            isShortHeight = isShortHeight,
                            showNavRail = showNavRail,
                            syncState = syncState,
                            showHelpBadge = !appPreferences.hasCompletedFirstRunTour,
                            onNavigateBack = { viewModel.navigateBack() },
                            onOpenSyncInfo = { showSyncInfoSheet = true },
                            onOpenHelp = { viewModel.navigateTo(ToyaScreen.HELP_CENTER) },
                            onOpenSettings = { viewModel.navigateTo(ToyaScreen.SETTINGS) }
                        )
                    }
                },
                bottomBar = {
                    val isImeVisible = rememberIsImeVisible()
                    val showBottomBar = !showNavRail &&
                        !isImeVisible &&
                        (isOfflineMode ||
                            (syncState.status != SyncConnectionStatus.REVOKED &&
                                syncState.status != SyncConnectionStatus.AWAITING_ROLE_CONFIRMATION))
                    AnimatedVisibility(
                        visible = showBottomBar,
                        enter = fadeIn(tween(180)) + expandVertically(expandFrom = Alignment.Bottom),
                        exit = fadeOut(tween(140)) + shrinkVertically(shrinkTowards = Alignment.Bottom)
                    ) {
                        val bottomItems = remember(isKaryawan) {
                            ToyaNavIcons.bottomDestinations(isKaryawan)
                        }
                        FloatingBottomNav(
                            destinations = bottomItems,
                            currentScreen = currentScreen,
                            onDestinationSelected = { dest ->
                                if (dest.screen == ToyaScreen.TRANSAKSI) {
                                    transaksiViewModel.setTransaksiTab(0)
                                }
                                if (currentScreen != dest.screen) {
                                    viewModel.navigateTo(dest.screen)
                                }
                            },
                            modifier = Modifier.testTag("main_floating_bottom_navigation")
                        )
                    }
                },
            ) { innerPadding ->
                val layoutDirection = LocalLayoutDirection.current
                val isDashboard = currentScreen == ToyaScreen.DASHBOARD
                val effectivePadding = if (isDashboard) {
                    PaddingValues(
                        start = innerPadding.calculateStartPadding(layoutDirection),
                        end = innerPadding.calculateEndPadding(layoutDirection),
                        top = 0.dp,
                        bottom = innerPadding.calculateBottomPadding()
                    )
                } else {
                    innerPadding
                }
                val bodyContent: @Composable () -> Unit = {
                    Column(modifier = Modifier.fillMaxSize()) {
                        ToyaBusyStatusBanner(
                            isBusy = isBusyAction,
                            message = busyActionMessage,
                            modifier = if (isDashboard) Modifier.statusBarsPadding() else Modifier
                        )
                        AnimatedVisibility(
                            visible = !isOfflineMode &&
                                !isDashboard &&
                                (syncState.status == SyncConnectionStatus.ERROR || syncState.failedCount > 0) &&
                                activeUser != null,
                            enter = fadeIn(tween(180)) + expandVertically(),
                            exit = fadeOut(tween(160)) + shrinkVertically()
                        ) {
                            ToyaGlobalSyncErrorBanner(
                                pendingCount = syncState.pendingCount,
                                failedCount = syncState.failedCount,
                                onRetry = {
                                    if (syncState.failedCount > 0) {
                                        viewModel.retryFailedSyncItems()
                                    } else {
                                        activeUser?.uid?.let { uid ->
                                            viewModel.syncToCloud(context, uid)
                                        }
                                    }
                                },
                                onOpenDetails = { showSyncInfoSheet = true }
                            )
                        }
                        Box(modifier = Modifier.fillMaxSize()) {
                            AppNavigation(
                                viewModel = viewModel,
                                transaksiViewModel = transaksiViewModel,
                                pelangganViewModel = pelangganViewModel,
                                laporanViewModel = laporanViewModel,
                                perawatanViewModel = perawatanViewModel,
                                auth = auth,
                                credentialManager = credentialManager,
                                isOfflineMode = isOfflineMode,
                                onExitOfflineToAuth = onExitOfflineToAuth,
                                onGoogleLinked = onGoogleLinked,
                                onOpenSyncInfoSheet = { showSyncInfoSheet = true },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(effectivePadding)
                        .consumeWindowInsets(effectivePadding)
                ) {
                    if (isDashboard) {
                        bodyContent()
                    } else {
                        FinWiseSheetSurface(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = MaterialTheme.colorScheme.background,
                            content = bodyContent
                        )
                    }
                }
            }
        }
    }

    receiptDialogData?.let { activeReceipt ->
        ReceiptDialog(
            dialogData = activeReceipt,
            depotProfile = depotProfile,
            isOwner = !isKaryawan && depotProfile.isOwnerRole(),
            preferredPrinterAddress = appPreferences.printerAddress,
            preferredPrinterName = appPreferences.printerName,
            onQuickSaveDepotProfile = { name, addr, phone, onDone ->
                viewModel.quickSaveDepotProfile(name, addr, phone, onDone)
            },
            onDismiss = { transaksiViewModel.dismissReceiptDialog() }
        )
    }

    if (showSyncInfoSheet) {
        val isConfirmedOwner = !isKaryawan &&
            syncState.role == DepotRole.OWNER &&
            depotProfile.hasConfiguredDepotName()
        val canSwitchToStaffWaiting = !isOfflineMode &&
            activeUser != null &&
            !isConfirmedOwner
        ToyaSyncInfoBottomSheet(
            syncState = syncState,
            onDismiss = { showSyncInfoSheet = false },
            onSyncNow = {
                activeUser?.uid?.let { uid ->
                    viewModel.syncToCloud(context, uid)
                }
            },
            onForcePushAll = if (!isOfflineMode && activeUser != null) {
                {
                    activeUser.uid.let { uid ->
                        viewModel.forcePushAllLocalToCloud(context, uid)
                    }
                }
            } else null,
            onNavigateToSettings = if (!isKaryawan) {
                {
                    viewModel.navigateTo(ToyaScreen.SETTINGS)
                    showSyncInfoSheet = false
                }
            } else null,
            onSwitchToStaffWaiting = if (canSwitchToStaffWaiting) {
                {
                    showSyncInfoSheet = false
                    viewModel.switchToStaffWaitingMode()
                }
            } else null,
            isOfflineLocalMode = isOfflineMode,
            onConnectGoogleAccount = if (isOfflineMode && context is Activity) {
                {
                    GoogleSignInHelper.signIn(
                        context = context,
                        credentialManager = credentialManager,
                        coroutineScope = coroutineScope,
                        onLoadingChange = {},
                        onSuccess = onGoogleLinked,
                        onError = { err -> viewModel.showSnackbar(err) }
                    )
                }
            } else null,
            onRetryFailedItems = if (!isOfflineMode && syncState.failedCount > 0) {
                { viewModel.retryFailedSyncItems() }
            } else null,
            onDismissFailedItems = if (!isOfflineMode && syncState.failedCount > 0) {
                { viewModel.dismissFailedSyncItems() }
            } else null
        )
    }
}

@Composable
private fun ToyaNavigationRail(
    currentScreen: ToyaScreen,
    isKaryawan: Boolean,
    onNavigate: (ToyaScreen) -> Unit
) {
    val extendedColors = MaterialTheme.toyaColors
    NavigationRail(
        containerColor = extendedColors.sheetSurface,
        windowInsets = NavigationRailDefaults.windowInsets,
        modifier = Modifier.testTag("main_navigation_rail")
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val railItems = remember(isKaryawan) {
                ToyaNavIcons.railDestinations(isKaryawan)
            }
            railItems.forEach { dest ->
                if (!isKaryawan) {
                    val groupLabelRes = when (dest.screen) {
                        ToyaScreen.DASHBOARD -> R.string.nav_rail_group_daily
                        ToyaScreen.PENGELUARAN -> R.string.nav_rail_group_finance
                        ToyaScreen.PERAWATAN -> R.string.nav_rail_group_depot
                        else -> null
                    }
                    if (groupLabelRes != null) {
                        if (dest.screen != ToyaScreen.DASHBOARD) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier
                                    .width(36.dp)
                                    .padding(top = 6.dp, bottom = 4.dp)
                            )
                        }
                        Text(
                            text = stringResource(groupLabelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .semantics { heading() }
                        )
                    }
                }
                val selected = currentScreen == dest.screen
                val labelText = stringResource(dest.labelRes)
                NavigationRailItem(
                    selected = selected,
                    onClick = { onNavigate(dest.screen) },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    icon = {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = null,
                            modifier = Modifier.size(ToyaIconSize.xl)
                        )
                    },
                    label = {
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("nav_rail_${dest.screen.name.lowercase()}")
                )
            }
        }
    }
    VerticalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

private enum class ToyaSnackbarSeverity {
    ERROR,
    WARNING,
    SYNC,
    SUCCESS
}

private fun resolveSnackbarSeverity(message: String): ToyaSnackbarSeverity {
    val lower = message.lowercase()
    return when {
        listOf("gagal", "error", "diblokir", "ditolak", "tidak valid")
            .any { lower.contains(it) } -> ToyaSnackbarSeverity.ERROR
        listOf("kosong", "izin", "belum", "peringatan", "wajib", "melebihi", "dikunci")
            .any { lower.contains(it) } -> ToyaSnackbarSeverity.WARNING
        listOf("sinkron", "cloud", "cadangan", "backup", "pulih", "online", "offline")
            .any { lower.contains(it) } -> ToyaSnackbarSeverity.SYNC
        else -> ToyaSnackbarSeverity.SUCCESS
    }
}

@Composable
private fun ToyaSnackbarHost(
    snackbarHostState: SnackbarHostState,
    currentScreen: ToyaScreen
) {
    val hasScreenFab = currentScreen == ToyaScreen.PRODUK ||
        currentScreen == ToyaScreen.KURIR ||
        currentScreen == ToyaScreen.PENGELUARAN ||
        currentScreen == ToyaScreen.PELANGGAN ||
        currentScreen == ToyaScreen.PERAWATAN
    val toyaColors = MaterialTheme.toyaColors
    SnackbarHost(hostState = snackbarHostState) { data ->
        val snackbarShape = RoundedCornerShape(ToyaRadius.lg)
        val severity = remember(data.visuals.message) {
            resolveSnackbarSeverity(data.visuals.message)
        }
        val badgeIcon = when (severity) {
            ToyaSnackbarSeverity.ERROR -> IconixtoIcons.Linear.ErrorOutline
            ToyaSnackbarSeverity.WARNING -> IconixtoIcons.Linear.WarningAmber
            ToyaSnackbarSeverity.SYNC -> IconixtoIcons.Linear.CloudDone
            ToyaSnackbarSeverity.SUCCESS -> IconixtoIcons.Linear.CheckCircle
        }
        val badgeTint = when (severity) {
            ToyaSnackbarSeverity.ERROR -> if (toyaColors.isDark) toyaColors.danger else MaterialTheme.colorScheme.errorContainer
            ToyaSnackbarSeverity.WARNING -> if (toyaColors.isDark) toyaColors.warning else toyaColors.warningContainer
            ToyaSnackbarSeverity.SYNC -> if (toyaColors.isDark) toyaColors.info else toyaColors.infoContainer
            ToyaSnackbarSeverity.SUCCESS -> if (toyaColors.isDark) toyaColors.success else toyaColors.successContainer
        }
        val borderAccent = when (severity) {
            ToyaSnackbarSeverity.ERROR -> toyaColors.danger
            ToyaSnackbarSeverity.WARNING -> toyaColors.warning
            ToyaSnackbarSeverity.SYNC -> toyaColors.info
            ToyaSnackbarSeverity.SUCCESS -> toyaColors.success
        }
        val badgeBg = badgeTint.copy(alpha = 0.20f)

        Surface(
            shape = snackbarShape,
            color = toyaColors.snackbarSurface,
            contentColor = toyaColors.onSnackbarSurface,
            border = BorderStroke(1.dp, borderAccent.copy(alpha = 0.36f)),
            shadowElevation = ToyaElevation.floating,
            modifier = Modifier
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = if (hasScreenFab) 88.dp else 16.dp
                )
                .semantics {
                    liveRegion = if (severity == ToyaSnackbarSeverity.ERROR) {
                        LiveRegionMode.Assertive
                    } else {
                        LiveRegionMode.Polite
                    }
                }
                .testTag("main_snackbar")
        ) {
            Snackbar(
                shape = snackbarShape,
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentColor = toyaColors.onSnackbarSurface,
                action = {
                    data.visuals.actionLabel?.let { actionLabel ->
                        TextButton(
                            onClick = { data.performAction() },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = toyaColors.snackbarAction
                            )
                        ) {
                            Text(
                                text = actionLabel,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(badgeBg)
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = data.visuals.message,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = toyaColors.onSnackbarSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ToyaSecondaryTopBar(
    currentScreen: ToyaScreen,
    isKaryawan: Boolean,
    isShortHeight: Boolean,
    showNavRail: Boolean,
    syncState: com.example.util.RealtimeSyncState,
    showHelpBadge: Boolean,
    onNavigateBack: () -> Unit,
    onOpenSyncInfo: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val extendedColors = MaterialTheme.toyaColors
    Column {
        TopAppBar(
            windowInsets = if (showNavRail) {
                TopAppBarDefaults.windowInsets.only(
                    WindowInsetsSides.Top + WindowInsetsSides.End
                )
            } else {
                TopAppBarDefaults.windowInsets
            },
            title = {
                Column {
                    Text(
                        text = when (currentScreen) {
                            ToyaScreen.DASHBOARD -> stringResource(R.string.nav_title_dashboard)
                            ToyaScreen.TRANSAKSI -> stringResource(R.string.nav_title_transaksi)
                            ToyaScreen.PELANGGAN -> stringResource(R.string.nav_title_pelanggan)
                            ToyaScreen.KURIR -> stringResource(R.string.nav_title_kurir)
                            ToyaScreen.PRODUK -> stringResource(R.string.nav_title_produk)
                            ToyaScreen.PENGELUARAN -> stringResource(R.string.nav_title_pengeluaran)
                            ToyaScreen.LAPORAN -> stringResource(R.string.nav_title_laporan)
                            ToyaScreen.SETTINGS -> stringResource(R.string.nav_title_settings)
                            ToyaScreen.PERAWATAN -> stringResource(R.string.nav_title_perawatan)
                            ToyaScreen.HELP_CENTER -> stringResource(R.string.nav_title_help)
                            ToyaScreen.SUPER_ADMIN -> stringResource(R.string.nav_title_super_admin)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = extendedColors.onHeader,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                }
            },
            navigationIcon = {
                val isSecondaryScreen = currentScreen !in setOf(
                    ToyaScreen.DASHBOARD,
                    ToyaScreen.PELANGGAN,
                    ToyaScreen.TRANSAKSI,
                    ToyaScreen.PENGELUARAN,
                    ToyaScreen.LAPORAN
                )
                if (isSecondaryScreen) {
                    ToyaTopBarIconButton(
                        icon = IconixtoIcons.Linear.ArrowBack,
                        contentDescription = stringResource(R.string.nav_back_home_cd),
                        onClick = onNavigateBack,
                        tint = MaterialTheme.colorScheme.onSurface,
                        containerColor = extendedColors.surfaceContainerLowest,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .testTag("btn_back_to_dashboard")
                    )
                }
            },
            actions = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    RealtimeSyncStatusPill(
                        syncState = syncState,
                        compact = true,
                        onClick = onOpenSyncInfo,
                        modifier = Modifier.testTag("top_app_bar_sync_pill")
                    )
                    if (currentScreen != ToyaScreen.HELP_CENTER) {
                        Spacer(modifier = Modifier.width(4.dp))
                        ToyaHelpCapsuleButton(
                            contentDescription = stringResource(R.string.help_button_cd),
                            onClick = onOpenHelp,
                            onHeroSurface = false,
                            showBadgeDot = showHelpBadge,
                            badgeDescription = stringResource(R.string.help_badge_new_cd),
                            modifier = Modifier.testTag("btn_top_help")
                        )
                    }
                    if (currentScreen != ToyaScreen.SETTINGS && !isKaryawan) {
                        Spacer(modifier = Modifier.width(4.dp))
                        ToyaSettingsCapsuleButton(
                            contentDescription = stringResource(R.string.dashboard_settings_cd),
                            onClick = onOpenSettings,
                            onHeroSurface = false,
                            modifier = Modifier.testTag("btn_top_settings")
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.testTag("main_top_app_bar")
        )
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(
                alpha = if (extendedColors.isDark) 0.50f else 0.68f
            )
        )
    }
}
