package com.example.ui.screens.auth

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.toyaColors
import kotlin.math.PI
import kotlin.math.sin

private fun buildAuthWavePath(
    width: Float,
    height: Float,
    baseYRatio: Float,
    amplitudeRatio: Float,
    cycles: Float,
    phase: Float
): Path {
    val path = Path()
    if (width <= 0f || height <= 0f) return path
    val baseY = height * baseYRatio
    val amplitude = height * amplitudeRatio
    val steps = (width / 12f).toInt().coerceAtLeast(28)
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
    return path
}

/**
 * Latar hero atmosferik Pure Azure & Toska dengan foto gelombang air murni,
 * kilau radial, dan ombak sinusoidal ganda (selaras dengan WaveHeader).
 */
@Composable
internal fun AuthOceanHeroBackgroundLayer(
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val isDark = toyaColors.isDark
    val heroStart = toyaColors.oceanHeroStart
    val heroEnd = toyaColors.oceanHeroEnd
    val waterCyan = toyaColors.waterCyan
    val waveBack = toyaColors.oceanWaveBack
    val waveFront = toyaColors.oceanWaveFront
    val glowColor = if (isDark) MaterialTheme.colorScheme.primary else toyaColors.onHero

    val oceanBrush = remember(heroStart, heroEnd, waterCyan, isDark) {
        Brush.linearGradient(
            colors = listOf(
                heroStart,
                heroEnd,
                if (isDark) heroEnd else waterCyan
            )
        )
    }
    val scrimBrush = remember(heroStart, heroEnd, isDark) {
        Brush.verticalGradient(
            colors = listOf(
                heroStart.copy(alpha = if (isDark) 0.72f else 0.60f),
                heroEnd.copy(alpha = if (isDark) 0.84f else 0.72f),
                heroEnd.copy(alpha = if (isDark) 0.94f else 0.88f)
            )
        )
    }

    Box(
        modifier = modifier
            .background(oceanBrush)
            .testTag("auth_hero_banner")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_auth_hero),
            contentDescription = stringResource(R.string.auth_hero_banner_cd),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (isDark) 0.24f else 0.34f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimBrush)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height

                    val leftGlowCenter = Offset(w * 0.16f, h * 0.20f)
                    val leftGlowRadius = (w * 0.62f).coerceAtLeast(1f)
                    val leftGlowBrush = Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = if (isDark) 0.16f else 0.22f),
                            Color.Transparent
                        ),
                        center = leftGlowCenter,
                        radius = leftGlowRadius
                    )

                    val rightGlowCenter = Offset(w * 0.86f, h * 0.30f)
                    val rightGlowRadius = (w * 0.54f).coerceAtLeast(1f)
                    val rightGlowBrush = Brush.radialGradient(
                        colors = listOf(
                            waterCyan.copy(alpha = if (isDark) 0.22f else 0.26f),
                            Color.Transparent
                        ),
                        center = rightGlowCenter,
                        radius = rightGlowRadius
                    )

                    val backWave = buildAuthWavePath(
                        width = w,
                        height = h,
                        baseYRatio = 0.76f,
                        amplitudeRatio = 0.065f,
                        cycles = 1.35f,
                        phase = 0.5f
                    )
                    val frontWave = buildAuthWavePath(
                        width = w,
                        height = h,
                        baseYRatio = 0.84f,
                        amplitudeRatio = 0.055f,
                        cycles = 1.75f,
                        phase = 2.1f
                    )

                    onDrawBehind {
                        drawCircle(
                            brush = leftGlowBrush,
                            radius = leftGlowRadius,
                            center = leftGlowCenter
                        )
                        drawCircle(
                            brush = rightGlowBrush,
                            radius = rightGlowRadius,
                            center = rightGlowCenter
                        )
                        drawPath(path = backWave, color = waveBack)
                        drawPath(path = frontWave, color = waveFront)
                    }
                }
        )
    }
}

/**
 * Header Hero penuh (Edge-to-Edge) untuk layar HP vertikal / Compact.
 */
@Composable
internal fun AuthCompactOceanHero(
    isDarkTheme: Boolean,
    isShortHeight: Boolean,
    onToggleThemeMode: (() -> Unit)?,
    onOpenAccessGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val emblemSize = if (isShortHeight) 66.dp else 76.dp
    val bottomOverlapClearance = if (isShortHeight) 36.dp else 44.dp

    Box(modifier = modifier.fillMaxWidth()) {
        AuthOceanHeroBackgroundLayer(modifier = Modifier.matchParentSize())

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = bottomOverlapClearance),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuthTopUtilityBar(
                isDarkTheme = isDarkTheme,
                onHeroSurface = true,
                onToggleThemeMode = onToggleThemeMode,
                onOpenAccessGuide = onOpenAccessGuide
            )

            Spacer(modifier = Modifier.height(if (isShortHeight) 10.dp else 16.dp))

            AuthBrandEmblemAndIdentity(
                emblemSize = emblemSize,
                isCompactVertical = isShortHeight
            )
        }
    }
}

/**
 * Emblem logo Santoya RO berbingkai halo air konsentris + wordmark TOYA + pil slogan.
 */
@Composable
internal fun AuthBrandEmblemAndIdentity(
    emblemSize: Dp,
    isCompactVertical: Boolean,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val onHero = toyaColors.onHero
    val onHeroMuted = toyaColors.onHeroMuted
    val haloOuterSize = emblemSize + 20.dp
    val haloInnerSize = emblemSize + 10.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(haloOuterSize)
        ) {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.xxl),
                color = onHero.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, onHero.copy(alpha = 0.18f)),
                modifier = Modifier.size(haloOuterSize)
            ) {}
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = onHero.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, onHero.copy(alpha = 0.28f)),
                modifier = Modifier.size(haloInnerSize)
            ) {}
            Surface(
                shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
                color = toyaColors.surfaceContainerLowest,
                border = BorderStroke(1.5.dp, onHero.copy(alpha = 0.90f)),
                shadowElevation = ToyaCardDefaults.heroElevation,
                modifier = Modifier.size(emblemSize)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isCompactVertical) 9.dp else 11.dp)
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

        Spacer(modifier = Modifier.height(if (isCompactVertical) 10.dp else 12.dp))

        Text(
            text = stringResource(R.string.auth_title),
            style = if (isCompactVertical) {
                MaterialTheme.typography.headlineLarge
            } else {
                MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp, lineHeight = 34.sp)
            },
            fontWeight = FontWeight.ExtraBold,
            color = onHero,
            letterSpacing = (-0.6).sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            shape = RoundedCornerShape(ToyaRadius.pill),
            color = onHero.copy(alpha = if (toyaColors.isDark) 0.14f else 0.18f),
            border = BorderStroke(1.dp, onHero.copy(alpha = 0.30f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(toyaColors.heroEmeraldDot)
                )
                Text(
                    text = stringResource(R.string.auth_slogan),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = onHero,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("auth_slogan_text")
                )
            }
        }
    }
}
