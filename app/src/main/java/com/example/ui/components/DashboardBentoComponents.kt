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
        color = toyaColors.surfaceContainerLowest,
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
                .padding(horizontal = padH, vertical = padV),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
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
            val zoneAcceptableColor = MaterialTheme.colorScheme.secondary
            val zoneAlertColor = MaterialTheme.colorScheme.error
            val markerFillColor = if (snapshot.isMeasured) accentColor else MaterialTheme.colorScheme.outline
            val markerRingColor = toyaColors.surfaceContainerLowest
            val compactMetaStyle = ToyaOperationalTypography.metaLabel.copy(
                fontSize = 12.sp,
                lineHeight = 14.sp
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

private data class QuadTdsStyle(
    val label: String,
    val bg: Color,
    val fg: Color,
    val accent: Color
)

