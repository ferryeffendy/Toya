package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import com.example.ui.icons.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.TangkiRefill
import com.example.data.entity.Transaksi
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.TorenWaterCalculator

/**
 * Konten tab Stok Air Toren (khusus depot Air Mineral atau Keduanya / RO & Mineral)
 * untuk memantau sisa liter, catat beli air tangki, evaluasi susut air, dan kuras/sesuaikan stok.
 */
@Composable
fun TorenStockTab(
    depotProfile: DepotProfile,
    tangkiRefills: List<TangkiRefill>,
    transaksiList: List<Transaksi> = emptyList(),
    isOwner: Boolean,
    onRecordRefill: (
        volumeLiter: Double,
        totalHarga: Double,
        namaPemasok: String,
        catatan: String,
        catatKePengeluaran: Boolean
    ) -> Unit,
    onDeleteRefill: (TangkiRefill) -> Unit,
    onAdjustStock: (newStock: Double, newCapacity: Double) -> Unit,
    onKurasToren: (recordCuciTangkiLog: Boolean) -> Unit,
    precomputedSoldMineralGallons: Int? = null,
    linkedCuciTangkiSchedule: com.example.data.entity.PerawatanItem? = null,
    modifier: Modifier = Modifier
) {
    var showBeliTangkiSheet by remember { mutableStateOf(false) }
    var showAdjustDialog by remember { mutableStateOf(false) }
    var showKurasConfirm by remember { mutableStateOf(false) }
    var recordCuciTangkiOnKuras by remember(linkedCuciTangkiSchedule?.syncId) { mutableStateOf(true) }
    var refillToDelete by remember { mutableStateOf<TangkiRefill?>(null) }

    val waterLossEval = remember(
        depotProfile.currentTankStockLiters,
        tangkiRefills,
        transaksiList,
        precomputedSoldMineralGallons
    ) {
        val totalRefillLiters = tangkiRefills.sumOf { it.volumeLiter.coerceAtLeast(0.0) }
        val soldMineralGallons = precomputedSoldMineralGallons ?: transaksiList
            .filter {
                !KaryawanScopeHelper.isDeletedTransaksi(it) &&
                    it.waterType.equals(Transaksi.WATER_TYPE_MINERAL, ignoreCase = true)
            }
            .sumOf { it.jumlah.coerceAtLeast(0) }
        TorenWaterCalculator.evaluateWaterLoss(
            startingStockLiters = 0.0,
            totalRefillLiters = totalRefillLiters,
            currentStockLiters = depotProfile.currentTankStockLiters,
            soldMineralGallons = soldMineralGallons
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("tab_content_stok_toren")
    ) {
        val columns = if (maxWidth >= ToyaBreakpoint.compactMax) 2 else 1
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = ToyaSpacing.pageHorizontal,
                end = ToyaSpacing.pageHorizontal,
                top = 10.dp,
                bottom = ToyaSpacing.listBottom
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "toren_indicator", span = { GridItemSpan(maxLineSpan) }) {
                TorenStockIndicatorCard(
                    profile = depotProfile,
                    isOwner = isOwner,
                    onBeliTangkiClick = { showBeliTangkiSheet = true },
                    onAdjustStockClick = { showAdjustDialog = true },
                    onKurasTorenClick = {
                        recordCuciTangkiOnKuras = true
                        showKurasConfirm = true
                    }
                )
            }

            if (tangkiRefills.isNotEmpty() || waterLossEval.totalGalonMineralTerjual > 0) {
                item(key = "water_loss_eval", span = { GridItemSpan(maxLineSpan) }) {
                    EvaluasiSusutAirCard(evaluation = waterLossEval)
                }
            }

            item(key = "tangki_history_header", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(R.string.tangki_history_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (tangkiRefills.isEmpty()) {
                item(key = "tangki_history_empty", span = { GridItemSpan(maxLineSpan) }) {
                    ToyaEmptyState(
                        emptyType = ToyaEmptyType.LAPORAN,
                        title = stringResource(R.string.tangki_history_empty_title),
                        subtitle = stringResource(R.string.tangki_history_empty_subtitle),
                        primaryActionLabel = if (isOwner) stringResource(R.string.tangki_history_empty_action) else null,
                        primaryActionIcon = IconixtoIcons.Linear.LocalShipping,
                        primaryActionTestTag = "btn_toren_empty_beli_tangki",
                        onPrimaryAction = if (isOwner) {
                            { showBeliTangkiSheet = true }
                        } else null
                    )
                }
            } else {
                items(tangkiRefills, key = { it.syncId }, contentType = { "tangki_refill_card" }) { refill ->
                    TangkiRefillItemCard(
                        refill = refill,
                        isOwner = isOwner,
                        onDeleteClick = { refillToDelete = refill }
                    )
                }
            }
        }
    }

    if (showBeliTangkiSheet) {
        BeliTangkiBottomSheet(
            onDismiss = { showBeliTangkiSheet = false },
            onSubmit = { volumeLiter, totalHarga, namaPemasok, catatan, catatKePengeluaran ->
                onRecordRefill(volumeLiter, totalHarga, namaPemasok, catatan, catatKePengeluaran)
                showBeliTangkiSheet = false
            }
        )
    }

    if (showAdjustDialog) {
        SesuaikanStokTorenDialog(
            currentStockLiters = depotProfile.currentTankStockLiters,
            currentCapacityLiters = depotProfile.tankCapacityLiters,
            onDismiss = { showAdjustDialog = false },
            onSave = { newStock, newCapacity ->
                onAdjustStock(newStock, newCapacity)
                showAdjustDialog = false
            }
        )
    }

    if (showKurasConfirm) {
        val toyaColors = MaterialTheme.toyaColors
        AlertDialog(
            onDismissRequest = { showKurasConfirm = false },
            shape = RoundedCornerShape(ToyaRadius.lg),
            containerColor = toyaColors.sheetSurface,
            title = {
                Text(
                    text = stringResource(R.string.toren_kuras_confirm_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                androidx.compose.foundation.layout.Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(R.string.toren_kuras_confirm_body))
                    val nextDuePreview = remember(linkedCuciTangkiSchedule?.intervalHari) {
                        linkedCuciTangkiSchedule?.let { schedule ->
                            com.example.util.PerawatanScheduler.calculateNextDueDateMillis(
                                completionDateMillis = System.currentTimeMillis(),
                                intervalHari = schedule.intervalHari
                            )
                        }
                    }
                    androidx.compose.material3.Surface(
                        onClick = { recordCuciTangkiOnKuras = !recordCuciTangkiOnKuras },
                        shape = RoundedCornerShape(ToyaRadius.xl),
                        color = toyaColors.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("toggle_kuras_log_cuci_tangki")
                    ) {
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.Checkbox(
                                checked = recordCuciTangkiOnKuras,
                                onCheckedChange = { recordCuciTangkiOnKuras = it }
                            )
                            androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (linkedCuciTangkiSchedule != null) {
                                        stringResource(
                                            R.string.perawatan_link_toren_kuras_title,
                                            linkedCuciTangkiSchedule.nama
                                        )
                                    } else {
                                        stringResource(R.string.perawatan_link_toren_kuras_standalone)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (nextDuePreview != null) {
                                    Text(
                                        text = stringResource(
                                            R.string.perawatan_link_toren_kuras_preview,
                                            FormatUtils.formatDateUi(nextDuePreview)
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onKurasToren(recordCuciTangkiOnKuras)
                        showKurasConfirm = false
                    },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_confirm_kuras_toren")
                ) {
                    Text(stringResource(R.string.toren_kuras_btn_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showKurasConfirm = false },
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_cancel_kuras_toren")
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    refillToDelete?.let { target ->
        ToyaConfirmDialog(
            title = stringResource(R.string.tangki_delete_confirm_title),
            message = stringResource(
                R.string.tangki_delete_confirm_body,
                FormatUtils.formatNumber(target.volumeLiter),
                FormatUtils.formatRupiah(target.totalHarga)
            ),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            icon = IconixtoIcons.Linear.DeleteOutline,
            confirmTestTag = "btn_confirm_delete_tangki",
            onDismiss = { refillToDelete = null },
            onConfirm = {
                onDeleteRefill(target)
                refillToDelete = null
            }
        )
    }
}
