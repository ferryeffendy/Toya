package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.example.ui.icons.*
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.FinWiseSheetSurface
import com.example.ui.components.ReceiptDialog
import com.example.ui.components.RealtimeSyncStatusPill
import com.example.ui.components.ToyaBusyStatusBanner
import com.example.ui.components.ToyaGlobalSyncErrorBanner
import com.example.ui.components.ToyaSettingsCapsuleButton
import com.example.ui.components.ToyaSyncInfoBottomSheet
import com.example.ui.components.ToyaTopBarIconButton
import com.example.ui.components.rememberIsImeVisible
import com.example.ui.navigation.AppNavigation
import com.example.ui.navigation.ToyaNavIcons
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.RevokedAccessDialog
import com.example.ui.screens.RoleConfirmationDialog
import com.example.ui.screens.SessionPreparingDialog
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaTheme
import com.example.ui.theme.toyaColors
import com.example.util.DepotRole
import com.example.util.GoogleSignInHelper
import com.example.util.OfflineSessionManager
import com.example.util.SyncConnectionStatus
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.PerawatanViewModel
import com.example.viewmodel.ToyaDomainViewModelFactory
import com.example.viewmodel.ToyaScreen
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: ToyaViewModel by viewModels()
    private val domainViewModelFactory by lazy {
        ToyaDomainViewModelFactory(application, viewModel.sharedDeps)
    }
    private val transaksiViewModel: TransaksiViewModel by viewModels { domainViewModelFactory }
    private val pelangganViewModel: PelangganViewModel by viewModels { domainViewModelFactory }
    private val laporanViewModel: LaporanViewModel by viewModels { domainViewModelFactory }
    private val perawatanViewModel: PerawatanViewModel by viewModels { domainViewModelFactory }

    @Volatile
    private var splashTimeoutElapsed = false

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition {
            !splashTimeoutElapsed &&
                (!viewModel.isAppPreferencesLoaded.value || !viewModel.isInitialDataLoaded.value)
        }
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            delay(900L)
            splashTimeoutElapsed = true
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )
        setContent {
            ToyaTheme(darkTheme = false) {
                val hostView = LocalView.current
                if (!hostView.isInEditMode) {
                    SideEffect {
                        val insetsController = WindowCompat.getInsetsController(window, hostView)
                        insetsController.isAppearanceLightStatusBars = true
                        insetsController.isAppearanceLightNavigationBars = true
                    }
                }
                val coroutineScope = rememberCoroutineScope()
                val credentialManager = remember(this@MainActivity) {
                    CredentialManager.create(this@MainActivity)
                }
                val auth = remember { Firebase.auth }
                var currentUser by remember { mutableStateOf(auth.currentUser) }
                var isOfflineSessionActive by remember {
                    mutableStateOf(
                        auth.currentUser == null && viewModel.isPersistedOfflineModeActive()
                    )
                }

                DisposableEffect(auth) {
                    val listener = FirebaseAuth.AuthStateListener { a ->
                        currentUser = a.currentUser
                        if (a.currentUser != null) {
                            isOfflineSessionActive = false
                        }
                    }
                    auth.addAuthStateListener(listener)
                    onDispose {
                        auth.removeAuthStateListener(listener)
                    }
                }

                if (currentUser == null && !isOfflineSessionActive) {
                    LaunchedEffect(Unit) {
                        viewModel.stopRealtimeSync()
                    }
                    val offlineSummary by viewModel.offlineLocalSummary.collectAsStateWithLifecycle()
                    val lastSession = remember(currentUser, isOfflineSessionActive) {
                        viewModel.getLastSessionInfo()
                    }
                    AuthScreen(
                        onAuthSuccess = {
                            isOfflineSessionActive = false
                            currentUser = Firebase.auth.currentUser
                        },
                        onEnterOfflineMode = {
                            isOfflineSessionActive = true
                            viewModel.enterOfflineLocalMode()
                        },
                        offlineSummary = offlineSummary,
                        lastSession = lastSession,
                        credentialManager = credentialManager
                    )
                } else {
                    val isOfflineMode = currentUser == null && isOfflineSessionActive
                    val activeSessionKey = currentUser?.uid ?: OfflineSessionManager.OFFLINE_LOCAL_UID
                    key(activeSessionKey) {
                        val activeUser = currentUser
                        LaunchedEffect(activeSessionKey, activeUser?.email, activeUser?.displayName) {
                            if (activeUser != null) {
                                viewModel.startRealtimeSync(
                                    uid = activeUser.uid,
                                    email = activeUser.email,
                                    displayName = activeUser.displayName
                                )
                            } else if (isOfflineSessionActive) {
                                viewModel.enterOfflineLocalMode()
                            }
                        }
                        DisposableEffect(activeSessionKey) {
                            onDispose {
                                viewModel.stopRealtimeSync()
                            }
                        }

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

                        if (syncState.isSwitchingOwner) {
                            SessionPreparingDialog()
                        }

                        // Kunci seluruh UI jika akses karyawan dicabut pemilik.
                        if (!isOfflineMode && syncState.status == SyncConnectionStatus.REVOKED) {
                            RevokedAccessDialog(
                                ownerEmail = syncState.ownerEmail,
                                onSignOut = {
                                    coroutineScope.launch {
                                        viewModel.clearLocalDataForLogout()
                                        try {
                                            credentialManager.clearCredentialState(ClearCredentialStateRequest())
                                        } catch (_: Exception) {
                                        }
                                        Firebase.auth.signOut()
                                    }
                                }
                            )
                        }

                        // Tampilkan gerbang konfirmasi peran bagi akun baru yang belum terdaftar di depot mana pun.
                        if (!isOfflineMode && syncState.status == SyncConnectionStatus.AWAITING_ROLE_CONFIRMATION) {
                            RoleConfirmationDialog(
                                userEmail = activeUser?.email.orEmpty(),
                                onRecheckStaffLink = { onDone ->
                                    viewModel.recheckStaffConnection(onDone)
                                },
                                onConfirmAsOwner = {
                                    viewModel.confirmAsNewOwner()
                                },
                                onSignOut = {
                                    coroutineScope.launch {
                                        viewModel.clearLocalDataForLogout()
                                        try {
                                            credentialManager.clearCredentialState(ClearCredentialStateRequest())
                                        } catch (_: Exception) {
                                        }
                                        Firebase.auth.signOut()
                                    }
                                }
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
                                                if (!isKaryawan && dest.screen == ToyaScreen.PERAWATAN) {
                                                    HorizontalDivider(
                                                        thickness = 1.dp,
                                                        color = MaterialTheme.colorScheme.outlineVariant,
                                                        modifier = Modifier
                                                            .width(36.dp)
                                                            .padding(vertical = 6.dp)
                                                    )
                                                }
                                                val selected = currentScreen == dest.screen
                                                val labelText = stringResource(dest.labelRes)
                                                NavigationRailItem(
                                                    selected = selected,
                                                    onClick = { viewModel.navigateTo(dest.screen) },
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

                                Scaffold(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    containerColor = MaterialTheme.colorScheme.background,
                                    snackbarHost = {
                                        val hasScreenFab = currentScreen == ToyaScreen.PRODUK ||
                                            currentScreen == ToyaScreen.KURIR ||
                                            currentScreen == ToyaScreen.PENGELUARAN ||
                                            currentScreen == ToyaScreen.PELANGGAN ||
                                            currentScreen == ToyaScreen.PERAWATAN
                                        SnackbarHost(hostState = snackbarHostState) { data ->
                                            val snackbarShape = RoundedCornerShape(ToyaRadius.lg)
                                            Snackbar(
                                                shape = snackbarShape,
                                                containerColor = MaterialTheme.colorScheme.onSurface,
                                                contentColor = MaterialTheme.colorScheme.surface,
                                                action = {
                                                    data.visuals.actionLabel?.let { actionLabel ->
                                                        TextButton(
                                                            onClick = { data.performAction() },
                                                            colors = ButtonDefaults.textButtonColors(
                                                                contentColor = MaterialTheme.colorScheme.primaryContainer
                                                            )
                                                        ) {
                                                            Text(
                                                                text = actionLabel,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .padding(
                                                        start = 16.dp,
                                                        end = 16.dp,
                                                        top = 8.dp,
                                                        bottom = if (hasScreenFab) 84.dp else 10.dp
                                                    )
                                                    .testTag("main_snackbar")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Text(
                                                        text = data.visuals.message,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    contentWindowInsets = if (showNavRail) {
                                        ScaffoldDefaults.contentWindowInsets.only(
                                            WindowInsetsSides.Vertical + WindowInsetsSides.End
                                        )
                                    } else {
                                        ScaffoldDefaults.contentWindowInsets
                                    },
                                    topBar = {
                                        if (currentScreen != ToyaScreen.DASHBOARD && currentScreen != ToyaScreen.TRANSAKSI) {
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
                                                                },
                                                                style = MaterialTheme.typography.titleMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = extendedColors.onHeader,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            if (!isShortHeight) {
                                                                Text(
                                                                    text = when (currentScreen) {
                                                                        ToyaScreen.DASHBOARD -> stringResource(R.string.nav_sub_dashboard)
                                                                        ToyaScreen.TRANSAKSI -> stringResource(R.string.nav_sub_transaksi)
                                                                        ToyaScreen.PELANGGAN -> stringResource(R.string.nav_sub_pelanggan)
                                                                        ToyaScreen.KURIR -> stringResource(R.string.nav_sub_kurir)
                                                                        ToyaScreen.PRODUK -> stringResource(R.string.nav_sub_produk)
                                                                        ToyaScreen.PENGELUARAN -> stringResource(R.string.nav_sub_pengeluaran)
                                                                        ToyaScreen.LAPORAN -> stringResource(R.string.nav_sub_laporan)
                                                                        ToyaScreen.SETTINGS -> stringResource(R.string.nav_sub_settings)
                                                                        ToyaScreen.PERAWATAN -> stringResource(R.string.nav_sub_perawatan)
                                                                    },
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = extendedColors.onHeaderSubtitle,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }
                                                    },
                                                    navigationIcon = {
                                                        ToyaTopBarIconButton(
                                                            icon = IconixtoIcons.Linear.ArrowBack,
                                                            contentDescription = stringResource(R.string.nav_back_home_cd),
                                                            onClick = { viewModel.navigateBack() },
                                                            tint = MaterialTheme.colorScheme.onSurface,
                                                            containerColor = extendedColors.surfaceContainerLowest,
                                                            modifier = Modifier
                                                                .padding(start = 6.dp)
                                                                .testTag("btn_back_to_dashboard")
                                                        )
                                                    },
                                                    actions = {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(end = 6.dp)
                                                        ) {
                                                            RealtimeSyncStatusPill(
                                                                syncState = syncState,
                                                                compact = true,
                                                                onClick = { showSyncInfoSheet = true },
                                                                modifier = Modifier.testTag("top_app_bar_sync_pill")
                                                            )
                                                            if (currentScreen != ToyaScreen.SETTINGS && !isKaryawan) {
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                ToyaSettingsCapsuleButton(
                                                                    contentDescription = stringResource(R.string.dashboard_settings_cd),
                                                                    onClick = { viewModel.navigateTo(ToyaScreen.SETTINGS) },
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
                                            }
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
                                            com.example.ui.components.FloatingBottomNav(
                                                destinations = bottomItems,
                                                currentScreen = currentScreen,
                                                onDestinationSelected = { dest ->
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
                                    val hasCustomStickyHeader = isDashboard || currentScreen == ToyaScreen.TRANSAKSI
                                    val effectivePadding = if (hasCustomStickyHeader) {
                                        PaddingValues(
                                            start = innerPadding.calculateStartPadding(layoutDirection),
                                            end = innerPadding.calculateEndPadding(layoutDirection),
                                            top = 0.dp,
                                            bottom = innerPadding.calculateBottomPadding()
                                        )
                                    } else {
                                        innerPadding
                                    }
                                    val isCustomHeaderScreen = hasCustomStickyHeader
                                    val bodyContent: @Composable () -> Unit = {
                                        Column(modifier = Modifier.fillMaxSize()) {
                                            ToyaBusyStatusBanner(
                                                isBusy = isBusyAction,
                                                message = busyActionMessage
                                            )
                                            AnimatedVisibility(
                                                visible = !isOfflineMode &&
                                                    !isDashboard &&
                                                    syncState.status == SyncConnectionStatus.ERROR &&
                                                    activeUser != null,
                                                enter = fadeIn(tween(180)) + expandVertically(),
                                                exit = fadeOut(tween(160)) + shrinkVertically()
                                            ) {
                                                ToyaGlobalSyncErrorBanner(
                                                    pendingCount = syncState.pendingCount,
                                                    onRetry = {
                                                        activeUser?.uid?.let { uid ->
                                                            viewModel.syncToCloud(this@MainActivity, uid)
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
                                                    onExitOfflineToAuth = {
                                                        viewModel.exitOfflineSessionKeepLocalData()
                                                        isOfflineSessionActive = false
                                                    },
                                                    onGoogleLinked = {
                                                        isOfflineSessionActive = false
                                                        currentUser = Firebase.auth.currentUser
                                                    },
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
                                            .background(MaterialTheme.colorScheme.background)
                                    ) {
                                        if (isCustomHeaderScreen) {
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
                            val activeUser = currentUser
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
                                        viewModel.syncToCloud(this@MainActivity, uid)
                                    }
                                },
                                onForcePushAll = if (!isOfflineMode && activeUser != null) {
                                    {
                                        activeUser.uid.let { uid ->
                                            viewModel.forcePushAllLocalToCloud(this@MainActivity, uid)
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
                                onConnectGoogleAccount = if (isOfflineMode) {
                                    {
                                        GoogleSignInHelper.signIn(
                                            context = this@MainActivity,
                                            credentialManager = credentialManager,
                                            coroutineScope = coroutineScope,
                                            onLoadingChange = {},
                                            onSuccess = {
                                                isOfflineSessionActive = false
                                                currentUser = Firebase.auth.currentUser
                                            },
                                            onError = { err -> viewModel.showSnackbar(err) }
                                        )
                                    }
                                } else null
                            )
                        }
                    }
                }
            }
        }
    }
}
