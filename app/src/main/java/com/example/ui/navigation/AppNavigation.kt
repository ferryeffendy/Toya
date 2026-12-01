package com.example.ui.navigation

import android.app.Application
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HelpCenterScreen
import com.example.ui.screens.KurirScreen
import com.example.ui.screens.LaporanScreen
import com.example.ui.screens.PelangganScreen
import com.example.ui.screens.PengeluaranScreen
import com.example.ui.screens.PerawatanScreen
import com.example.ui.screens.ProdukScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SuperAdminScreen
import com.example.ui.screens.TransaksiScreen
import com.example.util.SuperAdminConfig
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.PerawatanViewModel
import com.example.viewmodel.SuperAdminViewModel
import com.example.viewmodel.ToyaScreen
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/**
 * Mengelola graf navigasi Jetpack Navigation Compose untuk seluruh layar utama TOYA,
 * termasuk sinkronisasi state layar ViewModel, pembatasan akses karyawan, dan tombol kembali sistem.
 */
@Composable
fun AppNavigation(
    viewModel: ToyaViewModel,
    transaksiViewModel: TransaksiViewModel,
    pelangganViewModel: PelangganViewModel,
    laporanViewModel: LaporanViewModel,
    perawatanViewModel: PerawatanViewModel,
    auth: FirebaseAuth,
    credentialManager: CredentialManager? = null,
    isOfflineMode: Boolean = false,
    onExitOfflineToAuth: () -> Unit = {},
    onGoogleLinked: () -> Unit = {},
    onOpenSyncInfoSheet: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val effectiveCredentialManager = remember(context, credentialManager) {
        credentialManager ?: CredentialManager.create(context)
    }
    val coroutineScope = rememberCoroutineScope()

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val isKaryawan by viewModel.isKaryawan.collectAsStateWithLifecycle()
    val activeKaryawan by viewModel.activeKaryawan.collectAsStateWithLifecycle()

    val restrictedForKaryawan = isKaryawan && currentScreen.ownerOnly

    val primaryTabRoutes = remember {
        setOf(
            ToyaScreen.DASHBOARD.name,
            ToyaScreen.TRANSAKSI.name,
            ToyaScreen.PELANGGAN.name,
            ToyaScreen.PENGELUARAN.name,
            ToyaScreen.LAPORAN.name
        )
    }

    LaunchedEffect(currentScreen, isKaryawan) {
        if (restrictedForKaryawan) {
            viewModel.navigateTo(ToyaScreen.DASHBOARD)
            return@LaunchedEffect
        }
        val currentRoute = navController.currentBackStackEntry?.destination?.route
        if (currentRoute != null && currentRoute != currentScreen.name) {
            val isTargetPrimary = currentScreen.name in primaryTabRoutes
            val isCurrentPrimary = currentRoute in primaryTabRoutes
            if (currentScreen == ToyaScreen.DASHBOARD && !isCurrentPrimary) {
                navController.popBackStack(ToyaScreen.DASHBOARD.name, inclusive = false)
            } else {
                navController.navigate(currentScreen.name) {
                    popUpTo(ToyaScreen.DASHBOARD.name) {
                        saveState = isCurrentPrimary
                    }
                    launchSingleTop = true
                    restoreState = isTargetPrimary
                }
            }
        }
    }

    val performSignOut: () -> Unit = remember(auth, isOfflineMode, effectiveCredentialManager) {
        {
            coroutineScope.launch {
                viewModel.clearLocalDataForLogout()
                try {
                    effectiveCredentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.e("AppNavigation", "Clear credential failed", e)
                }
                auth.signOut()
                if (isOfflineMode) {
                    onExitOfflineToAuth()
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = ToyaScreen.DASHBOARD.name,
        modifier = modifier,
        enterTransition = {
            val isPrimaryTabSwitch = initialState.destination.route in primaryTabRoutes &&
                targetState.destination.route in primaryTabRoutes
            if (isPrimaryTabSwitch) {
                fadeIn(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing))
            } else {
                fadeIn(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(
                        initialOffsetX = { (it * 0.06f).toInt() },
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    )
            }
        },
        exitTransition = {
            val isPrimaryTabSwitch = initialState.destination.route in primaryTabRoutes &&
                targetState.destination.route in primaryTabRoutes
            if (isPrimaryTabSwitch) {
                fadeOut(animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing))
            } else {
                fadeOut(animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)) +
                    slideOutHorizontally(
                        targetOffsetX = { -(it * 0.04f).toInt() },
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                    )
            }
        },
        popEnterTransition = {
            val isPrimaryTabSwitch = initialState.destination.route in primaryTabRoutes &&
                targetState.destination.route in primaryTabRoutes
            if (isPrimaryTabSwitch) {
                fadeIn(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing))
            } else {
                fadeIn(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(
                        initialOffsetX = { -(it * 0.05f).toInt() },
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    )
            }
        },
        popExitTransition = {
            val isPrimaryTabSwitch = initialState.destination.route in primaryTabRoutes &&
                targetState.destination.route in primaryTabRoutes
            if (isPrimaryTabSwitch) {
                fadeOut(animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing))
            } else {
                fadeOut(animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)) +
                    slideOutHorizontally(
                        targetOffsetX = { (it * 0.06f).toInt() },
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                    )
            }
        }
    ) {
        composable(ToyaScreen.DASHBOARD.name) {
            DashboardScreen(
                viewModel = viewModel,
                transaksiViewModel = transaksiViewModel,
                pelangganViewModel = pelangganViewModel,
                laporanViewModel = laporanViewModel,
                perawatanViewModel = perawatanViewModel,
                onSignOut = performSignOut,
                onGoogleLinked = onGoogleLinked,
                onOpenSyncInfoSheet = onOpenSyncInfoSheet,
                isOfflineMode = isOfflineMode,
                isKaryawan = isKaryawan,
                activeKaryawan = activeKaryawan,
                credentialManager = effectiveCredentialManager
            )
        }
        composable(ToyaScreen.TRANSAKSI.name) {
            TransaksiScreen(
                viewModel = viewModel,
                transaksiViewModel = transaksiViewModel,
                pelangganViewModel = pelangganViewModel,
                isKaryawan = isKaryawan,
                activeKaryawan = activeKaryawan,
                isOfflineMode = isOfflineMode,
                onOpenSyncInfoSheet = onOpenSyncInfoSheet
            )
        }
        composable(ToyaScreen.PELANGGAN.name) {
            PelangganScreen(
                viewModel = viewModel,
                pelangganViewModel = pelangganViewModel,
                transaksiViewModel = transaksiViewModel,
                isKaryawan = isKaryawan,
                activeKaryawan = activeKaryawan
            )
        }
        composable(ToyaScreen.KURIR.name) {
            if (!isKaryawan) {
                KurirScreen(
                    viewModel = viewModel,
                    transaksiViewModel = transaksiViewModel
                )
            }
        }
        composable(ToyaScreen.PRODUK.name) {
            if (!isKaryawan) {
                ProdukScreen(viewModel = viewModel)
            }
        }
        composable(ToyaScreen.PENGELUARAN.name) {
            if (!isKaryawan) {
                PengeluaranScreen(
                    viewModel = viewModel,
                    laporanViewModel = laporanViewModel
                )
            }
        }
        composable(ToyaScreen.LAPORAN.name) {
            if (!isKaryawan) {
                LaporanScreen(
                    viewModel = viewModel,
                    laporanViewModel = laporanViewModel,
                    pelangganViewModel = pelangganViewModel,
                    transaksiViewModel = transaksiViewModel
                )
            }
        }
        composable(ToyaScreen.SETTINGS.name) {
            if (!isKaryawan) {
                SettingsScreen(
                    viewModel = viewModel,
                    pelangganViewModel = pelangganViewModel,
                    transaksiViewModel = transaksiViewModel,
                    perawatanViewModel = perawatanViewModel,
                    isOfflineMode = isOfflineMode,
                    onExitOfflineToAuth = onExitOfflineToAuth,
                    onGoogleLinked = onGoogleLinked,
                    onSignOut = performSignOut
                )
            }
        }
        composable(ToyaScreen.PERAWATAN.name) {
            if (!isKaryawan) {
                PerawatanScreen(
                    viewModel = viewModel,
                    perawatanViewModel = perawatanViewModel
                )
            }
        }
        composable(ToyaScreen.HELP_CENTER.name) {
            HelpCenterScreen(
                viewModel = viewModel,
                perawatanViewModel = perawatanViewModel,
                isKaryawan = isKaryawan,
                isOfflineMode = isOfflineMode
            )
        }
        composable(ToyaScreen.SUPER_ADMIN.name) {
            val currentUser = if (isOfflineMode) null else auth.currentUser
            val canAccessSuperAdmin = !isOfflineMode &&
                !isKaryawan &&
                SuperAdminConfig.isSuperAdminUser(currentUser)
            if (canAccessSuperAdmin && currentUser != null) {
                val app = context.applicationContext as Application
                val superAdminVm: SuperAdminViewModel = viewModel(
                    key = "super_admin_${currentUser.uid}",
                    factory = ViewModelProvider.AndroidViewModelFactory.getInstance(app)
                )
                SuperAdminScreen(
                    toyaViewModel = viewModel,
                    superAdminViewModel = superAdminVm
                )
            } else {
                LaunchedEffect(Unit) {
                    viewModel.navigateTo(ToyaScreen.DASHBOARD)
                }
            }
        }
    }

    BackHandler(enabled = currentScreen != ToyaScreen.DASHBOARD) {
        viewModel.navigateBack()
    }
}
