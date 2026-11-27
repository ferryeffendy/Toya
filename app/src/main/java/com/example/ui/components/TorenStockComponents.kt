package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.example.ui.icons.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.TangkiRefill
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.TorenWaterCalculator
import com.example.util.WaterLossEvaluation

/**
 * Kartu Indikator Sisa Air Toren utama untuk layar Perawatan (Tab Stok Air Toren).
 * Menampilkan sisa liter, estimasi galon (19L), progress bar visual (0f..1f), peringatan stok tipis,
 * serta tombol aksi khusus Owner (Catat Beli Air Tangki, Sesuaikan Stok/Kapasitas, dan Kuras Toren).
 */
@Composable
fun TorenStockIndicatorCard(
    profile: DepotProfile,
    isOwner: Boolean,
    onBeliTangkiClick: () -> Unit,
    onAdjustStockClick: () -> Unit,
    onKurasTorenClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val stockLiters = profile.currentTankStockLiters.coerceAtLeast(0.0)
    val capacityLiters = profile.tankCapacityLiters.coerceAtLeast(100.0)
    val estimatedGallons = TorenWaterCalculator.litersToEstimatedGallons(stockLiters)
    val progress = TorenWaterCalculator.calculateProgressRatio(stockLiters, capacityLiters)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "toren_stock_progress"
    )
    val isLow = TorenWaterCalculator.isLowStock(stockLiters)

    Card(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        colors = CardDefaults.cardColors(containerColor = toyaColors.surfaceContainerLowest),
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_toren_stock_indicator")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pureAzureHeroWaves(if (isLow) toyaColors.warning else MaterialTheme.colorScheme.primary)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val iconTint = if (isLow) toyaColors.warning else MaterialTheme.colorScheme.primary
                    ToyaIconBadge(
                        containerColor = if (isLow) toyaColors.warningContainer else toyaColors.pastelBlueCard,
                        borderColor = if (isLow) toyaColors.warning.copy(alpha = 0.35f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        size = ToyaIconSize.badgeMd,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        HydroTorenLevelIcon(
                            isLow = isLow,
                            tint = iconTint,
                            modifier = Modifier.size(ToyaIconSize.xl)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.toren_stock_card_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(
                                R.string.toren_stock_capacity_caption,
                                FormatUtils.formatNumber(capacityLiters)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.chip),
                    color = if (isLow) toyaColors.warningContainer else toyaColors.pastelBlueCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = stringResource(
                            R.string.toren_stock_gallon_estimate,
                            FormatUtils.formatNumber(estimatedGallons.toDouble())
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isLow) toyaColors.onWarningContainer else toyaColors.onPastelCard,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = stringResource(
                        R.string.toren_stock_liter_display,
                        FormatUtils.formatNumber(stockLiters)
                    ),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isLow) toyaColors.warning else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = if (isLow) toyaColors.warning else toyaColors.waterCyan,
                trackColor = toyaColors.waterTrack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(ToyaRadius.pill))
            )

            if (isLow) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.xl),
                    color = toyaColors.warningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.WarningAmber,
                            contentDescription = null,
                            tint = toyaColors.warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.toren_stock_warning_low),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = toyaColors.onWarningContainer
                        )
                    }
                }
            }

            if (isOwner) {
                Button(
                    onClick = onBeliTangkiClick,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_catat_beli_tangki")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.LocalShipping,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.toren_stock_btn_beli_tangki),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onAdjustStockClick,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = toyaColors.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_sesuaikan_stok_toren")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.toren_stock_btn_adjust_short),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = onKurasTorenClick,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_kuras_toren")
                    ) {
                        HydroTorenFlushIcon(
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(ToyaIconSize.sm)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.toren_stock_btn_kuras_short),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Kartu ringkas sisa air toren untuk layar Beranda (Dashboard) saat depot menjual Air Mineral.
 */
@Composable
fun DashboardTorenStockCard(
    profile: DepotProfile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val stockLiters = profile.currentTankStockLiters.coerceAtLeast(0.0)
    val capacityLiters = profile.tankCapacityLiters.coerceAtLeast(100.0)
    val estimatedGallons = TorenWaterCalculator.litersToEstimatedGallons(stockLiters)
    val progress = TorenWaterCalculator.calculateProgressRatio(stockLiters, capacityLiters)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "dashboard_toren_progress"
    )
    val isLow = TorenWaterCalculator.isLowStock(stockLiters)

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(ToyaRadius.xl),
        colors = CardDefaults.cardColors(
            containerColor = if (isLow) toyaColors.warningContainer else toyaColors.pastelBlueCard
        ),
        border = BorderStroke(
            1.dp,
            if (isLow) toyaColors.warning.copy(alpha = 0.40f) else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_dashboard_toren_stock")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val dashTorenTint = if (isLow) toyaColors.warning else MaterialTheme.colorScheme.primary
                    HydroTorenLevelIcon(
                        isLow = isLow,
                        tint = dashTorenTint,
                        modifier = Modifier.size(ToyaIconSize.xl)
                    )
                    Text(
                        text = stringResource(R.string.toren_stock_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isLow) toyaColors.onWarningContainer else toyaColors.onPastelCard
                    )
                }

                Text(
                    text = stringResource(
                        R.string.toren_dashboard_stock_display_fmt,
                        FormatUtils.formatNumber(stockLiters),
                        estimatedGallons
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isLow) toyaColors.warning else MaterialTheme.colorScheme.primary
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = if (isLow) toyaColors.warning else toyaColors.waterCyan,
                trackColor = toyaColors.waterTrack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(ToyaRadius.pill))
            )
        }
    }
}

/**
 * Kartu Evaluasi Susut Air (Water Loss) yang membandingkan total liter air tangki yang masuk
 * dengan estimasi air yang keluar lewat penjualan galon mineral (19L/galon).
 */
@Composable
fun EvaluasiSusutAirCard(
    evaluation: WaterLossEvaluation,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val isHighLoss = evaluation.susutPersen >= 5.0

    Card(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        colors = CardDefaults.cardColors(containerColor = toyaColors.surfaceContainerLowest),
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_water_loss_evaluation")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToyaIconBadge(
                    containerColor = if (isHighLoss) toyaColors.warningContainer else toyaColors.pastelBlueCard,
                    borderColor = if (isHighLoss) toyaColors.warning.copy(alpha = 0.28f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                    size = 36.dp,
                    cornerRadius = ToyaRadius.sm
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.WaterDrop,
                        contentDescription = null,
                        tint = if (isHighLoss) toyaColors.warning else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.water_loss_card_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.water_loss_in_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${FormatUtils.formatNumber(evaluation.totalAirMasukLiter)} L",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.water_loss_out_label, evaluation.totalGalonMineralTerjual),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${FormatUtils.formatNumber(evaluation.estimasiAirTerjualLiter)} L",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (evaluation.totalAirMasukLiter > 0.0) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.water_loss_diff_label),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${FormatUtils.formatNumber(evaluation.selisihSusutLiter)} L (${FormatUtils.formatPercent(evaluation.susutPersen)})",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isHighLoss) toyaColors.warning else toyaColors.success
                            )
                        }
                        Text(
                            text = if (isHighLoss) {
                                stringResource(R.string.water_loss_status_alert)
                            } else {
                                stringResource(R.string.water_loss_status_normal)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isHighLoss) toyaColors.warning else toyaColors.success
                        )
                    }
                }
            }
        }
    }
}

/**
 * Kartu item riwayat pembelian air tangki dengan tombol hapus khusus Owner.
 */
@Composable
fun TangkiRefillItemCard(
    refill: TangkiRefill,
    isOwner: Boolean,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val gallonsEq = TorenWaterCalculator.litersToEstimatedGallons(refill.volumeLiter)

    Card(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        colors = CardDefaults.cardColors(containerColor = toyaColors.surfaceContainerLowest),
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaCardDefaults.elevation),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_tangki_refill_${refill.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.tangki_refill_volume_display_fmt,
                            FormatUtils.formatNumber(refill.volumeLiter),
                            gallonsEq
                        ),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (refill.linkedExpenseId != null || !refill.pengeluaranSyncId.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = toyaColors.successContainer
                        ) {
                            Text(
                                text = stringResource(R.string.tangki_badge_linked_expense),
                                style = MaterialTheme.typography.labelSmall,
                                color = toyaColors.onSuccessContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = buildString {
                        append(FormatUtils.formatDate(refill.tanggal))
                        append(" • ")
                        append(FormatUtils.formatRupiah(refill.totalHarga))
                        if (refill.namaPemasok.isNotBlank()) {
                            append(" • ")
                            append(refill.namaPemasok)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (refill.catatan.isNotBlank()) {
                    Text(
                        text = refill.catatan,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isOwner) {
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .size(ToyaSize.touchTarget)
                        .testTag("btn_delete_tangki_${refill.id}")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

/**
 * Bottom sheet form "Catat Beli Air Tangki" lengkap dengan tombol pilihan cepat 5.000 L, 7.000 L, 8.000 L
 * dan opsi centang otomatis catat ke Pengeluaran.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeliTangkiBottomSheet(
    onDismiss: () -> Unit,
    onSubmit: (
        volumeLiter: Double,
        totalHarga: Double,
        namaPemasok: String,
        catatan: String,
        catatKePengeluaran: Boolean
    ) -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var volumeInput by remember { mutableStateOf("5000") }
    var hargaInput by remember { mutableStateOf("") }
    var pemasokInput by remember { mutableStateOf("") }
    var catatanInput by remember { mutableStateOf("") }
    var catatKePengeluaran by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val invalidVolumeMsg = stringResource(R.string.tangki_err_invalid_volume)

    val quickVolumes = listOf(5000, 7000, 8000)
    val fieldColors = ToyaFieldDefaults.softOutlinedColors()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = ToyaBreakpoint.sheetMaxWidth,
        shape = RoundedCornerShape(topStart = ToyaRadius.sheetTop, topEnd = ToyaRadius.sheetTop),
        containerColor = toyaColors.sheetSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .background(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(ToyaRadius.pill)
                        )
                )
            }
        },
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = Modifier.testTag("sheet_beli_tangki")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ToyaSpacing.xl)
                .padding(bottom = ToyaSpacing.listBottom),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = toyaColors.pastelBlueCard,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                        size = 42.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.tangki_refill_sheet_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.tangki_refill_sheet_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(ToyaSize.touchTarget)
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Close,
                        contentDescription = stringResource(R.string.action_close)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickVolumes.forEach { vol ->
                    val isSelected = volumeInput == vol.toString()
                    ToyaFilterPill(
                        label = "${FormatUtils.formatNumber(vol.toDouble())} L",
                        selected = isSelected,
                        onClick = { volumeInput = vol.toString() },
                        modifier = Modifier.testTag("chip_tangki_vol_$vol")
                    )
                }
            }

            OutlinedTextField(
                value = volumeInput,
                onValueChange = {
                    volumeInput = it.filter { ch -> ch.isDigit() }.take(7)
                    errorMsg = null
                },
                label = { Text(stringResource(R.string.tangki_refill_volume_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_tangki_volume")
            )

            OutlinedTextField(
                value = hargaInput,
                onValueChange = {
                    hargaInput = it.filter { ch -> ch.isDigit() }.take(10)
                    errorMsg = null
                },
                label = { Text(stringResource(R.string.tangki_refill_price_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_tangki_price")
            )

            OutlinedTextField(
                value = pemasokInput,
                onValueChange = { pemasokInput = it.take(120) },
                label = { Text(stringResource(R.string.tangki_refill_supplier_label)) },
                placeholder = { Text(stringResource(R.string.tangki_refill_supplier_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_tangki_supplier")
            )

            OutlinedTextField(
                value = catatanInput,
                onValueChange = { catatanInput = it.take(300) },
                label = { Text(stringResource(R.string.perawatan_complete_notes_label)) },
                placeholder = { Text(stringResource(R.string.tangki_refill_notes_hint)) },
                maxLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_tangki_notes")
            )

            Surface(
                onClick = { catatKePengeluaran = !catatKePengeluaran },
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = if (catatKePengeluaran) toyaColors.pastelGreenCard else toyaColors.sheetSurface,
                border = BorderStroke(
                    1.dp,
                    if (catatKePengeluaran) toyaColors.success.copy(alpha = 0.40f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("checkbox_tangki_auto_expense")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = catatKePengeluaran,
                        onCheckedChange = { catatKePengeluaran = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.tangki_refill_auto_expense),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val vol = volumeInput.toDoubleOrNull() ?: 0.0
                    val price = hargaInput.toDoubleOrNull() ?: 0.0
                    if (vol <= 0.0) {
                        errorMsg = invalidVolumeMsg
                        return@Button
                    }
                    onSubmit(
                        vol,
                        price,
                        pemasokInput.trim(),
                        catatanInput.trim(),
                        catatKePengeluaran
                    )
                },
                shape = RoundedCornerShape(ToyaRadius.pill),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_submit_tangki_refill")
            ) {
                Icon(imageVector = IconixtoIcons.Linear.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.tangki_refill_btn_submit),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Dialog untuk menyesuaikan sisa air saat ini dan kapasitas total toren tanpa tercatat sebagai pembelian.
 */
@Composable
fun SesuaikanStokTorenDialog(
    currentStockLiters: Double,
    currentCapacityLiters: Double,
    onDismiss: () -> Unit,
    onSave: (newStock: Double, newCapacity: Double) -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    var stockStr by remember { mutableStateOf(currentStockLiters.toLong().toString()) }
    var capacityStr by remember { mutableStateOf(currentCapacityLiters.toLong().toString()) }
    val fieldColors = ToyaFieldDefaults.softOutlinedColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ToyaRadius.xxl),
        containerColor = toyaColors.surfaceContainerLowest,
        title = {
            Text(
                text = stringResource(R.string.toren_adjust_dialog_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = stockStr,
                    onValueChange = { stockStr = it.filter { ch -> ch.isDigit() }.take(7) },
                    label = { Text(stringResource(R.string.toren_adjust_stock_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_adjust_toren_stock")
                )
                OutlinedTextField(
                    value = capacityStr,
                    onValueChange = { capacityStr = it.filter { ch -> ch.isDigit() }.take(7) },
                    label = { Text(stringResource(R.string.toren_adjust_capacity_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_adjust_toren_capacity")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val newStock = (stockStr.toDoubleOrNull() ?: currentStockLiters).coerceAtLeast(0.0)
                    val newCap = (capacityStr.toDoubleOrNull() ?: currentCapacityLiters).coerceAtLeast(100.0)
                    onSave(newStock, newCap)
                },
                shape = RoundedCornerShape(ToyaRadius.pill),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_confirm_adjust_toren")
            ) {
                Text(stringResource(R.string.toren_adjust_btn_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(ToyaRadius.pill),
                modifier = Modifier.heightIn(min = ToyaSize.touchTarget)
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
