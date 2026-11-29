package com.example.ui.components

import android.provider.Settings as AndroidSettings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Logout
import com.example.ui.icons.Settings
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.RealtimeSyncState
import kotlin.math.PI
import kotlin.math.sin

private fun buildSinusoidalWavePath(
    path: Path,
    width: Float,
    height: Float,
    baseYRatio: Float,
    amplitudeRatio: Float,
    cycles: Float,
    phase: Float
) {
    path.reset()
    if (width <= 0f || height <= 0f) return
    val baseY = height * baseYRatio
    val amplitude = height * amplitudeRatio
    val steps = (width / 12f).toInt().coerceAtLeast(24)
    val twoPi = (2.0 * PI).toFloat()

    path.moveTo(0f, baseY + amplitude * sin(phase))
    for (i in 1..steps) {
        val progress = i.toFloat() / steps
        val x = width * progress
        val y = baseY + amplitude * sin(progress * cycles * twoPi + phase)
        path.lineTo(x, y)
    }
    path.lineTo(width, height)
    path.lineTo(0f, height)
    path.close()
}

/**
 * Header Beranda TOYA bergaya Kartu Kapsul Mengambang dengan Aksen Air Lembut:
 * - Kartu kapsul mengambang (`RoundedCornerShape(ToyaRadius.bentoCard)`) dengan garis tepi lembut & bayangan halus.
 * - Kanvas gelombang air organik & kilau radial cyan halus di dalam permukaan kartu.
 * - Kiri: Lencana tetesan air (dengan indikator titik bila perawatan RO jatuh tempo), sapaan waktu + tanggal hari ini, dan nama depot tebal.
 * - Ketuk area identitas (khusus Pemilik) untuk membuka dialog pengeditan profil & kop struk depot.
 * - Kanan: Status sinkronisasi ringkas dan tombol Pengaturan / Keluar.
 */
@Composable
fun WaveHeader(
    title: String,
    subtitle: String,
    syncState: RealtimeSyncState,
    isKaryawan: Boolean,
    onSyncClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSignOutClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    maxContentWidth: androidx.compose.ui.unit.Dp = ToyaBreakpoint.sheetMaxWidth,
    dateText: String = "",
    hasMaintenanceReminder: Boolean = false,
    onIdentityClick: (() -> Unit)? = null,
    // Optional compatibility parameters preserved
    leftKpiLabel: String = "",
    leftKpiAmount: Double = 0.0,
    onLeftKpiClick: (() -> Unit)? = null,
    rightKpiLabel: String = "",
    rightKpiAmount: Double = 0.0,
    rightKpiNegative: Boolean = false,
    onRightKpiClick: (() -> Unit)? = null,
    progressPercent: Int? = null,
    progressTrailingText: String = "",
    progressInsightText: String = "",
    onProgressClick: (() -> Unit)? = null,
    todayGalonText: String = "",
    onTodayGalonClick: (() -> Unit)? = null,
    monthGalonActualText: String = "",
    monthGalonEstimateText: String = "",
    monthGalonCd: String = "",
    onMonthGalonClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val animatorsEnabled = remember(context, isInspection) {
        if (isInspection) {
            false
        } else {
            try {
                AndroidSettings.Global.getFloat(
                    context.contentResolver,
                    AndroidSettings.Global.ANIMATOR_DURATION_SCALE,
                    1f
                ) > 0f
            } catch (_: Exception) {
                true
            }
        }
    }

    val wavePhaseState = if (animatorsEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "wave_header_motion")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_header_phase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val glowPhaseState = if (animatorsEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "wave_header_glow")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wave_header_glow_shift"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val toyaColors = MaterialTheme.toyaColors
    val heroTextColor = toyaColors.onHero
    val heroSubtitleColor = toyaColors.onHeroMuted
    val darkPrimaryAccent = MaterialTheme.colorScheme.primary
    val cardBorderColor = if (toyaColors.isDark) {
        darkPrimaryAccent.copy(alpha = 0.34f)
    } else {
        heroTextColor.copy(alpha = 0.24f)
    }
    val glowTintColor = if (toyaColors.isDark) darkPrimaryAccent else heroTextColor
    val primaryGlowBaseAlpha = if (toyaColors.isDark) 0.10f else 0.14f
    val primaryGlowSwingAlpha = if (toyaColors.isDark) 0.04f else 0.07f
    val secondaryGlowBaseAlpha = if (toyaColors.isDark) 0.05f else 0.06f
    val secondaryGlowSwingAlpha = if (toyaColors.isDark) 0.03f else 0.04f
    val capsuleShape = RoundedCornerShape(com.example.ui.theme.ToyaCardDefaults.cornerRadius)
    val headerBrush = remember(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd) {
        Brush.linearGradient(
            colors = listOf(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd)
        )
    }

    val effectiveSubtitle = when {
        subtitle.isNotBlank() && dateText.isNotBlank() ->
            stringResource(R.string.dashboard_header_greeting_date_fmt, subtitle, dateText)
        dateText.isNotBlank() -> dateText
        else -> subtitle
    }
    val editProfileCd = stringResource(R.string.dashboard_header_edit_profile_cd)
    val maintenanceDueCd = stringResource(R.string.dashboard_header_maintenance_due_cd)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(
                horizontal = ToyaSpacing.pageHorizontal,
                vertical = if (isCompact) 4.dp else 8.dp
            )
    ) {
        Surface(
            shape = capsuleShape,
            color = toyaColors.oceanHeroStart,
            border = BorderStroke(com.example.ui.theme.ToyaCardDefaults.borderWidth, cardBorderColor),
            shadowElevation = com.example.ui.theme.ToyaCardDefaults.heroElevation,
            modifier = Modifier
                .widthIn(max = maxContentWidth)
                .fillMaxWidth()
                .testTag("dashboard_wave_header")
        ) {
            val backWavePath = remember { Path() }
            val frontWavePath = remember { Path() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(capsuleShape)
                    .background(headerBrush)
                    .drawBehind {
                        val w = size.width
                        val h = size.height
                        val phase = wavePhaseState.value
                        val glow = glowPhaseState.value

                        val primaryGlowCenter = Offset(
                            x = w * (0.12f + 0.14f * glow),
                            y = h * (0.20f + 0.10f * glow)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    glowTintColor.copy(alpha = primaryGlowBaseAlpha + primaryGlowSwingAlpha * glow),
                                    glowTintColor.copy(alpha = 0f)
                                ),
                                center = primaryGlowCenter,
                                radius = h * 1.45f
                            ),
                            radius = h * 1.45f,
                            center = primaryGlowCenter
                        )

                        val secondaryGlowCenter = Offset(
                            x = w * (0.84f - 0.10f * glow),
                            y = h * 0.18f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    glowTintColor.copy(alpha = secondaryGlowBaseAlpha + secondaryGlowSwingAlpha * glow),
                                    glowTintColor.copy(alpha = 0f)
                                ),
                                center = secondaryGlowCenter,
                                radius = h * 1.15f
                            ),
                            radius = h * 1.15f,
                            center = secondaryGlowCenter
                        )

                        buildSinusoidalWavePath(
                            path = backWavePath,
                            width = w,
                            height = h,
                            baseYRatio = 0.72f,
                            amplitudeRatio = 0.085f,
                            cycles = 1.45f,
                            phase = phase
                        )
                        drawPath(
                            path = backWavePath,
                            color = toyaColors.oceanWaveBack
                        )

                        buildSinusoidalWavePath(
                            path = frontWavePath,
                            width = w,
                            height = h,
                            baseYRatio = 0.82f,
                            amplitudeRatio = 0.065f,
                            cycles = 1.90f,
                            phase = -phase + 1.4f
                        )
                        drawPath(
                            path = frontWavePath,
                            color = toyaColors.oceanWaveFront
                        )
                    }
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (isCompact) 10.dp else 12.dp,
                            end = if (isCompact) 8.dp else 10.dp,
                            top = if (isCompact) 7.dp else 9.dp,
                            bottom = if (isCompact) 7.dp else 9.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Area Identitas Kiri: Lencana Tetesan Air + Sapaan/Tanggal + Nama Depot
                    val identityModifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(RoundedCornerShape(com.example.ui.theme.ToyaRadius.md))
                        .then(
                            if (onIdentityClick != null) {
                                Modifier
                                    .pressClickEffect(onClick = onIdentityClick)
                                    .semantics(mergeDescendants = true) {
                                        this.contentDescription = "$title, $effectiveSubtitle. $editProfileCd"
                                        this.role = Role.Button
                                    }
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("dashboard_header_identity_area")

                    Row(
                        modifier = identityModifier,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val badgeSize = if (isCompact) 36.dp else 40.dp
                        val badgeShape = RoundedCornerShape(if (isCompact) ToyaRadius.sm else ToyaRadius.DEFAULT)

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(badgeSize)
                                .testTag("dashboard_header_hydro_badge")
                        ) {
                            Surface(
                                shape = badgeShape,
                                color = toyaColors.surfaceContainerLowest,
                                border = BorderStroke(
                                    width = com.example.ui.theme.ToyaCardDefaults.borderWidth,
                                    color = heroTextColor.copy(alpha = 0.65f)
                                ),
                                shadowElevation = 0.dp,
                                modifier = Modifier.size(badgeSize)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(if (isCompact) 5.dp else 6.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.logo_santoya),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            if (hasMaintenanceReminder) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.error,
                                    border = BorderStroke(1.5.dp, heroTextColor),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 2.dp, y = (-2).dp)
                                        .size(10.dp)
                                        .semantics {
                                            this.contentDescription = maintenanceDueCd
                                        }
                                        .testTag("dashboard_header_maintenance_dot")
                                ) {}
                            }
                        }

                        Spacer(modifier = Modifier.width(if (isCompact) 10.dp else 12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = effectiveSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = heroSubtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("dashboard_header_date_subtitle")
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = if (isCompact) 17.sp else 19.sp,
                                    lineHeight = if (isCompact) 22.sp else 25.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = heroTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Area Kontrol Kanan: Pill Status Sinkronisasi + Pengaturan / Keluar (kapsul selaras dock bawah)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RealtimeSyncStatusPill(
                            syncState = syncState,
                            compact = true,
                            onClick = onSyncClick,
                            modifier = Modifier.testTag("dashboard_sync_pill")
                        )

                        val actionPillShape = RoundedCornerShape(ToyaRadius.pill)
                        if (!isKaryawan) {
                            val settingsCd = stringResource(R.string.dashboard_settings_cd)
                            ToyaSettingsCapsuleButton(
                                contentDescription = settingsCd,
                                onClick = onSettingsClick,
                                onHeroSurface = true,
                                modifier = Modifier.testTag("dashboard_settings_button")
                            )
                        } else if (onSignOutClick != null) {
                            val signOutCd = stringResource(R.string.dashboard_sign_out_cd)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .sizeIn(minWidth = ToyaSize.touchTarget, minHeight = ToyaSize.touchTarget)
                                    .clip(actionPillShape)
                                    .pressClickEffect(pressedScale = 0.92f, onClick = onSignOutClick)
                                    .semantics(mergeDescendants = true) {
                                        this.contentDescription = signOutCd
                                        this.role = Role.Button
                                    }
                                    .testTag("dashboard_karyawan_sign_out_button")
                            ) {
                                Surface(
                                    shape = actionPillShape,
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    border = BorderStroke(
                                        com.example.ui.theme.ToyaCardDefaults.borderWidth,
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.42f)
                                    ),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .width(44.dp)
                                        .height(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = IconixtoIcons.Linear.Logout,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(ToyaIconSize.xl)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
