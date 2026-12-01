package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaOperationalTypography
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.PerawatanEvaluation
import com.example.util.PerawatanStatus

/**
 * Bagian "Operasional Depot": Baris 3 kartu horizontal ringkas sejajar (Produk, Kurir, dan Rawat RO)
 * dengan lencana ikon domain melingkar di sebelah kiri dan judul + status ringkas bertumpuk di sebelah kanan.
 */
@Composable
fun BentoOperationalSection(
    produkCount: Int,
    activeKurirCount: Int,
    perawatanReminders: List<PerawatanEvaluation>,
    isCompact: Boolean,
    onProdukClick: () -> Unit,
    onKurirClick: () -> Unit,
    onPerawatanClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSpaciousVertical: Boolean = false
) {
    val toyaColors = MaterialTheme.toyaColors
    val fontScale = LocalDensity.current.fontScale

    val overdueCount = perawatanReminders.count { it.status == PerawatanStatus.TERLAMBAT }
    val reminderCount = perawatanReminders.size
    val hasReminders = reminderCount > 0
    val isOverdue = overdueCount > 0

    val rawatBorderColor = when {
        isOverdue -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
        hasReminders -> toyaColors.warning.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val rawatBadgeBg = when {
        isOverdue -> MaterialTheme.colorScheme.errorContainer
        hasReminders -> toyaColors.warningContainer
        else -> toyaColors.successContainer
    }
    val rawatBadgeFg = when {
        isOverdue -> MaterialTheme.colorScheme.onErrorContainer
        hasReminders -> toyaColors.onWarningContainer
        else -> toyaColors.onSuccessContainer
    }
    val rawatBadgeBorder = when {
        isOverdue -> MaterialTheme.colorScheme.error
        hasReminders -> toyaColors.warning
        else -> toyaColors.success
    }
    val rawatSubtitle = when {
        isOverdue -> stringResource(R.string.dashboard_ops_rawat_ro_overdue_sub, overdueCount)
        hasReminders -> stringResource(R.string.dashboard_ops_rawat_ro_due_sub, reminderCount)
        else -> stringResource(R.string.dashboard_ops_rawat_ro_safe_sub)
    }
    val rawatSubtitleColor = when {
        isOverdue -> MaterialTheme.colorScheme.error
        hasReminders -> toyaColors.warning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val rawatDotColor = if (isOverdue) MaterialTheme.colorScheme.error else toyaColors.warning

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_bento_ops_section"),
        verticalArrangement = Arrangement.spacedBy(if (isSpaciousVertical) 8.dp else 5.dp)
    ) {
        Text(
            text = stringResource(R.string.dashboard_ops_section_title),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = if (isCompact) 14.5.sp else 15.5.sp,
                lineHeight = 20.sp
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isTightWidth = maxWidth < 345.dp || fontScale >= 1.2f
            val rowSpacing = if (isTightWidth) 6.dp else 8.dp
            val cardCompact = isCompact || isTightWidth
            val iconGlyphSize = if (isTightWidth) 15.dp else 17.dp

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(rowSpacing)
            ) {
                // 1. Kartu Horizontal Produk
                BentoOperationalCard(
                    iconContainerColor = toyaColors.successContainer,
                    iconBorderColor = toyaColors.success,
                    title = stringResource(R.string.dashboard_chip_produk),
                    subtitle = stringResource(R.string.dashboard_quick_ops_produk_short, produkCount),
                    subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    subtitleBold = false,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    showStatusDot = false,
                    statusDotColor = Color.Transparent,
                    contentDescriptionText = stringResource(R.string.dashboard_produk_card_cd),
                    testTagName = "dashboard_bento_menu_produk",
                    isCompact = cardCompact,
                    isTight = isTightWidth,
                    isSpaciousVertical = isSpaciousVertical,
                    onClick = onProdukClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    HydroGalonIcon(
                        tint = toyaColors.onSuccessContainer,
                        modifier = Modifier.size(iconGlyphSize)
                    )
                }

                // 2. Kartu Horizontal Kurir
                BentoOperationalCard(
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconBorderColor = MaterialTheme.colorScheme.primary,
                    title = stringResource(R.string.dashboard_chip_kurir),
                    subtitle = stringResource(R.string.dashboard_quick_ops_kurir_short, activeKurirCount),
                    subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    subtitleBold = false,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    showStatusDot = false,
                    statusDotColor = Color.Transparent,
                    contentDescriptionText = stringResource(R.string.dashboard_kurir_card_cd),
                    testTagName = "dashboard_bento_menu_kurir",
                    isCompact = cardCompact,
                    isTight = isTightWidth,
                    isSpaciousVertical = isSpaciousVertical,
                    onClick = onKurirClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    HydroCourierWaveIcon(
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(iconGlyphSize)
                    )
                }

                // 3. Kartu Horizontal Rawat RO
                BentoOperationalCard(
                    iconContainerColor = rawatBadgeBg,
                    iconBorderColor = rawatBadgeBorder,
                    title = stringResource(R.string.dashboard_ops_rawat_ro_title),
                    subtitle = rawatSubtitle,
                    subtitleColor = rawatSubtitleColor,
                    subtitleBold = hasReminders,
                    borderColor = rawatBorderColor,
                    showStatusDot = hasReminders,
                    statusDotColor = rawatDotColor,
                    contentDescriptionText = stringResource(R.string.dashboard_perawatan_card_cd),
                    testTagName = "dashboard_bento_menu_perawatan",
                    isCompact = cardCompact,
                    isTight = isTightWidth,
                    isSpaciousVertical = isSpaciousVertical,
                    onClick = onPerawatanClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    HydroMaintenanceWrenchIcon(
                        tint = rawatBadgeFg,
                        modifier = Modifier.size(iconGlyphSize)
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoOperationalCard(
    iconContainerColor: Color,
    iconBorderColor: Color,
    title: String,
    subtitle: String,
    subtitleColor: Color,
    subtitleBold: Boolean,
    borderColor: Color,
    showStatusDot: Boolean,
    statusDotColor: Color,
    contentDescriptionText: String,
    testTagName: String,
    isCompact: Boolean,
    isTight: Boolean,
    isSpaciousVertical: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    val cardShape = RoundedCornerShape(16.dp)
    val padH = if (isTight) 6.dp else 9.dp
    val padV = when {
        isCompact -> 7.dp
        isSpaciousVertical -> 11.dp
        else -> 8.dp
    }
    val innerGap = if (isTight) 5.dp else 7.dp
    val iconBoxSize = when {
        isTight -> 28.dp
        isSpaciousVertical -> 34.dp
        else -> 30.dp
    }
    val minCardHeight = when {
        isCompact -> 50.dp
        isSpaciousVertical -> 58.dp
        else -> 52.dp
    }

    Surface(
        shape = cardShape,
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, borderColor),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .defaultMinSize(minHeight = maxOf(ToyaSize.touchTarget, minCardHeight))
            .clip(cardShape)
            .pressClickEffect(onClick = onClick)
            .testTag(testTagName)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = contentDescriptionText
            }
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = maxOf(ToyaSize.touchTarget, minCardHeight))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = padH, vertical = padV),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(innerGap)
            ) {
                BentoOperationalIconBadge(
                    iconContainerColor = iconContainerColor,
                    iconBorderColor = iconBorderColor,
                    iconBoxSize = iconBoxSize,
                    showStatusDot = showStatusDot,
                    statusDotColor = statusDotColor,
                    dotRingColor = toyaColors.surfaceContainerLowest,
                    iconContent = iconContent
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    ToyaAdaptiveSingleLineText(
                        text = title,
                        style = ToyaOperationalTypography.statusLabel.copy(
                            fontSize = if (isTight) 11.5.sp else 12.5.sp,
                            lineHeight = 15.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        minFontSize = 8.5.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ToyaAdaptiveSingleLineText(
                        text = subtitle,
                        style = ToyaOperationalTypography.metaLabel.copy(
                            fontSize = if (isTight) 10.5.sp else 11.sp,
                            lineHeight = 14.sp
                        ),
                        fontWeight = if (subtitleBold) FontWeight.SemiBold else FontWeight.Normal,
                        color = subtitleColor,
                        minFontSize = 8.5.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoOperationalIconBadge(
    iconContainerColor: Color,
    iconBorderColor: Color,
    iconBoxSize: Dp,
    showStatusDot: Boolean,
    statusDotColor: Color,
    dotRingColor: Color,
    iconContent: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(iconBoxSize)
    ) {
        Surface(
            shape = CircleShape,
            color = iconContainerColor,
            border = BorderStroke(1.dp, iconBorderColor.copy(alpha = 0.28f)),
            shadowElevation = 0.dp,
            modifier = Modifier.size(iconBoxSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                iconContent()
            }
        }

        if (showStatusDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(statusDotColor)
                    .border(1.dp, dotRingColor, CircleShape)
            )
        }
    }
}
