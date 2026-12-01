package com.example.ui.screens

import android.app.Activity
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import com.example.ui.components.ContactDeveloperBottomSheet
import com.example.ui.screens.auth.AuthAccessGuideBottomSheet
import com.example.ui.screens.auth.AuthActionDeckCard
import com.example.ui.screens.auth.AuthCompactOceanHero
import com.example.ui.screens.auth.AuthExpandedHeroShowcase
import com.example.ui.screens.auth.AuthFeaturePillarsStrip
import com.example.ui.screens.auth.AuthTopUtilityBar
import com.example.ui.screens.auth.AuthTrustFooter
import com.example.ui.screens.settings.SettingsPrivacyPolicyDialog
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaTheme
import com.example.ui.theme.toyaColors
import com.example.util.DepotRole
import com.example.util.GoogleSignInHelper
import com.example.util.LastSessionInfo
import com.example.util.OfflineLocalSummary
import kotlinx.coroutines.launch

/**
 * Layar Masuk TOYA (Santoya RO) bergaya Pure Azure & Toska:
 * - Compact / Portrait: Full-bleed Ocean Hydro Hero dengan gelombang sinusoidal & utilitas atas
 *   (versi, sakelar mode terang/gelap, panduan akses) + dek aksi melengkung tumpang tindih dengan
 *   strip 3-pilar "Antar • Catat • Rawat", kartu masuk Google & Mode Offline.
 * - Expanded / Tablet: Tata letak editorial 2-kolom asimetris dengan kartu showcase hero penuh di kiri
 *   dan panel aksi masuk bersih di kanan.
 */
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onEnterOfflineMode: () -> Unit = {},
    offlineSummary: OfflineLocalSummary = OfflineLocalSummary(),
    lastSession: LastSessionInfo? = null,
    credentialManager: CredentialManager? = null,
    modifier: Modifier = Modifier,
    onToggleThemeMode: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isInspection = LocalInspectionMode.current
    val toyaColors = MaterialTheme.toyaColors
    val isDarkTheme = toyaColors.isDark

    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val activeCredentialManager = credentialManager ?: remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showAccessGuideSheet by remember { mutableStateOf(false) }
    var showContactDeveloperSheet by remember { mutableStateOf(false) }

    val triggerGoogleSignIn: () -> Unit = {
        if (!isLoading) {
            errorMessage = null
            GoogleSignInHelper.signIn(
                context = context,
                credentialManager = activeCredentialManager,
                coroutineScope = coroutineScope,
                onLoadingChange = { isLoading = it },
                onSuccess = onAuthSuccess,
                onError = { err -> errorMessage = err }
            )
        }
    }

    val triggerOfflineMode: () -> Unit = {
        if (!isLoading) {
            onEnterOfflineMode()
        }
    }

    // Pulihkan status bar saat meninggalkan AuthScreen agar ToyaAppShell selalu selaras tema
    if (!isInspection && !view.isInEditMode) {
        DisposableEffect(isDarkTheme) {
            onDispose {
                val window = (context as? Activity)?.window
                if (window != null) {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDarkTheme
                    controller.isAppearanceLightNavigationBars = !isDarkTheme
                }
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("auth_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(ToyaRadius.md),
                    containerColor = toyaColors.snackbarSurface,
                    contentColor = toyaColors.onSnackbarSurface,
                    actionColor = toyaColors.snackbarAction
                )
            }
        }
    ) { _ ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= ToyaBreakpoint.mediumMax
            val isShortHeight = maxHeight < 680.dp

            // Status bar: putih di atas Ocean Hero (Compact), adaptif tema di atas latar terang/gelap (Expanded)
            if (!isInspection && !view.isInEditMode) {
                SideEffect {
                    val window = (context as? Activity)?.window
                    if (window != null) {
                        val controller = WindowCompat.getInsetsController(window, view)
                        controller.isAppearanceLightStatusBars = if (isExpanded) !isDarkTheme else false
                        controller.isAppearanceLightNavigationBars = !isDarkTheme
                    }
                }
            }

            if (isExpanded) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 1040.dp)
                            .fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AuthExpandedHeroShowcase(
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxHeight()
                        )

                        Column(
                            modifier = Modifier
                                .weight(0.95f)
                                .widthIn(max = 460.dp)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            AuthTopUtilityBar(
                                isDarkTheme = isDarkTheme,
                                onHeroSurface = false,
                                onToggleThemeMode = onToggleThemeMode,
                                onOpenAccessGuide = { showAccessGuideSheet = true }
                            )

                            AuthActionDeckCard(
                                isLoading = isLoading,
                                errorMessage = errorMessage,
                                lastSession = lastSession,
                                offlineSummary = offlineSummary,
                                onGoogleSignInClick = triggerGoogleSignIn,
                                onOfflineModeClick = triggerOfflineMode,
                                onDismissError = { errorMessage = null }
                            )

                            AuthTrustFooter(
                                onOpenPrivacyPolicy = { showPrivacyPolicyDialog = true },
                                onOpenAccessGuide = { showAccessGuideSheet = true }
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AuthCompactOceanHero(
                        isDarkTheme = isDarkTheme,
                        isShortHeight = isShortHeight,
                        onToggleThemeMode = onToggleThemeMode,
                        onOpenAccessGuide = { showAccessGuideSheet = true }
                    )

                    // Dek melengkung tumpang tindih dengan kurva gelombang hero atas
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = ToyaRadius.sheetTop,
                            topEnd = ToyaRadius.sheetTop
                        ),
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = (-24).dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp)
                                .padding(top = 18.dp, bottom = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 460.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                AuthFeaturePillarsStrip()

                                AuthActionDeckCard(
                                    isLoading = isLoading,
                                    errorMessage = errorMessage,
                                    lastSession = lastSession,
                                    offlineSummary = offlineSummary,
                                    onGoogleSignInClick = triggerGoogleSignIn,
                                    onOfflineModeClick = triggerOfflineMode,
                                    onDismissError = { errorMessage = null }
                                )

                                AuthTrustFooter(
                                    onOpenPrivacyPolicy = { showPrivacyPolicyDialog = true },
                                    onOpenAccessGuide = { showAccessGuideSheet = true }
                                )

                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPrivacyPolicyDialog) {
        SettingsPrivacyPolicyDialog(
            onDismiss = { showPrivacyPolicyDialog = false }
        )
    }

    if (showAccessGuideSheet) {
        AuthAccessGuideBottomSheet(
            onOpenContactDeveloper = {
                showAccessGuideSheet = false
                showContactDeveloperSheet = true
            },
            onDismiss = { showAccessGuideSheet = false }
        )
    }

    if (showContactDeveloperSheet) {
        ContactDeveloperBottomSheet(
            isOfflineMode = true,
            onShowSnackbar = { message ->
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(message)
                }
            },
            onDismiss = { showContactDeveloperSheet = false }
        )
    }
}

@Preview(name = "AuthScreen - Light", showBackground = true, widthDp = 390, heightDp = 844)
@Preview(
    name = "AuthScreen - Dark",
    showBackground = true,
    widthDp = 390,
    heightDp = 844,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun AuthScreenCompactPreview() {
    ToyaTheme(darkTheme = isSystemInDarkTheme()) {
        AuthScreen(
            onAuthSuccess = {},
            onEnterOfflineMode = {},
            offlineSummary = OfflineLocalSummary(pelangganCount = 18, transaksiCount = 42, pendingCount = 3),
            lastSession = LastSessionInfo(
                uid = "owner-1",
                email = "pemilik@santoya.id",
                displayName = "Budi Santoso",
                isOfflineLocal = false,
                role = DepotRole.OWNER,
                lastActiveAt = 1L
            ),
            onToggleThemeMode = {}
        )
    }
}

@Preview(name = "AuthScreen - Tablet", showBackground = true, widthDp = 960, heightDp = 640)
@Composable
private fun AuthScreenExpandedPreview() {
    ToyaTheme(darkTheme = false) {
        AuthScreen(
            onAuthSuccess = {},
            onEnterOfflineMode = {},
            offlineSummary = OfflineLocalSummary(),
            onToggleThemeMode = {}
        )
    }
}
