package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ToyaIconBadge
import com.example.ui.components.pureAzureHeroWaves
import com.example.ui.icons.ArrowForward
import com.example.ui.icons.CloudOff
import com.example.ui.icons.IconixtoIcons
import com.example.ui.theme.GoogleBrandBlue
import com.example.ui.theme.GoogleBrandGreen
import com.example.ui.theme.GoogleBrandRed
import com.example.ui.theme.GoogleBrandYellow
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaOperationalTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.LastSessionInfo
import com.example.util.OfflineLocalSummary

/**
 * Kartu Aksi Masuk utama TOYA (Pure Azure & Toska) mencakup:
 * - Tajuk operasional + pil Offline-First
 * - Kartu Sesi Terakhir (jika pernah masuk dengan Google)
 * - CTA utama Masuk dengan Google (gradien Pure Azure + kilau atas + Google Monogram)
 * - CTA sekunder Mode Offline / Lanjut Mode Offline dengan ringkasan data lokal
 * - Banner kesalahan inline yang dapat ditutup
 */
@Composable
internal fun AuthActionDeckCard(
    isLoading: Boolean,
    errorMessage: String?,
    lastSession: LastSessionInfo?,
    offlineSummary: OfflineLocalSummary,
    onGoogleSignInClick: () -> Unit,
    onOfflineModeClick: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val cardShape = RoundedCornerShape(ToyaRadius.xxl)

    Surface(
        shape = cardShape,
        color = toyaColors.heroCardSurface,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.heroElevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .pureAzureHeroWaves(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.auth_card_heading),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.successContainer,
                    border = BorderStroke(1.dp, toyaColors.success.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(toyaColors.success)
                        )
                        Text(
                            text = stringResource(R.string.auth_card_offline_first_pill),
                            style = ToyaOperationalTypography.statusLabel,
                            fontWeight = FontWeight.Bold,
                            color = toyaColors.onSuccessContainer,
                            maxLines = 1
                        )
                    }
                }
            }

            if (lastSession != null && !lastSession.isOfflineLocal && lastSession.email.isNotBlank()) {
                AuthLastSessionCard(lastSession = lastSession)
            }

            AuthGoogleSignInButton(
                isLoading = isLoading,
                onClick = onGoogleSignInClick
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                )
                Text(
                    text = stringResource(R.string.auth_or_divider),
                    style = ToyaOperationalTypography.metaLabel,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                )
            }

            AuthOfflineActionButton(
                offlineSummary = offlineSummary,
                enabled = !isLoading,
                onClick = onOfflineModeClick
            )

            AnimatedVisibility(
                visible = errorMessage != null,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
            ) {
                AuthErrorBanner(
                    message = errorMessage.orEmpty(),
                    onDismiss = onDismissError
                )
            }
        }
    }
}

@Composable
private fun AuthGoogleSignInButton(
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val shape = RoundedCornerShape(ToyaRadius.pill)
    val specularColor = toyaColors.onHero
    val buttonBrush = remember(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd, isLoading) {
        val alpha = if (isLoading) 0.72f else 1f
        Brush.horizontalGradient(
            colors = listOf(
                toyaColors.oceanHeroStart.copy(alpha = alpha),
                toyaColors.oceanHeroEnd.copy(alpha = alpha)
            )
        )
    }

    Surface(
        shape = shape,
        color = Color.Transparent,
        shadowElevation = if (isLoading) 0.dp else ToyaCardDefaults.heroElevation,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(shape)
            .background(brush = buttonBrush, shape = shape)
            .drawWithCache {
                val specularBrush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        specularColor.copy(alpha = 0.34f),
                        Color.Transparent
                    )
                )
                val y = 1.dp.toPx()
                val stroke = 1.1.dp.toPx()
                onDrawWithContent {
                    drawContent()
                    drawLine(
                        brush = specularBrush,
                        start = Offset(size.width * 0.14f, y),
                        end = Offset(size.width * 0.86f, y),
                        strokeWidth = stroke
                    )
                }
            }
            .pressClickEffect(
                enabled = !isLoading,
                pressedScale = 0.98f,
                onClick = onClick
            )
            .semantics(mergeDescendants = true) {}
            .testTag("google_sign_in_button")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            AnimatedContent(
                targetState = isLoading,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "google_sign_in_content",
                modifier = Modifier.fillMaxWidth()
            ) { loading ->
                if (loading) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = toyaColors.onHero,
                            strokeWidth = 2.2.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.auth_signing_in),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = toyaColors.onHero
                        )
                    }
                } else {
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
                                color = toyaColors.onHero,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    GoogleMonogramIcon(modifier = Modifier.size(18.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.auth_sign_in_google),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = toyaColors.onHero,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = toyaColors.onHero.copy(alpha = 0.16f),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.ArrowForward,
                                    contentDescription = null,
                                    tint = toyaColors.onHero,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthOfflineActionButton(
    offlineSummary: OfflineLocalSummary,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val hasLocalData = offlineSummary.hasAnyData
    val cardShape = RoundedCornerShape(ToyaRadius.lg)

    val containerBg = if (hasLocalData) toyaColors.warningContainer else toyaColors.surfaceContainerLow
    val borderColor = if (hasLocalData) {
        toyaColors.warning.copy(alpha = 0.42f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val titleColor = if (hasLocalData) toyaColors.onWarningContainer else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (hasLocalData) {
        toyaColors.onWarningContainer.copy(alpha = 0.84f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val badgeBg = if (hasLocalData) {
        toyaColors.warning.copy(alpha = 0.18f)
    } else {
        toyaColors.pastelBlueCard
    }
    val badgeTint = if (hasLocalData) toyaColors.onWarningContainer else MaterialTheme.colorScheme.primary
    val badgeBorder = if (hasLocalData) {
        toyaColors.warning.copy(alpha = 0.34f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = cardShape,
        border = BorderStroke(ToyaCardDefaults.borderWidth, borderColor),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerBg,
            contentColor = titleColor,
            disabledContainerColor = containerBg.copy(alpha = 0.65f),
            disabledContentColor = titleColor.copy(alpha = 0.65f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag(if (hasLocalData) "offline_resume_button" else "offline_login_button")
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
                ToyaIconBadge(
                    containerColor = badgeBg,
                    borderColor = badgeBorder,
                    size = 40.dp,
                    cornerRadius = ToyaRadius.sm
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Bulk.CloudOff,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(ToyaIconSize.md)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (hasLocalData) R.string.auth_offline_resume_btn
                                else R.string.auth_offline_login_btn
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (hasLocalData && offlineSummary.pendingCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = toyaColors.warning.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = stringResource(R.string.auth_offline_pending_merge_pill),
                                    style = ToyaOperationalTypography.statusLabel.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = titleColor,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    if (hasLocalData) {
                        Text(
                            text = stringResource(
                                R.string.auth_offline_resume_summary,
                                offlineSummary.pelangganCount,
                                offlineSummary.transaksiCount
                            ),
                            style = ToyaOperationalTypography.metaLabel,
                            color = subtitleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = IconixtoIcons.Linear.ArrowForward,
                contentDescription = null,
                tint = subtitleColor,
                modifier = Modifier.size(ToyaIconSize.md)
            )
        }
    }
}

@Composable
internal fun GoogleMonogramIcon(modifier: Modifier = Modifier) {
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
