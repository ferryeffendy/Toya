package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.icons.*
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaOperationalTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.PerawatanAnalyticsEngine
import com.example.util.PerawatanEvaluation
import com.example.util.PerawatanStatus
import com.example.util.RoMembraneCalculator
import com.example.util.TdsTrendPoint
import com.example.util.TdsWaterQuality
import com.example.viewmodel.RoMembraneUiState
import kotlin.math.roundToInt

/**
 * Snapshot pembacaan TDS terbaru untuk ditampilkan pada Horizontal TDS Meter Bar di Beranda.
 */
@Immutable
data class DashboardTdsSnapshot(
    val tdsJadiPpm: Double? = null,
    val tdsBakuPpm: Double? = null,
    val rejectionPercent: Double? = null,
    val quality: TdsWaterQuality? = null,
    val markerFraction: Float = 0f
) {
    val isMeasured: Boolean get() = tdsJadiPpm != null
}

/**
 * Menghitung posisi proporsional marker pada Horizontal TDS Meter Bar 3-Zona Standar WHO:
 * - Zona 1 (0..50 ppm, RO Murni): menempati 0% .. 38% lebar bar
 * - Zona 2 (50..300 ppm, Layak WHO): menempati 38% .. 75% lebar bar
 * - Zona 3 (300..600+ ppm, Perlu Cek): menempati 75% .. 100% lebar bar
 */
fun computeTdsBarMarkerFraction(tdsJadiPpm: Double): Float {
    val safe = tdsJadiPpm.coerceAtLeast(0.0)
    return when {
        safe <= PerawatanAnalyticsEngine.TDS_PURE_MAX_PPM -> {
            ((safe / PerawatanAnalyticsEngine.TDS_PURE_MAX_PPM) * 0.38).toFloat()
        }
        safe <= PerawatanAnalyticsEngine.TDS_ACCEPTABLE_MAX_PPM -> {
            val span = PerawatanAnalyticsEngine.TDS_ACCEPTABLE_MAX_PPM - PerawatanAnalyticsEngine.TDS_PURE_MAX_PPM
            (0.38 + ((safe - PerawatanAnalyticsEngine.TDS_PURE_MAX_PPM) / span) * 0.37).toFloat()
        }
        else -> {
            val extra = (safe - PerawatanAnalyticsEngine.TDS_ACCEPTABLE_MAX_PPM)
                .coerceAtMost(PerawatanAnalyticsEngine.TDS_ACCEPTABLE_MAX_PPM)
            (0.75 + (extra / PerawatanAnalyticsEngine.TDS_ACCEPTABLE_MAX_PPM) * 0.25).toFloat()
        }
    }.coerceIn(0.02f, 0.98f)
}

/**
 * Mengambil snapshot TDS terbaru dari riwayat perawatan (`latestTdsPoint`) dengan fallback
 * ke input terakhir yang tersimpan di `RoMembraneUiState`.
 */
fun resolveDashboardTdsSnapshot(
    latestTdsPoint: TdsTrendPoint?,
    roState: RoMembraneUiState
): DashboardTdsSnapshot {
    val fallbackJadi = RoMembraneCalculator.parseDecimalInput(roState.tdsJadiInput, allowThousandsDot = true)
        ?.takeIf { it >= 0.0 }
    val fallbackBaku = RoMembraneCalculator.parseDecimalInput(roState.tdsBakuInput, allowThousandsDot = true)
        ?.takeIf { it > 0.0 }

    val effectiveJadi = latestTdsPoint?.tdsJadiPpm ?: roState.result?.tdsJadiPpm ?: fallbackJadi
    if (effectiveJadi == null) {
        return DashboardTdsSnapshot()
    }
    val effectiveBaku = latestTdsPoint?.tdsBakuPpm ?: roState.result?.tdsBakuPpm ?: fallbackBaku
    val effectiveRej = latestTdsPoint?.rejectionPercent
        ?: roState.result?.rejectionPercent
        ?: if (effectiveBaku != null && effectiveBaku > 0.0 && effectiveJadi <= effectiveBaku) {
            (((effectiveBaku - effectiveJadi) / effectiveBaku) * 100.0).coerceIn(0.0, 100.0)
        } else {
            null
        }
    val quality = PerawatanAnalyticsEngine.classifyTdsQuality(effectiveJadi)
    return DashboardTdsSnapshot(
        tdsJadiPpm = effectiveJadi,
        tdsBakuPpm = effectiveBaku,
        rejectionPercent = effectiveRej,
        quality = quality,
        markerFraction = computeTdsBarMarkerFraction(effectiveJadi)
    )
}

/**
 * Kartu Bento 4: Horizontal TDS Meter Bar berstandar WHO dengan tata letak bertingkat 4-baris
 * atas-bawah (Header + Tombol, Angka + Status WHO, Bar 3-Zona + Skala, Info Air Baku & Rejeksi)
 * agar tidak ada teks atau badge status yang terpotong.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BentoHorizontalTdsMeterCard(
    snapshot: DashboardTdsSnapshot,
    isKaryawan: Boolean,
    isCompact: Boolean,
    onBarClick: () -> Unit,
    onQuickInputClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    val padH = if (isCompact) ToyaCardDefaults.compactPaddingHorizontal else ToyaCardDefaults.contentPaddingHorizontal
    val padV = if (isCompact) 7.dp else 9.dp

    val (statusLabel, statusBg, statusFg, accentColor) = when (snapshot.quality) {
        TdsWaterQuality.MURNI -> QuadTdsStyle(
            label = stringResource(R.string.dashboard_water_status_pure),
            bg = toyaColors.successContainer,
            fg = toyaColors.onSuccessContainer,
            accent = toyaColors.success
        )
        TdsWaterQuality.LAYAK -> QuadTdsStyle(
            label = stringResource(R.string.dashboard_water_status_normal),
            bg = MaterialTheme.colorScheme.primaryContainer,
            fg = MaterialTheme.colorScheme.onPrimaryContainer,
            accent = MaterialTheme.colorScheme.primary
        )
        TdsWaterQuality.PERLU_CEK -> QuadTdsStyle(
            label = stringResource(R.string.dashboard_water_status_check),
            bg = MaterialTheme.colorScheme.errorContainer,
            fg = MaterialTheme.colorScheme.onErrorContainer,
            accent = MaterialTheme.colorScheme.error
        )
        null -> QuadTdsStyle(
            label = stringResource(R.string.dashboard_water_status_unmeasured),
            bg = toyaColors.surfaceContainer,
            fg = MaterialTheme.colorScheme.onSurfaceVariant,
            accent = MaterialTheme.colorScheme.primary
        )
    }

    val animatedMarker by animateFloatAsState(
        targetValue = if (snapshot.isMeasured) snapshot.markerFraction else 0.18f,
        animationSpec = tween(durationMillis = 280),
        label = "tds_marker_fraction"
    )

    val openCd = stringResource(R.string.dashboard_tds_bar_open_cd)

    Surface(
        shape = cardShape,
        color = toyaColors.surfaceContainerLow,
        border = BorderStroke(
            ToyaCardDefaults.borderWidth,
            if (snapshot.quality == TdsWaterQuality.PERLU_CEK) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .pressClickEffect(onClick = onBarClick)
            .semantics {
                role = Role.Button
                contentDescription = openCd
            }
            .testTag("dashboard_bento_tds_meter_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = padH, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Tingkat 1 & 2 (Atas-Bawah di Kiri): Judul di baris 1, Angka TDS + Badge Status WHO di baris 2, Tombol Catat TDS di kanan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    // Tingkat 1: Ikon + Judul TDS Meter Air RO
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(ToyaRadius.xs))
                                .background(statusBg)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.SpeedGauge,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(12.dp)
                            )
                        }

                        Text(
                            text = stringResource(R.string.dashboard_tds_bar_title),
                            style = ToyaOperationalTypography.metaLabel.copy(lineHeight = 13.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Tingkat 2: Angka TDS Utama + Badge Status WHO (diletakkan di bawah judul agar tidak terpotong)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (snapshot.tdsJadiPpm != null) {
                                stringResource(
                                    R.string.dashboard_water_tds_value_fmt,
                                    RoMembraneCalculator.formatDecimalId(snapshot.tdsJadiPpm, 1)
                                )
                            } else {
                                stringResource(R.string.dashboard_water_tds_empty)
                            },
                            style = ToyaNumericTypography.metricCompact.copy(lineHeight = 16.sp),
                            fontWeight = FontWeight.Bold,
                            color = if (snapshot.isMeasured) accentColor else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )

                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = statusBg,
                            modifier = Modifier.testTag("dashboard_tds_status_badge")
                        ) {
                            Text(
                                text = statusLabel,
                                style = ToyaOperationalTypography.statusLabel.copy(lineHeight = 12.sp),
                                color = statusFg,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                if (!isKaryawan) {
                    Spacer(modifier = Modifier.width(8.dp))
                    val quickCd = stringResource(R.string.dashboard_tds_bar_quick_btn_cd)
                    FilledTonalButton(
                        onClick = onQuickInputClick,
                        shape = RoundedCornerShape(ToyaRadius.sm),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_dashboard_quick_tds")
                            .semantics { contentDescription = quickCd }
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.dashboard_tds_bar_quick_btn),
                            style = ToyaOperationalTypography.statusLabel,
                            maxLines = 1
                        )
                    }
                }
            }

            // Area Tingkat 3 & 4 (Atas-Bawah): Bar 3-Zona + Skala WHO di atas, Info Air Baku/Rejeksi di bawah
            val zonePureColor = toyaColors.success
            val zoneAcceptableColor = MaterialTheme.colorScheme.primary
            val zoneAlertColor = MaterialTheme.colorScheme.error
            val markerFillColor = if (snapshot.isMeasured) accentColor else MaterialTheme.colorScheme.outline
            val markerRingColor = toyaColors.surfaceContainerLow
            val compactMetaStyle = ToyaOperationalTypography.metaLabel.copy(
                fontSize = 11.sp,
                lineHeight = 12.sp
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                // Tingkat 3a: Horizontal Multi-Zone TDS Meter Bar (0–50 RO Murni | 50–300 Layak WHO | >300 Perlu Cek)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                ) {
                    val barHeight = 5.dp.toPx()
                    val barTop = (size.height - barHeight) / 2f
                    val cornerPx = barHeight / 2f
                    val gapPx = 2.dp.toPx()

                    val w1 = (size.width * 0.38f) - gapPx
                    val x2 = size.width * 0.38f + gapPx / 2f
                    val w2 = (size.width * 0.37f) - gapPx
                    val x3 = size.width * 0.75f + gapPx / 2f
                    val w3 = (size.width * 0.25f) - gapPx

                    val activeAlpha = if (snapshot.isMeasured) 0.85f else 0.35f

                    // Zona 1: 0–50 ppm (RO Murni)
                    drawRoundRect(
                        color = zonePureColor.copy(alpha = activeAlpha),
                        topLeft = Offset(0f, barTop),
                        size = Size(w1.coerceAtLeast(0f), barHeight),
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                    // Zona 2: 50–300 ppm (Layak WHO)
                    drawRoundRect(
                        color = zoneAcceptableColor.copy(alpha = activeAlpha),
                        topLeft = Offset(x2, barTop),
                        size = Size(w2.coerceAtLeast(0f), barHeight),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    // Zona 3: >300 ppm (Perlu Cek)
                    drawRoundRect(
                        color = zoneAlertColor.copy(alpha = activeAlpha),
                        topLeft = Offset(x3, barTop),
                        size = Size(w3.coerceAtLeast(0f), barHeight),
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )

                    // Penanda Posisi (Marker Pin)
                    if (snapshot.isMeasured) {
                        val markerX = (size.width * animatedMarker).coerceIn(4.dp.toPx(), size.width - 4.dp.toPx())
                        val centerY = size.height / 2f
                        drawCircle(
                            color = markerRingColor,
                            radius = 4.5.dp.toPx(),
                            center = Offset(markerX, centerY)
                        )
                        drawCircle(
                            color = markerFillColor,
                            radius = 3.2.dp.toPx(),
                            center = Offset(markerX, centerY)
                        )
                    }
                }

                // Tingkat 3b: Baris Skala Batas Zona WHO (lebar penuh agar tidak bertabrakan dengan info Air Baku)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_tds_bar_scale_0),
                        style = compactMetaStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = stringResource(R.string.dashboard_tds_bar_scale_10),
                        style = compactMetaStyle,
                        color = toyaColors.success,
                        maxLines = 1
                    )
                    Text(
                        text = stringResource(R.string.dashboard_tds_bar_scale_50),
                        style = compactMetaStyle,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                    Text(
                        text = stringResource(R.string.dashboard_tds_bar_scale_100),
                        style = compactMetaStyle,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1
                    )
                }

                // Tingkat 4: Baris Khusus Informasi Air Baku & Rejeksi % (diletakkan di bawah skala agar tidak terpotong)
                val metaText = when {
                    snapshot.tdsBakuPpm != null && snapshot.rejectionPercent != null -> {
                        stringResource(
                            R.string.dashboard_tds_bar_meta_baku_rej,
                            RoMembraneCalculator.formatDecimalId(snapshot.tdsBakuPpm, 0),
                            RoMembraneCalculator.formatDecimalId(snapshot.rejectionPercent, 1)
                        )
                    }
                    snapshot.tdsBakuPpm != null -> {
                        stringResource(
                            R.string.dashboard_tds_bar_meta_baku_only,
                            RoMembraneCalculator.formatDecimalId(snapshot.tdsBakuPpm, 0)
                        )
                    }
                    else -> null
                }

                if (metaText != null) {
                    Text(
                        text = metaText,
                        style = compactMetaStyle,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_tds_meta_row")
                    )
                }
            }
        }
    }
}

/**
 * Kartu Bento 5: Baris Operasional Depot 3 Kolom (Produk, Kurir, dan Rawat RO) dengan tata letak
 * horizontal (ikon di kiri, teks judul + subjudul ringkas di kanan) agar pas tanpa terpotong.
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
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors

    val overdueCount = perawatanReminders.count { it.status == PerawatanStatus.TERLAMBAT }
    val reminderCount = perawatanReminders.size
    val hasReminders = reminderCount > 0
    val isOverdue = overdueCount > 0

    val rawatBorderColor = when {
        isOverdue -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
        hasReminders -> toyaColors.warning.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val rawatBadgeBg = when {
        isOverdue -> MaterialTheme.colorScheme.errorContainer
        hasReminders -> toyaColors.warningContainer
        else -> toyaColors.surfaceContainer
    }
    val rawatBadgeFg = when {
        isOverdue -> MaterialTheme.colorScheme.onErrorContainer
        hasReminders -> toyaColors.onWarningContainer
        else -> MaterialTheme.colorScheme.primary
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
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.dashboard_ops_section_title),
                style = ToyaOperationalTypography.sectionHeading,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isNarrowWidth = maxWidth < 340.dp
            val rowSpacing = if (isNarrowWidth) 5.dp else 7.dp

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(rowSpacing)
            ) {
                // 1. Tombol Produk (Ikon di kiri, teks di kanan)
                BentoOperationalHorizontalCard(
                    icon = IconixtoIcons.Linear.Inventory2,
                    iconContainerColor = toyaColors.surfaceContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = stringResource(R.string.dashboard_chip_produk),
                    subtitle = stringResource(R.string.dashboard_quick_ops_produk_short, produkCount),
                    subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    subtitleBold = false,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    showStatusDot = false,
                    statusDotColor = Color.Transparent,
                    contentDescriptionText = stringResource(R.string.dashboard_produk_card_cd),
                    testTagName = "dashboard_bento_menu_produk",
                    isCompact = isCompact || isNarrowWidth,
                    onClick = onProdukClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                // 2. Tombol Kurir (Ikon di kiri, teks di kanan)
                BentoOperationalHorizontalCard(
                    icon = IconixtoIcons.Linear.LocalShipping,
                    iconContainerColor = toyaColors.surfaceContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = stringResource(R.string.dashboard_chip_kurir),
                    subtitle = stringResource(R.string.dashboard_quick_ops_kurir_short, activeKurirCount),
                    subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    subtitleBold = false,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    showStatusDot = false,
                    statusDotColor = Color.Transparent,
                    contentDescriptionText = stringResource(R.string.dashboard_kurir_card_cd),
                    testTagName = "dashboard_bento_menu_kurir",
                    isCompact = isCompact || isNarrowWidth,
                    onClick = onKurirClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                // 3. Tombol Rawat RO (Ikon di kiri, teks di kanan)
                BentoOperationalHorizontalCard(
                    icon = IconixtoIcons.Linear.Build,
                    iconContainerColor = rawatBadgeBg,
                    iconTint = rawatBadgeFg,
                    title = stringResource(R.string.dashboard_ops_rawat_ro_title),
                    subtitle = rawatSubtitle,
                    subtitleColor = rawatSubtitleColor,
                    subtitleBold = hasReminders,
                    borderColor = rawatBorderColor,
                    showStatusDot = hasReminders,
                    statusDotColor = rawatDotColor,
                    contentDescriptionText = stringResource(R.string.dashboard_perawatan_card_cd),
                    testTagName = "dashboard_bento_menu_perawatan",
                    isCompact = isCompact || isNarrowWidth,
                    onClick = onPerawatanClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun BentoOperationalHorizontalCard(
    icon: ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    val padH = if (isCompact) 8.dp else 10.dp
    val padV = if (isCompact) 8.dp else 10.dp
    val iconBoxSize = if (isCompact) 30.dp else 32.dp
    val iconGlyphSize = ToyaIconSize.md
    val itemGap = if (isCompact) 6.dp else 8.dp

    val useVerticalStack = isCompact || LocalDensity.current.fontScale >= 1.15f

    Surface(
        shape = cardShape,
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, borderColor),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .defaultMinSize(minHeight = ToyaSize.touchTarget)
            .clip(cardShape)
            .pressClickEffect(onClick = onClick)
            .testTag(testTagName)
            .semantics {
                role = Role.Button
                contentDescription = contentDescriptionText
            }
    ) {
        if (useVerticalStack) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = padV),
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.Start
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(iconBoxSize)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(ToyaRadius.xs))
                            .background(iconContainerColor)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(iconGlyphSize)
                        )
                    }

                    if (showStatusDot) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = title,
                        style = ToyaOperationalTypography.statusLabel,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = ToyaOperationalTypography.metaLabel,
                        fontWeight = if (subtitleBold) FontWeight.SemiBold else FontWeight.Normal,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = padV),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(itemGap)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(iconBoxSize)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(ToyaRadius.xs))
                            .background(iconContainerColor)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(iconGlyphSize)
                        )
                    }

                    if (showStatusDot) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = title,
                        style = ToyaOperationalTypography.statusLabel,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = ToyaOperationalTypography.metaLabel,
                        fontWeight = if (subtitleBold) FontWeight.SemiBold else FontWeight.Normal,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Dialog Input Cepat TDS Air RO langsung dari Beranda (3 detik).
 */
@Composable
fun QuickTdsInputDialog(
    initialTdsBaku: String,
    initialTdsJadi: String,
    onDismiss: () -> Unit,
    onSaveQuickTds: (tdsBaku: String, tdsJadi: String) -> Unit,
    onOpenFullCalculator: () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    val softFieldColors = ToyaFieldDefaults.softOutlinedColors()

    var tdsBaku by remember(initialTdsBaku) { mutableStateOf(initialTdsBaku) }
    var tdsJadi by remember(initialTdsJadi) { mutableStateOf(initialTdsJadi) }

    val parsedBaku = RoMembraneCalculator.parseDecimalInput(tdsBaku, allowThousandsDot = true)
    val parsedJadi = RoMembraneCalculator.parseDecimalInput(tdsJadi, allowThousandsDot = true)

    val isJadiValid = parsedJadi != null && parsedJadi >= 0.0
    val isBakuConflict = parsedBaku != null && parsedJadi != null && parsedJadi > parsedBaku
    val canSave = isJadiValid && !isBakuConflict && (tdsBaku.isBlank() || (parsedBaku != null && parsedBaku > 0.0))

    val previewQuality = if (parsedJadi != null && parsedJadi >= 0.0) {
        PerawatanAnalyticsEngine.classifyTdsQuality(parsedJadi)
    } else null
    val previewRejection = if (
        parsedJadi != null &&
        parsedBaku != null &&
        parsedBaku > 0.0 &&
        parsedJadi <= parsedBaku
    ) {
        (((parsedBaku - parsedJadi) / parsedBaku) * 100.0).coerceIn(0.0, 100.0)
    } else null

    val fontScale = LocalDensity.current.fontScale

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ToyaRadius.xxl),
        containerColor = toyaColors.sheetSurface,
        icon = {
            ToyaIconBadge(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                size = 46.dp,
                cornerRadius = ToyaRadius.sm
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.WaterDrop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.dashboard_quick_tds_dialog_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.dashboard_quick_tds_dialog_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackFieldsVertically = maxWidth < 300.dp || fontScale >= 1.15f
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (stackFieldsVertically) {
                        OutlinedTextField(
                            value = tdsJadi,
                            onValueChange = { tdsJadi = it },
                            label = { Text(stringResource(R.string.ro_calc_tds_jadi_label)) },
                            placeholder = { Text(stringResource(R.string.ro_calc_tds_jadi_hint)) },
                            isError = isBakuConflict,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(ToyaRadius.lg),
                            colors = softFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_quick_tds_jadi")
                        )

                        OutlinedTextField(
                            value = tdsBaku,
                            onValueChange = { tdsBaku = it },
                            label = { Text(stringResource(R.string.ro_calc_tds_baku_label)) },
                            placeholder = { Text(stringResource(R.string.ro_calc_tds_baku_hint)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(ToyaRadius.lg),
                            colors = softFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_quick_tds_baku")
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = tdsJadi,
                                onValueChange = { tdsJadi = it },
                                label = { Text(stringResource(R.string.ro_calc_tds_jadi_label)) },
                                placeholder = { Text(stringResource(R.string.ro_calc_tds_jadi_hint)) },
                                isError = isBakuConflict,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(ToyaRadius.lg),
                                colors = softFieldColors,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_quick_tds_jadi")
                            )

                            OutlinedTextField(
                                value = tdsBaku,
                                onValueChange = { tdsBaku = it },
                                label = { Text(stringResource(R.string.ro_calc_tds_baku_label)) },
                                placeholder = { Text(stringResource(R.string.ro_calc_tds_baku_hint)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(ToyaRadius.lg),
                                colors = softFieldColors,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_quick_tds_baku")
                            )
                        }
                    }

                    if (previewQuality != null && !isBakuConflict) {
                        val (previewLabel, previewBg, previewFg) = when (previewQuality) {
                            TdsWaterQuality.MURNI -> Triple(
                                stringResource(R.string.dashboard_water_status_pure),
                                toyaColors.successContainer,
                                toyaColors.onSuccessContainer
                            )
                            TdsWaterQuality.LAYAK -> Triple(
                                stringResource(R.string.dashboard_water_status_normal),
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            TdsWaterQuality.PERLU_CEK -> Triple(
                                stringResource(R.string.dashboard_water_status_check),
                                MaterialTheme.colorScheme.errorContainer,
                                MaterialTheme.colorScheme.onErrorContainer
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.md),
                            color = toyaColors.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_tds_who_preview")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(ToyaRadius.pill),
                                    color = previewBg
                                ) {
                                    Text(
                                        text = previewLabel,
                                        style = ToyaOperationalTypography.statusLabel,
                                        color = previewFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }

                                Text(
                                    text = if (previewRejection != null) {
                                        stringResource(
                                            R.string.dashboard_quick_tds_preview_rejection_fmt,
                                            RoMembraneCalculator.formatDecimalId(previewRejection, 1)
                                        )
                                    } else {
                                        stringResource(R.string.dashboard_tds_bar_who_standard_tag)
                                    },
                                    style = ToyaOperationalTypography.metaLabel,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = onOpenFullCalculator,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_quick_tds_open_full")
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_quick_tds_open_full_calc),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(ToyaRadius.pill),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.heightIn(min = ToyaSize.touchTarget)
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveQuickTds(tdsBaku, tdsJadi) },
                enabled = canSave,
                shape = RoundedCornerShape(ToyaRadius.pill),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_save_quick_tds")
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

/**
 * Strip pengingat perawatan mesin RO (dipertahankan untuk kompatibilitas).
 */
@Composable
fun DashboardPerawatanReminderStrip(
    reminders: List<PerawatanEvaluation>,
    isCompact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (reminders.isEmpty()) return

    val toyaColors = MaterialTheme.toyaColors
    val overdueCount = reminders.count { it.status == PerawatanStatus.TERLAMBAT }
    val todayCount = reminders.count { it.status == PerawatanStatus.HARI_INI }
    val soonCount = reminders.count { it.status == PerawatanStatus.MENDEKATI }

    val isOverdue = overdueCount > 0
    val accentColor = if (isOverdue) MaterialTheme.colorScheme.error else toyaColors.warning
    val onAccentColor = if (isOverdue) MaterialTheme.colorScheme.onError else toyaColors.onWarning
    val badgeBg = if (isOverdue) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        toyaColors.warningContainer
    }
    val badgeFg = if (isOverdue) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        toyaColors.onWarningContainer
    }

    val overdueText = if (overdueCount > 0) {
        stringResource(R.string.dashboard_perawatan_status_overdue, overdueCount)
    } else null
    val todayText = if (todayCount > 0) {
        stringResource(R.string.dashboard_perawatan_status_today, todayCount)
    } else null
    val soonText = if (soonCount > 0) {
        stringResource(R.string.dashboard_perawatan_status_soon, soonCount)
    } else null

    val statusSummary = listOfNotNull(overdueText, todayText, soonText).joinToString(" • ")
    val leadItemName = reminders.first().item.nama
    val subtitleText = stringResource(
        R.string.dashboard_perawatan_single_line,
        leadItemName,
        statusSummary
    )
    val cdText = stringResource(R.string.dashboard_perawatan_open_cd)
    val shape = RoundedCornerShape(ToyaRadius.lg)

    Surface(
        shape = shape,
        color = badgeBg,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = ToyaSize.touchTarget)
            .clip(shape)
            .pressClickEffect(onClick = onClick)
            .testTag("card_dashboard_perawatan_reminder")
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = cdText
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 12.dp,
                    end = 11.dp,
                    top = if (isCompact) 9.dp else 10.dp,
                    bottom = if (isCompact) 9.dp else 10.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(ToyaRadius.xs))
                    .background(toyaColors.surfaceContainerLowest)
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Build,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.dashboard_perawatan_title, reminders.size),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = badgeFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Normal,
                    color = badgeFg.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(ToyaRadius.xs),
                color = accentColor
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_perawatan_manage),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = onAccentColor,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = IconixtoIcons.Linear.ArrowForward,
                        contentDescription = null,
                        tint = onAccentColor,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

private data class QuadTdsStyle(
    val label: String,
    val bg: Color,
    val fg: Color,
    val accent: Color
)
