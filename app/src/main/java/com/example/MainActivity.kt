package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.repository.ToyaThemeMode
import com.example.ui.navigation.ToyaAppShell
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.ToyaTheme
import com.example.util.OfflineSessionManager
import com.example.viewmodel.LaporanViewModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.PerawatanViewModel
import com.example.viewmodel.ToyaDomainViewModelFactory
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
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

    override fun onResume() {
        super.onResume()
        viewModel.refreshDateIfNeeded()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Evaluasi kondisi splash setelah super.onCreate agar ViewModel siap diakses
        splashScreen.setKeepOnScreenCondition {
            !splashTimeoutElapsed &&
                (!viewModel.isAppPreferencesLoaded.value || !viewModel.isInitialDataLoaded.value)
        }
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
            val rootAppPreferences by viewModel.appPreferences.collectAsStateWithLifecycle()
            val systemDarkTheme = isSystemInDarkTheme()
            val isDarkTheme = when (rootAppPreferences.themeMode) {
                ToyaThemeMode.SYSTEM -> systemDarkTheme
                ToyaThemeMode.DARK -> true
                ToyaThemeMode.LIGHT -> false
            }
            ToyaTheme(darkTheme = isDarkTheme) {
                val hostView = LocalView.current
                if (!hostView.isInEditMode) {
                    SideEffect {
                        val insetsController = WindowCompat.getInsetsController(window, hostView)
                        insetsController.isAppearanceLightStatusBars = !isDarkTheme
                        insetsController.isAppearanceLightNavigationBars = !isDarkTheme
                    }
                }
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

                        ToyaAppShell(
                            viewModel = viewModel,
                            transaksiViewModel = transaksiViewModel,
                            pelangganViewModel = pelangganViewModel,
                            laporanViewModel = laporanViewModel,
                            perawatanViewModel = perawatanViewModel,
                            auth = auth,
                            activeUser = activeUser,
                            isOfflineMode = isOfflineMode,
                            credentialManager = credentialManager,
                            onExitOfflineToAuth = {
                                viewModel.exitOfflineSessionKeepLocalData()
                                isOfflineSessionActive = false
                            },
                            onGoogleLinked = {
                                isOfflineSessionActive = false
                                currentUser = Firebase.auth.currentUser
                            }
                        )
                    }
                }
            }
        }
    }
}
