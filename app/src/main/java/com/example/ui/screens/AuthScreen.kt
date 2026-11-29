package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.example.ui.icons.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.compose.ui.draw.clip
import com.example.R
import com.example.ui.theme.GoogleBrandBlue
import com.example.ui.theme.GoogleBrandGreen
import com.example.ui.theme.GoogleBrandRed
import com.example.ui.theme.GoogleBrandYellow
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.toyaColors
import com.example.util.GoogleSignInHelper
import com.example.util.LastSessionInfo
import com.example.util.OfflineLocalSummary

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onEnterOfflineMode: () -> Unit = {},
    offlineSummary: OfflineLocalSummary = OfflineLocalSummary(),
    lastSession: LastSessionInfo? = null,
    credentialManager: CredentialManager? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isInspection = LocalInspectionMode.current
    val isDarkTheme = MaterialTheme.toyaColors.isDark

    if (!isInspection && !view.isInEditMode) {
        SideEffect {
            val window = (context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDarkTheme
                controller.isAppearanceLightNavigationBars = !isDarkTheme
            }
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val activeCredentialManager = credentialManager ?: remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }

    val toyaColors = MaterialTheme.toyaColors

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("auth_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        val topWashColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.14f else 0.08f)
        val waveBackAccent = toyaColors.oceanWaveBack.copy(alpha = if (isDarkTheme) 0.14f else 0.10f)
        val waveFrontAccent = toyaColors.success.copy(alpha = if (isDarkTheme) 0.12f else 0.07f)
        val topWashBrush = remember(topWashColor) {
            Brush.verticalGradient(listOf(topWashColor, Color.Transparent))
        }
        Box(modifier = Modifier.fillMaxSize()) {
            // Aksen gelombang Aqua Clean halus di bagian atas layar masuk
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .align(Alignment.TopCenter)
            ) {
                drawRect(brush = topWashBrush)
                val w = size.width
                val h = size.height
                val backPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.62f)
                    cubicTo(
                        w * 0.72f, h * 0.86f,
                        w * 0.30f, h * 0.42f,
                        0f, h * 0.68f
                    )
                    close()
                }
                drawPath(path = backPath, color = waveBackAccent)
                val frontPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.48f)
                    cubicTo(
                        w * 0.65f, h * 0.28f,
                        w * 0.32f, h * 0.72f,
                        0f, h * 0.50f
                    )
                    close()
                }
                drawPath(path = frontPath, color = waveFrontAccent)
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isExpanded = maxWidth >= ToyaBreakpoint.mediumMax

            val brandingBlock: @Composable (Boolean) -> Unit = { _ ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val bannerHeight = if (isExpanded) 164.dp else 138.dp
                    val badgeSize = if (isExpanded) 82.dp else 74.dp
                    val bannerScrimBrush = remember(isDarkTheme, toyaColors.oceanHeroEnd) {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                toyaColors.oceanHeroEnd.copy(alpha = if (isDarkTheme) 0.56f else 0.28f)
                            )
                        )
                    }

                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 360.dp)
                            .height(bannerHeight + badgeSize / 2)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.xxl),
                            color = toyaColors.oceanHeroStart,
                            border = BorderStroke(
                                ToyaCardDefaults.borderWidth,
                                MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.42f else 0.24f)
                            ),
                            shadowElevation = ToyaCardDefaults.heroElevation,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(bannerHeight)
                                .testTag("auth_hero_banner")
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_auth_hero),
                                    contentDescription = stringResource(R.string.auth_hero_banner_cd),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(bannerScrimBrush)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
                            color = toyaColors.surfaceContainerLowest,
                            border = BorderStroke(
                                2.dp,
                                MaterialTheme.colorScheme.background
                            ),
                            shadowElevation = ToyaCardDefaults.heroElevation,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(badgeSize)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(11.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.logo_santoya),
                                    contentDescription = stringResource(R.string.auth_logo_cd),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.auth_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        letterSpacing = (-0.5).sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = stringResource(R.string.auth_slogan),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .testTag("auth_slogan_text")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(R.string.auth_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp,
                        modifier = Modifier.widthIn(max = 310.dp)
                    )

                    if (lastSession != null && !lastSession.isOfflineLocal && lastSession.email.isNotBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = toyaColors.sheetSurface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.auth_last_session_label, lastSession.email),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            val actionsBlock: @Composable () -> Unit = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val signInShape = RoundedCornerShape(ToyaRadius.pill)
                    val signInBrush = remember(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd, isLoading) {
                        val alpha = if (isLoading) 0.65f else 1f
                        Brush.horizontalGradient(
                            colors = listOf(
                                toyaColors.oceanHeroStart.copy(alpha = alpha),
                                toyaColors.oceanHeroEnd.copy(alpha = alpha)
                            )
                        )
                    }
                    Button(
                        onClick = {
                            if (isLoading) return@Button
                            errorMessage = null
                            GoogleSignInHelper.signIn(
                                context = context,
                                credentialManager = activeCredentialManager,
                                coroutineScope = coroutineScope,
                                onLoadingChange = { isLoading = it },
                                onSuccess = onAuthSuccess,
                                onError = { err -> errorMessage = err }
                            )
                        },
                        enabled = !isLoading,
                        shape = signInShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = toyaColors.onHero,
                            disabledContainerColor = Color.Transparent,
                            disabledContentColor = toyaColors.onHero
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(signInShape)
                            .background(brush = signInBrush, shape = signInShape)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = toyaColors.onHero,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.auth_signing_in),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.toyaColors.surfaceContainerLowest,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            GoogleMonogramIcon(modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(R.string.auth_sign_in_google),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.1.sp
                                    )
                                }
                                Icon(
                                    imageVector = IconixtoIcons.Linear.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(ToyaIconSize.md)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        Text(
                            text = stringResource(R.string.auth_or_divider),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val hasLocalOfflineData = offlineSummary.hasAnyData
                    val offlineTitleColor = if (hasLocalOfflineData) {
                        toyaColors.onWarningContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    val offlineSubColor = if (hasLocalOfflineData) {
                        toyaColors.onWarningContainer.copy(alpha = 0.82f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Button(
                        onClick = {
                            if (!isLoading) onEnterOfflineMode()
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        border = BorderStroke(
                            1.dp,
                            if (hasLocalOfflineData) {
                                toyaColors.warning.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasLocalOfflineData) {
                                toyaColors.warningContainer
                            } else {
                                toyaColors.surfaceContainerLow
                            },
                            contentColor = offlineTitleColor
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag(if (hasLocalOfflineData) "offline_resume_button" else "offline_login_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (hasLocalOfflineData) {
                                        toyaColors.warning.copy(alpha = 0.16f)
                                    } else {
                                        toyaColors.sheetSurface
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (hasLocalOfflineData) {
                                            toyaColors.warning.copy(alpha = 0.28f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = IconixtoIcons.Linear.CloudOff,
                                            contentDescription = null,
                                            tint = if (hasLocalOfflineData) {
                                                toyaColors.onWarningContainer
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            modifier = Modifier.size(ToyaIconSize.md)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (hasLocalOfflineData) {
                                            stringResource(R.string.auth_offline_resume_btn)
                                        } else {
                                            stringResource(R.string.auth_offline_login_btn)
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = offlineTitleColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (hasLocalOfflineData) {
                                            stringResource(
                                                R.string.auth_offline_resume_summary,
                                                offlineSummary.pelangganCount,
                                                offlineSummary.transaksiCount
                                            )
                                        } else {
                                            stringResource(R.string.auth_offline_login_subtitle)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = offlineSubColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = IconixtoIcons.Linear.ArrowForward,
                                contentDescription = null,
                                tint = offlineSubColor,
                                modifier = Modifier.size(ToyaIconSize.md)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = errorMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.md),
                                color = MaterialTheme.colorScheme.errorContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(ToyaIconSize.md)
                                    )
                                    Text(
                                        text = errorMessage ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = stringResource(R.string.auth_footer_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    androidx.compose.material3.TextButton(
                        onClick = { showPrivacyPolicyDialog = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("auth_privacy_policy_button")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.auth_privacy_policy_link),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

                if (isExpanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.95f)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            brandingBlock(true)
                        }
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.xxl),
                            color = toyaColors.sheetSurface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .weight(1.05f)
                                .widthIn(max = 480.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                actionsBlock()
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        brandingBlock(false)
                        Spacer(modifier = Modifier.height(28.dp))
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.xxl),
                            color = toyaColors.sheetSurface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 0.dp,
                            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 22.dp, vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                actionsBlock()
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPrivacyPolicyDialog) {
        com.example.ui.screens.settings.SettingsPrivacyPolicyDialog(
            onDismiss = { showPrivacyPolicyDialog = false }
        )
    }
}



@Composable
private fun GoogleMonogramIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.22f
        val diameter = size.minDimension - strokeWidth
        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
        val arcSize = Size(diameter, diameter)
        val style = Stroke(width = strokeWidth, cap = StrokeCap.Round)

        drawArc(
            color = GoogleBrandRed,
            startAngle = -145f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        drawArc(
            color = GoogleBrandYellow,
            startAngle = 135f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        drawArc(
            color = GoogleBrandGreen,
            startAngle = 45f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        drawArc(
            color = GoogleBrandBlue,
            startAngle = -15f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        drawLine(
            color = GoogleBrandBlue,
            start = Offset(size.width * 0.52f, size.height * 0.5f),
            end = Offset(size.width * 0.92f, size.height * 0.5f),
            strokeWidth = strokeWidth * 0.9f,
            cap = StrokeCap.Round
        )
    }
}
