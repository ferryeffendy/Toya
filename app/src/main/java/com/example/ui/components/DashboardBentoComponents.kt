package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.icons.Edit
import com.example.ui.icons.IconixtoIcons
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaOperationalTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.PerawatanAnalyticsEngine
import com.example.util.RoMembraneCalculator
import com.example.util.TdsTrendPoint
import com.example.util.TdsWaterQuality
import com.example.viewmodel.RoMembraneUiState
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

const val TDS_STALE_THRESHOLD_DAYS = 7L

/**
 * Menghitung umur pengukuran TDS dalam hari kalender terhadap waktu saat ini.
 */
fun computeTdsMeasurementAgeDays(
    measuredAtMillis: Long?,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
): Long? {
    if (measuredAtMillis == null || measuredAtMillis <= 0L) return null
    val measuredDate = Instant.ofEpochMilli(measuredAtMillis).atZone(zoneId).toLocalDate()
    val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
    return ChronoUnit.DAYS.between(measuredDate, today).coerceAtLeast(0L)
}

/**
 * Snapshot pembacaan TDS terbaru untuk ditampilkan pada Horizontal TDS Meter Bar di Beranda.
 */
@Immutable
data class DashboardTdsSnapshot(
    val tdsJadiPpm: Double? = null,
    val tdsBakuPpm: Double? = null,
    val rejectionPercent: Double? = null,
    val quality: TdsWaterQuality? = null,
    val markerFraction: Float = 0f,
    val measuredAtMillis: Long? = null
) {
    val isMeasured: Boolean get() = tdsJadiPpm != null
}

/**
 * Menghitung posisi proporsional marker pada Horizontal TDS Meter Bar 3-Zona (acuan baku mutu <= 300 ppm):
 * - Zona 1 (0..50 ppm, RO Murni): menempati 0% .. 38% lebar bar
 * - Zona 2 (50..300 ppm, Layak Minum): menempati 38% .. 75% lebar bar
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
 * Mengambil snapshot TDS terbaru dari riwayat perawatan (`latestTdsPoint`) dengan fallback opsional
 * ke input terakhir yang tersimpan di `RoMembraneUiState`.
 */
fun resolveDashboardTdsSnapshot(
    latestTdsPoint: TdsTrendPoint?,
    roState: RoMembraneUiState = RoMembraneUiState()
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
        markerFraction = computeTdsBarMarkerFraction(effectiveJadi),
        measuredAtMillis = latestTdsPoint?.tanggalSelesai
    )
}

/**
 * Bagian "Kondisi Air":
 * - Baris judul seksi "Kondisi Air" dengan tombol aksi cepat "Catat TDS" (>= 48dp touch target) sejajar rapi di kanan
 * - Kartu meteran kualitas air presisi 2 kolom tanpa pemotongan baris:
 *   kiri = eyebrow TDS + umur ukur & angka TDS besar (pemisahan tipografi angka/satuan),
 *   kanan = pil status mutu bertitik indikator & metrik Rejeksi rata kanan
 * - Bilah meteran kualitas air bergradien halus dengan takik batas ideal 50 ppm & baris metadata bawah tanpa duplikasi
 */
@Composable
fun BentoHorizontalTdsMeterCard(
    snapshot: DashboardTdsSnapshot,
    isKaryawan: Boolean,
    isCompact: Boolean,
    onBarClick: () -> Unit,
    onQuickInputClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSpaciousVertical: Boolean = false
) {
    val toyaColors = MaterialTheme.toyaColors
    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    val padH = if (isCompact) 13.dp else 16.dp
    val padV = when {
        isCompact -> 9.dp
        isSpaciousVertical -> 13.dp
        else -> 10.dp
    }
    val isLargeFont = LocalDensity.current.fontScale >= 1.15f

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

    val tdsValueText = if (snapshot.tdsJadiPpm != null) {
        stringResource(
            R.string.dashboard_water_tds_value_fmt,
            RoMembraneCalculator.formatDecimalId(snapshot.tdsJadiPpm, 1)
        )
    } else {
        stringResource(R.string.dashboard_water_tds_empty)
    }

    val valueMainColor = if (snapshot.quality == TdsWaterQuality.PERLU_CEK) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val valueUnitColor = MaterialTheme.colorScheme.onSurfaceVariant
    val numberFontSize = when {
        isCompact -> 21.sp
        isSpaciousVertical -> 26.sp
        else -> 23.sp
    }
    val unitFontSize = if (isCompact) 12.5.sp else 14.sp
    val tdsAnnotatedValue = remember(
        tdsValueText,
        valueMainColor,
        valueUnitColor,
        numberFontSize,
        unitFontSize
    ) {
        val splitIndex = tdsValueText.indexOf(' ')
        buildAnnotatedString {
            if (splitIndex > 0) {
                withStyle(
                    SpanStyle(
                        fontSize = numberFontSize,
                        fontWeight = FontWeight.ExtraBold,
                        color = valueMainColor,
                        letterSpacing = (-0.5).sp
                    )
                ) {
                    append(tdsValueText.substring(0, splitIndex))
                }
                withStyle(
                    SpanStyle(
                        fontSize = unitFontSize,
                        fontWeight = FontWeight.SemiBold,
                        color = valueUnitColor,
                        letterSpacing = 0.sp
                    )
                ) {
                    append(tdsValueText.substring(splitIndex))
                }
            } else {
                withStyle(
                    SpanStyle(
                        fontSize = numberFontSize,
                        fontWeight = FontWeight.ExtraBold,
                        color = valueMainColor
                    )
                ) {
                    append(tdsValueText)
                }
            }
        }
    }

    val openCd = stringResource(R.string.dashboard_tds_bar_open_cd)
    val unmeasuredHintCd = stringResource(R.string.dashboard_tds_bar_meta_unmeasured)
    val effectiveOpenCd = if (snapshot.isMeasured) openCd else "$openCd. $unmeasuredHintCd"
    val cardInteractionModifier = if (!isKaryawan) {
        Modifier
            .pressClickEffect(onClick = onBarClick)
            .semantics {
                role = Role.Button
                contentDescription = effectiveOpenCd
            }
    } else {
        Modifier
    }

    val measuredAgeDays = remember(snapshot.measuredAtMillis) {
        computeTdsMeasurementAgeDays(snapshot.measuredAtMillis)
    }
    val isStaleMeasurement = measuredAgeDays != null && measuredAgeDays > TDS_STALE_THRESHOLD_DAYS
    val measuredAgeLabel = when {
        measuredAgeDays == null -> null
        measuredAgeDays == 0L -> stringResource(R.string.dashboard_tds_age_today)
        measuredAgeDays == 1L -> stringResource(R.string.dashboard_tds_age_yesterday)
        else -> stringResource(R.string.dashboard_tds_age_days_ago_fmt, measuredAgeDays)
    }

    val sectionHeaderSpacing = when {
        !isKaryawan -> if (isSpaciousVertical) 2.dp else 0.dp
        isSpaciousVertical -> 8.dp
        else -> 5.dp
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(sectionHeaderSpacing)
    ) {
        // Baris Judul Seksi + Tombol Aksi Cepat "Catat TDS" sejajar rapi di kanan
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.dashboard_water_section_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (isCompact) 14.5.sp else 15.5.sp,
                    lineHeight = 20.sp
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
            )

            if (!isKaryawan) {
                Spacer(modifier = Modifier.width(8.dp))
                val quickCd = stringResource(R.string.dashboard_tds_bar_quick_btn_cd)
                val quickPillShape = RoundedCornerShape(ToyaRadius.pill)
                val isUnmeasuredHighlight = !snapshot.isMeasured
                val quickBg = if (isUnmeasuredHighlight) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = if (toyaColors.isDark) 0.16f else 0.09f)
                }
                val quickFg = if (isUnmeasuredHighlight) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.primary
                }
                val quickBorder = if (isUnmeasuredHighlight) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = if (toyaColors.isDark) 0.34f else 0.22f)
                }

                Box(
                    contentAlignment = Alignment.CenterEnd,
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(quickPillShape)
                        .pressClickEffect(onClick = onQuickInputClick)
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = quickCd
                        }
                        .testTag("btn_dashboard_quick_tds")
                ) {
                    Surface(
                        shape = quickPillShape,
                        color = quickBg,
                        border = BorderStroke(1.dp, quickBorder),
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(
                                horizontal = if (isCompact) 9.dp else 11.dp,
                                vertical = 5.dp
                            )
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Edit,
                                contentDescription = null,
                                tint = quickFg,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.dashboard_tds_bar_quick_btn),
                                style = ToyaOperationalTypography.statusLabel.copy(
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = quickFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Kartu Meteran Kondisi Air
        val cardBorderColor = when {
            snapshot.quality == TdsWaterQuality.PERLU_CEK -> MaterialTheme.colorScheme.error.copy(alpha = 0.50f)
            toyaColors.isDark -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        }

        Surface(
            shape = cardShape,
            color = toyaColors.surfaceContainerLowest,
            border = BorderStroke(ToyaCardDefaults.borderWidth, cardBorderColor),
            shadowElevation = ToyaCardDefaults.elevation,
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .then(cardInteractionModifier)
                .testTag("dashboard_bento_tds_meter_bar")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = padH, vertical = padV),
                verticalArrangement = Arrangement.spacedBy(if (isSpaciousVertical) 11.dp else 8.dp)
            ) {
                // Bagian Atas: Grid 2 Kolom Seimbang (Kiri: Eyebrow + Angka TDS, Kanan: Pil Status + Rejeksi)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.dashboard_tds_short_label),
                                style = ToyaOperationalTypography.metaLabel.copy(
                                    fontSize = if (isCompact) 11.5.sp else 12.sp,
                                    lineHeight = 15.sp,
                                    letterSpacing = 0.3.sp
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )

                            if (measuredAgeLabel != null) {
                                if (isStaleMeasurement) {
                                    Surface(
                                        shape = RoundedCornerShape(ToyaRadius.pill),
                                        color = toyaColors.warningContainer,
                                        border = BorderStroke(0.75.dp, toyaColors.warning.copy(alpha = 0.36f)),
                                        modifier = Modifier.testTag("dashboard_tds_measured_age")
                                    ) {
                                        Text(
                                            text = measuredAgeLabel,
                                            style = ToyaOperationalTypography.metaLabel.copy(
                                                fontSize = 10.sp,
                                                lineHeight = 12.sp
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = toyaColors.onWarningContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "• $measuredAgeLabel",
                                        style = ToyaOperationalTypography.metaLabel.copy(
                                            fontSize = 11.sp,
                                            lineHeight = 14.sp
                                        ),
                                        fontWeight = FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("dashboard_tds_measured_age")
                                    )
                                }
                            }
                        }

                        Text(
                            text = tdsAnnotatedValue,
                            style = ToyaNumericTypography.kpiCompact.copy(
                                fontSize = numberFontSize,
                                lineHeight = if (isSpaciousVertical) 30.sp else 26.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Kolom Kanan: Pil Status Mutu + Metrik Rejeksi Rata Kanan
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = statusBg,
                            border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.25f)),
                            modifier = Modifier.testTag("dashboard_tds_status_badge")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                                Text(
                                    text = statusLabel,
                                    style = ToyaOperationalTypography.statusLabel.copy(
                                        fontSize = 11.5.sp,
                                        lineHeight = 14.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = statusFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (snapshot.rejectionPercent != null) {
                            val rejVal = snapshot.rejectionPercent
                            val rejNumberColor = when {
                                rejVal >= 94.0 -> toyaColors.onSuccessContainer
                                rejVal >= 88.0 -> toyaColors.onWarningContainer
                                else -> MaterialTheme.colorScheme.error
                            }
                            val rejLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            val rejFullText = stringResource(
                                R.string.dashboard_tds_rej_pill_fmt,
                                RoMembraneCalculator.formatDecimalId(rejVal, 1)
                            )
                            val rejAnnotated = remember(rejFullText, rejLabelColor, rejNumberColor) {
                                val spaceIdx = rejFullText.indexOf(' ')
                                buildAnnotatedString {
                                    if (spaceIdx > 0) {
                                        withStyle(
                                            SpanStyle(
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = rejLabelColor
                                            )
                                        ) {
                                            append(rejFullText.substring(0, spaceIdx + 1))
                                        }
                                        withStyle(
                                            SpanStyle(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = rejNumberColor
                                            )
                                        ) {
                                            append(rejFullText.substring(spaceIdx + 1))
                                        }
                                    } else {
                                        withStyle(
                                            SpanStyle(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = rejNumberColor
                                            )
                                        ) {
                                            append(rejFullText)
                                        }
                                    }
                                }
                            }

                            Text(
                                text = rejAnnotated,
                                style = ToyaNumericTypography.kpiCompact.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(end = 2.dp)
                                    .testTag("dashboard_tds_rejection_badge")
                            )
                        }
                    }
                }

                // Bagian Bawah: Bilah Meteran Kualitas Air Bergradien + Metadata Kiri/Kanan Tanpa Duplikasi
                val fillColor = if (snapshot.isMeasured) accentColor else MaterialTheme.colorScheme.outline
                val fillStartColor = if (snapshot.isMeasured) {
                    accentColor.copy(alpha = if (toyaColors.isDark) 0.72f else 0.78f)
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                }
                val trackColor = toyaColors.waterTrack
                val capColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                val markerRingColor = toyaColors.surfaceContainerLowest
                val thresholdTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                    alpha = if (toyaColors.isDark) 0.34f else 0.24f
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(15.dp)
                    ) {
                        val barHeight = 6.5.dp.toPx()
                        val barTop = (size.height - barHeight) / 2f
                        val cornerPx = barHeight / 2f
                        val capGapPx = 5.dp.toPx()
                        val capWidthPx = 18.dp.toPx().coerceAtMost(size.width * 0.075f)
                        val mainTrackWidth = (size.width - capWidthPx - capGapPx).coerceAtLeast(1f)

                        // Track utama netral
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(0f, barTop),
                            size = Size(mainTrackWidth, barHeight),
                            cornerRadius = CornerRadius(cornerPx, cornerPx)
                        )

                        // Takik halus batas ideal 50 ppm (38% track) sebagai acuan visual cepat
                        val idealTickX = mainTrackWidth * 0.38f
                        drawLine(
                            color = thresholdTickColor,
                            start = Offset(idealTickX, barTop + 1.dp.toPx()),
                            end = Offset(idealTickX, barTop + barHeight - 1.dp.toPx()),
                            strokeWidth = 1.25.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        // Segmen ujung kanan terpisah (aksen visual instrumen)
                        drawRoundRect(
                            color = capColor,
                            topLeft = Offset(mainTrackWidth + capGapPx, barTop),
                            size = Size(capWidthPx, barHeight),
                            cornerRadius = CornerRadius(cornerPx, cornerPx)
                        )

                        // Isi aktif bergradien & titik indikator presisi saat sudah diukur
                        if (snapshot.isMeasured) {
                            val markerX = (mainTrackWidth * animatedMarker)
                                .coerceIn(7.dp.toPx(), mainTrackWidth - 7.dp.toPx())
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(fillStartColor, fillColor),
                                    startX = 0f,
                                    endX = markerX
                                ),
                                topLeft = Offset(0f, barTop),
                                size = Size(markerX, barHeight),
                                cornerRadius = CornerRadius(cornerPx, cornerPx)
                            )

                            val centerY = size.height / 2f
                            drawCircle(
                                color = fillColor.copy(alpha = 0.20f),
                                radius = 7.2.dp.toPx(),
                                center = Offset(markerX, centerY)
                            )
                            drawCircle(
                                color = markerRingColor,
                                radius = 5.4.dp.toPx(),
                                center = Offset(markerX, centerY)
                            )
                            drawCircle(
                                color = fillColor,
                                radius = 3.5.dp.toPx(),
                                center = Offset(markerX, centerY)
                            )
                        }
                    }

                    // Baris metadata bawah: "Kualitas Air" di kiri & Air Baku di kanan (tanpa duplikasi TDS/Rejeksi)
                    val metaText = if (snapshot.tdsBakuPpm != null) {
                        val formattedBaku = RoMembraneCalculator.formatDecimalId(snapshot.tdsBakuPpm, 0)
                        if (isCompact || isLargeFont) {
                            stringResource(R.string.dashboard_tds_bar_meta_baku_only, formattedBaku)
                        } else {
                            stringResource(R.string.dashboard_tds_bar_meta_baku_ideal, formattedBaku)
                        }
                    } else if (!snapshot.isMeasured) {
                        stringResource(R.string.dashboard_tds_bar_meta_unmeasured)
                    } else {
                        null
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (snapshot.isMeasured || metaText == null) {
                            Text(
                                text = stringResource(R.string.dashboard_tds_quality_bar_label),
                                style = ToyaOperationalTypography.metaLabel.copy(
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp
                                ),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                        }

                        if (metaText != null) {
                            if (snapshot.isMeasured) {
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = metaText,
                                style = ToyaOperationalTypography.metaLabel.copy(
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp
                                ),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = if (snapshot.isMeasured) TextAlign.End else TextAlign.Start,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_tds_meta_row")
                            )
                        }
                    }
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
