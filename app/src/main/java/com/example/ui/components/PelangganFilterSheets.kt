package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.example.ui.icons.*
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.Kurir
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.CrmPasifSegment
import com.example.util.CrmPasifSort
import com.example.util.CrmRankingPeriod
import com.example.util.CrmRankingSegmentFilter
import com.example.util.CrmRankingSort
import com.example.util.SemuaPelangganQuickFilter
import com.example.util.SemuaPelangganSort

/**
 * Bottom sheet Filter & Urut untuk Tab Semua agar tampilan utama tetap lega dan mudah dipahami.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PelangganSemuaFilterSheet(
    initialQuickFilter: SemuaPelangganQuickFilter,
    initialKurirId: Int?,
    initialStatusMode: Int,
    initialSort: SemuaPelangganSort,
    kurirList: List<Kurir>,
    isKaryawan: Boolean,
    allCount: Int,
    activeCount: Int,
    deletedCount: Int,
    onDismiss: () -> Unit,
    onApply: (
        quickFilter: SemuaPelangganQuickFilter,
        kurirId: Int?,
        statusMode: Int,
        sort: SemuaPelangganSort
    ) -> Unit
) {
    var quickFilter by remember(initialQuickFilter) { mutableStateOf(initialQuickFilter) }
    var selectedKurirId by remember(initialKurirId) { mutableStateOf(initialKurirId) }
    var statusMode by remember(initialStatusMode) { mutableIntStateOf(initialStatusMode) }
    var selectedSort by remember(initialSort) { mutableStateOf(initialSort) }

    PelangganFilterSheetShell(
        title = stringResource(R.string.pelanggan_filter_sheet_title),
        subtitle = stringResource(R.string.pelanggan_filter_sheet_subtitle),
        sheetTestTag = "sheet_filter_semua_pelanggan",
        onDismiss = onDismiss,
        onReset = {
            quickFilter = SemuaPelangganQuickFilter.SEMUA
            selectedKurirId = null
            statusMode = 0
            selectedSort = SemuaPelangganSort.NAMA_AZ
        },
        onApply = { onApply(quickFilter, selectedKurirId, statusMode, selectedSort) }
    ) {
        FilterSectionTitle(stringResource(R.string.pelanggan_filter_section_category))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToyaFilterPill(
                label = stringResource(R.string.filter_all),
                selected = quickFilter == SemuaPelangganQuickFilter.SEMUA,
                onClick = { quickFilter = SemuaPelangganQuickFilter.SEMUA },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("filter_cat_semua")
            )
            ToyaFilterPill(
                label = stringResource(R.string.pelanggan_filter_cat_kasbon),
                selected = quickFilter == SemuaPelangganQuickFilter.KASBON,
                onClick = { quickFilter = SemuaPelangganQuickFilter.KASBON },
                selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                selectedContentColor = MaterialTheme.colorScheme.onErrorContainer,
                selectedBorderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("filter_cat_kasbon")
            )
            ToyaFilterPill(
                label = stringResource(R.string.pelanggan_filter_cat_special_price),
                selected = quickFilter == SemuaPelangganQuickFilter.HARGA_KHUSUS,
                onClick = { quickFilter = SemuaPelangganQuickFilter.HARGA_KHUSUS },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("filter_cat_harga_khusus")
            )
            ToyaFilterPill(
                label = stringResource(R.string.pelanggan_filter_cat_no_phone),
                selected = quickFilter == SemuaPelangganQuickFilter.TANPA_HP,
                onClick = { quickFilter = SemuaPelangganQuickFilter.TANPA_HP },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("filter_cat_tanpa_hp")
            )
        }

        if (!isKaryawan && kurirList.isNotEmpty()) {
            FilterSectionTitle(stringResource(R.string.pelanggan_form_kurir_label))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToyaFilterPill(
                    label = stringResource(R.string.pelanggan_filter_kurir_all),
                    selected = selectedKurirId == null,
                    onClick = { selectedKurirId = null },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("filter_kurir_all")
                )
                kurirList.forEach { kurir ->
                    ToyaFilterPill(
                        label = kurir.nama,
                        selected = selectedKurirId == kurir.id,
                        onClick = { selectedKurirId = kurir.id },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("filter_kurir_${kurir.id}")
                    )
                }
            }
        }

        if (!isKaryawan && deletedCount > 0) {
            FilterSectionTitle(stringResource(R.string.pelanggan_filter_section_status))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToyaFilterPill(
                    label = stringResource(R.string.pelanggan_semua_filter_all, allCount),
                    selected = statusMode == 0,
                    onClick = { statusMode = 0 },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("filter_semua_all")
                )
                ToyaFilterPill(
                    label = stringResource(R.string.pelanggan_semua_filter_active, activeCount),
                    selected = statusMode == 1,
                    onClick = { statusMode = 1 },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("filter_semua_active")
                )
                ToyaFilterPill(
                    label = stringResource(R.string.pelanggan_semua_filter_deleted, deletedCount),
                    selected = statusMode == 2,
                    onClick = { statusMode = 2 },
                    selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                    selectedContentColor = MaterialTheme.colorScheme.onErrorContainer,
                    selectedBorderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("filter_semua_deleted")
                )
            }
        }

        FilterSectionTitle(stringResource(R.string.pelanggan_filter_section_sort))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToyaFilterPill(
                label = stringResource(R.string.pelanggan_semua_sort_nama),
                selected = selectedSort == SemuaPelangganSort.NAMA_AZ,
                onClick = { selectedSort = SemuaPelangganSort.NAMA_AZ },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("filter_sort_nama")
            )
            ToyaFilterPill(
                label = stringResource(R.string.pelanggan_semua_sort_kasbon),
                selected = selectedSort == SemuaPelangganSort.KASBON_TERTINGGI,
                onClick = { selectedSort = SemuaPelangganSort.KASBON_TERTINGGI },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("filter_sort_kasbon")
            )
            ToyaFilterPill(
                label = stringResource(R.string.pelanggan_semua_sort_terbaru),
                selected = selectedSort == SemuaPelangganSort.TERBARU,
                onClick = { selectedSort = SemuaPelangganSort.TERBARU },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("filter_sort_terbaru")
            )
        }
    }
}

/**
 * Bottom sheet Filter & Urut untuk Tab Pasif (segmen Berisiko Churn, Pernah Rutin, Belum Order,
 * filter Kurir Langganan khusus Pemilik, dan kriteria urut).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PelangganPasifFilterSheet(
    initialSegment: CrmPasifSegment,
    initialSort: CrmPasifSort,
    initialKurirId: Int? = null,
    kurirList: List<Kurir> = emptyList(),
    isKaryawan: Boolean = false,
    onDismiss: () -> Unit,
    onApply: (segment: CrmPasifSegment, sort: CrmPasifSort, kurirId: Int?) -> Unit
) {
    var segment by remember(initialSegment) { mutableStateOf(initialSegment) }
    var sort by remember(initialSort) { mutableStateOf(initialSort) }
    var selectedKurirId by remember(initialKurirId) { mutableStateOf(initialKurirId) }

    PelangganFilterSheetShell(
        title = stringResource(R.string.crm_pasif_filter_sheet_title),
        subtitle = stringResource(R.string.crm_pasif_filter_sheet_subtitle),
        sheetTestTag = "sheet_filter_pasif_pelanggan",
        onDismiss = onDismiss,
        onReset = {
            segment = CrmPasifSegment.SEMUA
            sort = CrmPasifSort.TERLAMA_PASIF
            selectedKurirId = null
        },
        onApply = { onApply(segment, sort, selectedKurirId) }
    ) {
        FilterSectionTitle(stringResource(R.string.pelanggan_filter_section_category))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToyaFilterPill(
                label = stringResource(R.string.filter_all),
                selected = segment == CrmPasifSegment.SEMUA,
                onClick = { segment = CrmPasifSegment.SEMUA },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("pasif_segment_semua")
            )
            ToyaFilterPill(
                label = stringResource(R.string.crm_pasif_segment_churn_risk),
                selected = segment == CrmPasifSegment.BERISIKO_CHURN,
                onClick = { segment = CrmPasifSegment.BERISIKO_CHURN },
                selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                selectedContentColor = MaterialTheme.colorScheme.onErrorContainer,
                selectedBorderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("pasif_segment_churn_risk")
            )
            ToyaFilterPill(
                label = stringResource(R.string.crm_pasif_segment_pernah_rutin),
                selected = segment == CrmPasifSegment.PERNAH_RUTIN,
                onClick = { segment = CrmPasifSegment.PERNAH_RUTIN },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("pasif_segment_pernah_rutin")
            )
            ToyaFilterPill(
                label = stringResource(R.string.crm_pasif_segment_belum_order),
                selected = segment == CrmPasifSegment.BELUM_PERNAH_ORDER,
                onClick = { segment = CrmPasifSegment.BELUM_PERNAH_ORDER },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("pasif_segment_belum_order")
            )
        }

        if (!isKaryawan && kurirList.isNotEmpty()) {
            FilterSectionTitle(stringResource(R.string.pelanggan_form_kurir_label))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToyaFilterPill(
                    label = stringResource(R.string.pelanggan_filter_kurir_all),
                    selected = selectedKurirId == null,
                    onClick = { selectedKurirId = null },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("pasif_filter_kurir_all")
                )
                kurirList.forEach { kurir ->
                    ToyaFilterPill(
                        label = kurir.nama,
                        selected = selectedKurirId == kurir.id,
                        onClick = { selectedKurirId = kurir.id },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("pasif_filter_kurir_${kurir.id}")
                    )
                }
            }
        }

        FilterSectionTitle(stringResource(R.string.pelanggan_filter_section_sort))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToyaFilterPill(
                label = stringResource(R.string.crm_jadwal_sort_terlama),
                selected = sort == CrmPasifSort.TERLAMA_PASIF,
                onClick = { sort = CrmPasifSort.TERLAMA_PASIF },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("pasif_sort_terlama")
            )
            ToyaFilterPill(
                label = stringResource(R.string.pelanggan_kasbon_sort_terbanyak),
                selected = sort == CrmPasifSort.GALON_TERBANYAK,
                onClick = { sort = CrmPasifSort.GALON_TERBANYAK },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("pasif_sort_galon")
            )
            ToyaFilterPill(
                label = stringResource(R.string.pelanggan_semua_sort_nama),
                selected = sort == CrmPasifSort.NAMA_AZ,
                onClick = { sort = CrmPasifSort.NAMA_AZ },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("pasif_sort_nama")
            )
        }
    }
}

/**
 * Bottom sheet pilihan Kurir Langganan untuk Tab Jadwal CRM (khusus Pemilik).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PelangganJadwalKurirFilterSheet(
    initialKurirId: Int?,
    kurirList: List<Kurir>,
    onDismiss: () -> Unit,
    onApply: (kurirId: Int?) -> Unit
) {
    var selectedKurirId by remember(initialKurirId) { mutableStateOf(initialKurirId) }

    PelangganFilterSheetShell(
        title = stringResource(R.string.crm_jadwal_kurir_sheet_title),
        subtitle = stringResource(R.string.crm_jadwal_kurir_sheet_subtitle),
        sheetTestTag = "sheet_filter_jadwal_kurir",
        onDismiss = onDismiss,
        onReset = { selectedKurirId = null },
        onApply = { onApply(selectedKurirId) }
    ) {
        FilterSectionTitle(stringResource(R.string.pelanggan_form_kurir_label))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToyaFilterPill(
                label = stringResource(R.string.pelanggan_filter_kurir_all),
                selected = selectedKurirId == null,
                onClick = { selectedKurirId = null },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("jadwal_filter_kurir_all")
            )
            kurirList.forEach { kurir ->
                ToyaFilterPill(
                    label = kurir.nama,
                    selected = selectedKurirId == kurir.id,
                    onClick = { selectedKurirId = kurir.id },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("jadwal_filter_kurir_${kurir.id}")
                )
            }
        }
    }
}

/**
 * Bottom sheet pilihan Kurir Langganan untuk Tab Kasbon (khusus Pemilik).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PelangganKasbonKurirFilterSheet(
    initialKurirId: Int?,
    kurirList: List<Kurir>,
    onDismiss: () -> Unit,
    onApply: (kurirId: Int?) -> Unit
) {
    var selectedKurirId by remember(initialKurirId) { mutableStateOf(initialKurirId) }

    PelangganFilterSheetShell(
        title = stringResource(R.string.pelanggan_kasbon_kurir_sheet_title),
        subtitle = stringResource(R.string.pelanggan_kasbon_kurir_sheet_subtitle),
        sheetTestTag = "sheet_filter_kasbon_kurir",
        onDismiss = onDismiss,
        onReset = { selectedKurirId = null },
        onApply = { onApply(selectedKurirId) }
    ) {
        FilterSectionTitle(stringResource(R.string.pelanggan_form_kurir_label))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToyaFilterPill(
                label = stringResource(R.string.pelanggan_filter_kurir_all),
                selected = selectedKurirId == null,
                onClick = { selectedKurirId = null },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("kasbon_filter_kurir_all")
            )
            kurirList.forEach { kurir ->
                ToyaFilterPill(
                    label = kurir.nama,
                    selected = selectedKurirId == kurir.id,
                    onClick = { selectedKurirId = kurir.id },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("kasbon_filter_kurir_${kurir.id}")
                )
            }
        }
    }
}

/**
 * Bottom sheet Filter & Urut untuk Tab Ranking (Periode Waktu, Segmen Loyalitas VIP/Rutin,
 * Kurir Langganan khusus Pemilik, dan Urutan Galon vs Omzet).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PelangganRankingFilterSheet(
    initialPeriod: CrmRankingPeriod,
    initialSegment: CrmRankingSegmentFilter,
    initialSort: CrmRankingSort,
    initialKurirId: Int? = null,
    vipCount: Int,
    rutinCount: Int,
    kurirList: List<Kurir> = emptyList(),
    isKaryawan: Boolean = false,
    onDismiss: () -> Unit,
    onApply: (
        period: CrmRankingPeriod,
        segment: CrmRankingSegmentFilter,
        sort: CrmRankingSort,
        kurirId: Int?
    ) -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    var period by remember(initialPeriod) { mutableStateOf(initialPeriod) }
    var segment by remember(initialSegment) { mutableStateOf(initialSegment) }
    var sort by remember(initialSort) { mutableStateOf(initialSort) }
    var selectedKurirId by remember(initialKurirId) { mutableStateOf(initialKurirId) }

    PelangganFilterSheetShell(
        title = stringResource(R.string.crm_ranking_filter_sheet_title),
        subtitle = stringResource(R.string.crm_ranking_filter_sheet_subtitle),
        sheetTestTag = "sheet_filter_ranking_pelanggan",
        onDismiss = onDismiss,
        onReset = {
            period = CrmRankingPeriod.SEMUA
            segment = CrmRankingSegmentFilter.SEMUA
            sort = CrmRankingSort.GALON
            selectedKurirId = null
        },
        onApply = { onApply(period, segment, sort, selectedKurirId) }
    ) {
        FilterSectionTitle(stringResource(R.string.crm_ranking_section_period))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToyaFilterPill(
                label = stringResource(R.string.crm_ranking_period_semua),
                selected = period == CrmRankingPeriod.SEMUA,
                onClick = { period = CrmRankingPeriod.SEMUA },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("sheet_ranking_period_semua")
            )
            ToyaFilterPill(
                label = stringResource(R.string.crm_ranking_period_bulan_ini),
                selected = period == CrmRankingPeriod.BULAN_INI,
                onClick = { period = CrmRankingPeriod.BULAN_INI },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("sheet_ranking_period_bulan_ini")
            )
            ToyaFilterPill(
                label = stringResource(R.string.crm_ranking_period_30_hari),
                selected = period == CrmRankingPeriod.TIGA_PULUH_HARI,
                onClick = { period = CrmRankingPeriod.TIGA_PULUH_HARI },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("sheet_ranking_period_30_hari")
            )
        }

        FilterSectionTitle(stringResource(R.string.crm_ranking_section_segment))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToyaFilterPill(
                label = stringResource(R.string.filter_all),
                selected = segment == CrmRankingSegmentFilter.SEMUA,
                onClick = { segment = CrmRankingSegmentFilter.SEMUA },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("ranking_segment_all")
            )
            ToyaFilterPill(
                label = stringResource(R.string.crm_ranking_segment_vip, vipCount),
                selected = segment == CrmRankingSegmentFilter.VIP,
                onClick = { segment = CrmRankingSegmentFilter.VIP },
                selectedContainerColor = toyaColors.warningContainer,
                selectedContentColor = toyaColors.onWarningContainer,
                selectedBorderColor = toyaColors.warning.copy(alpha = 0.45f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("ranking_segment_vip")
            )
            ToyaFilterPill(
                label = stringResource(R.string.crm_ranking_segment_rutin, rutinCount),
                selected = segment == CrmRankingSegmentFilter.RUTIN,
                onClick = { segment = CrmRankingSegmentFilter.RUTIN },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("ranking_segment_rutin")
            )
        }

        if (!isKaryawan && kurirList.isNotEmpty()) {
            FilterSectionTitle(stringResource(R.string.pelanggan_form_kurir_label))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToyaFilterPill(
                    label = stringResource(R.string.pelanggan_filter_kurir_all),
                    selected = selectedKurirId == null,
                    onClick = { selectedKurirId = null },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("ranking_filter_kurir_all")
                )
                kurirList.forEach { kurir ->
                    ToyaFilterPill(
                        label = kurir.nama,
                        selected = selectedKurirId == kurir.id,
                        onClick = { selectedKurirId = kurir.id },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("ranking_filter_kurir_${kurir.id}")
                    )
                }
            }
        }

        FilterSectionTitle(stringResource(R.string.pelanggan_filter_section_sort))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ToyaFilterPill(
                label = stringResource(R.string.laporan_sort_galon),
                selected = sort == CrmRankingSort.GALON,
                onClick = { sort = CrmRankingSort.GALON },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("ranking_sort_galon")
            )
            ToyaFilterPill(
                label = stringResource(R.string.crm_ranking_sort_omzet),
                selected = sort == CrmRankingSort.OMZET,
                onClick = { sort = CrmRankingSort.OMZET },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("ranking_sort_omzet")
            )
        }
    }
}

@Composable
private fun FilterSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PelangganFilterSheetShell(
    title: String,
    subtitle: String,
    sheetTestTag: String,
    onDismiss: () -> Unit,
    onReset: () -> Unit,
    onApply: () -> Unit,
    content: @Composable () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val toyaColors = MaterialTheme.toyaColors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = ToyaBreakpoint.sheetMaxWidth,
        containerColor = toyaColors.sheetSurface,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = RoundedCornerShape(topStart = ToyaRadius.sheetTop, topEnd = ToyaRadius.sheetTop),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = ToyaSpacing.pageHorizontal)
                .padding(bottom = ToyaSpacing.pageHorizontal)
                .testTag(sheetTestTag),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        containerColor = toyaColors.pastelBlueCard,
                        borderColor = Color.Transparent,
                        size = 42.dp,
                        cornerRadius = 21.dp
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Tune,
                            contentDescription = null,
                            tint = toyaColors.onPastelCard,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(ToyaSize.touchTarget)
                        .testTag("btn_close_${sheetTestTag}")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Close,
                        contentDescription = stringResource(R.string.action_close)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                content()
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(0.7f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_filter_sheet_reset")
                ) {
                    Text(
                        text = stringResource(R.string.action_reset),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = onApply,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_filter_sheet_apply")
                ) {
                    Text(
                        text = stringResource(R.string.pelanggan_filter_apply_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
