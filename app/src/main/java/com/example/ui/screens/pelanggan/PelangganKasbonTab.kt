package com.example.ui.screens.pelanggan

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.icons.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.CompactPelangganSearchBar
import com.example.ui.components.HighlightedSearchText
import com.example.ui.components.HydroExpenseFlowIcon
import com.example.ui.components.PelangganActiveFilterChip
import com.example.ui.components.PelangganActiveFilterChipsRow
import com.example.ui.components.PelangganEmptyListState
import com.example.ui.components.PelangganFilterSortBarContainer
import com.example.ui.components.PelangganFilterTriggerChip
import com.example.ui.components.PelangganKasbonKurirFilterSheet
import com.example.ui.components.PelangganSortOptionUi
import com.example.ui.components.PelangganSortRow
import com.example.ui.components.ToyaAdaptiveCurrencyText
import com.example.ui.components.ToyaEmptyType
import com.example.ui.components.ToyaIconBadge
import com.example.ui.components.ToyaLoadingSkeleton
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.ToyaReceiptHelper
import com.example.viewmodel.ActiveReceiptDialog
import com.example.viewmodel.KasbonSortOption
import com.example.viewmodel.PelangganViewModel

/**
 * Tab Kasbon Pelanggan: fokus penagihan piutang dengan total piutang dinamis,
 * filter kurir opsional untuk Pemilik, rincian nota yang dapat diperluas, dan aksi 1-ketuk.
 */
@Composable
internal fun PelangganKasbonTab(
    pelangganViewModel: PelangganViewModel,
    onShowReceiptDialog: (ActiveReceiptDialog) -> Unit,
    pelangganList: List<Pelanggan>,
    transaksiList: List<TransaksiDetail>,
    unpaidKasbonMap: Map<Int, List<TransaksiDetail>>,
    kurirList: List<Kurir>,
    kurirById: Map<Int, String>,
    isKaryawan: Boolean,
    isInitialDataLoaded: Boolean,
    depotProfile: DepotProfile,
    isOwner: Boolean,
    onRequireQuickFill: ((DepotProfile) -> Unit) -> Unit,
    onOpenDetail: (Pelanggan) -> Unit,
    onBayarKasbon: (Pelanggan) -> Unit,
    onAddContactPhone: (Pelanggan) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var sortOptionName by rememberSaveable { mutableStateOf(KasbonSortOption.TERBANYAK.name) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedKurirId by rememberSaveable { mutableStateOf<Int?>(null) }
    var showKurirSheet by remember { mutableStateOf(false) }
    var expandedCustomerIds by remember { mutableStateOf(setOf<Int>()) }

    val sortOption = remember(sortOptionName) {
        runCatching { KasbonSortOption.valueOf(sortOptionName) }
            .getOrDefault(KasbonSortOption.TERBANYAK)
    }

    LaunchedEffect(isKaryawan, kurirList) {
        if (isKaryawan || (selectedKurirId != null && kurirList.none { it.id == selectedKurirId })) {
            selectedKurirId = null
        }
    }

    val effectiveKurirId = if (isKaryawan) null else selectedKurirId
    val canFilterKurir = !isKaryawan && kurirList.isNotEmpty()

    val kurirScopedList = remember(pelangganList, effectiveKurirId) {
        if (effectiveKurirId == null) {
            pelangganList
        } else {
            pelangganList.filter { it.id_kurir_langganan == effectiveKurirId }
        }
    }

    val sortedKasbon = remember(kurirScopedList, sortOption, searchQuery, transaksiList) {
        pelangganViewModel.getSortedKasbonPelanggan(kurirScopedList, sortOption, searchQuery, transaksiList)
    }
    val totalPiutang = remember(sortedKasbon) {
        sortedKasbon.sumOf { it.sisa_kasbon }
    }

    val resetFilters: () -> Unit = {
        searchQuery = ""
        selectedKurirId = null
        focusManager.clearFocus()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        CompactPelangganSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = stringResource(R.string.pelanggan_search_kasbon_hint),
            testTag = "input_search_kasbon",
            resultCount = if (searchQuery.isNotBlank() || effectiveKurirId != null) sortedKasbon.size else null
        )

        PelangganFilterSortBarContainer {
            PelangganSortRow(
                leadingContent = if (canFilterKurir) {
                    {
                        PelangganFilterTriggerChip(
                            activeCount = if (effectiveKurirId != null) 1 else 0,
                            onClick = { showKurirSheet = true },
                            testTag = "btn_open_filter_kasbon"
                        )
                    }
                } else null,
                options = listOf(
                    PelangganSortOptionUi(
                        label = stringResource(R.string.pelanggan_kasbon_sort_terbanyak),
                        selected = sortOption == KasbonSortOption.TERBANYAK,
                        testTag = "sort_kasbon_terbanyak",
                        onClick = { sortOptionName = KasbonSortOption.TERBANYAK.name }
                    ),
                    PelangganSortOptionUi(
                        label = stringResource(R.string.pelanggan_kasbon_sort_terlama),
                        selected = sortOption == KasbonSortOption.TERLAMA,
                        testTag = "sort_kasbon_terlama",
                        onClick = { sortOptionName = KasbonSortOption.TERLAMA.name }
                    ),
                    PelangganSortOptionUi(
                        label = stringResource(R.string.pelanggan_semua_sort_terbaru),
                        selected = sortOption == KasbonSortOption.TERBARU,
                        testTag = "sort_kasbon_terbaru",
                        onClick = { sortOptionName = KasbonSortOption.TERBARU.name }
                    )
                )
            )
        }

        if (effectiveKurirId != null) {
            val kurirName = kurirById[effectiveKurirId].orEmpty()
            if (kurirName.isNotBlank()) {
                PelangganActiveFilterChipsRow(
                    chips = listOf(
                        PelangganActiveFilterChip(
                            label = stringResource(R.string.pelanggan_kurir_short, kurirName),
                            testTag = "active_chip_kasbon_kurir",
                            onRemove = { selectedKurirId = null }
                        )
                    ),
                    onResetAll = resetFilters
                )
            }
        }

        if (!isInitialDataLoaded && pelangganList.isEmpty()) {
            ToyaLoadingSkeleton(
                itemCount = 3,
                message = stringResource(R.string.pelanggan_kasbon_loading)
            )
        } else if (sortedKasbon.isEmpty()) {
            val hasCriteria = searchQuery.isNotBlank() || effectiveKurirId != null
            PelangganEmptyListState(
                emptyType = if (!hasCriteria) ToyaEmptyType.KASBON else ToyaEmptyType.PELANGGAN,
                icon = IconixtoIcons.Linear.HourglassEmpty,
                title = when {
                    searchQuery.isNotBlank() -> stringResource(R.string.pelanggan_empty_not_found_title)
                    effectiveKurirId != null -> stringResource(R.string.pelanggan_empty_filter_title)
                    else -> stringResource(R.string.pelanggan_kasbon_empty_title)
                },
                subtitle = when {
                    searchQuery.isNotBlank() ->
                        stringResource(R.string.pelanggan_empty_search_subtitle, searchQuery.trim())
                    effectiveKurirId != null ->
                        stringResource(R.string.pelanggan_kasbon_empty_kurir_subtitle)
                    else ->
                        stringResource(R.string.pelanggan_kasbon_empty_subtitle)
                },
                secondaryActionTestTag = "btn_empty_reset_kasbon",
                onResetSearch = if (hasCriteria) resetFilters else null
            )
        } else {
            val receiptTitlePattern = stringResource(R.string.pelanggan_kasbon_receipt_title, "%s")
            val fallbackNote = stringResource(R.string.pelanggan_kasbon_no_note)
            val toyaColors = MaterialTheme.toyaColors
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = if (maxWidth >= ToyaBreakpoint.compactMax) 2 else 1
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = ToyaSpacing.pageHorizontal,
                        end = ToyaSpacing.pageHorizontal,
                        top = ToyaSpacing.xs,
                        bottom = ToyaSpacing.listBottomWithFab
                    ),
                    horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.gridGap),
                    verticalArrangement = Arrangement.spacedBy(ToyaSpacing.cardGap)
                ) {
                    item(key = "kasbon_summary_banner", span = { GridItemSpan(maxLineSpan) }) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.lg),
                            color = MaterialTheme.colorScheme.errorContainer,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                            shadowElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    ToyaIconBadge(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        borderColor = Color.Transparent,
                                        size = 38.dp,
                                        cornerRadius = ToyaRadius.sm
                                    ) {
                                        HydroExpenseFlowIcon(
                                            tint = MaterialTheme.colorScheme.onError,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.pelanggan_kasbon_total_piutang),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        ToyaAdaptiveCurrencyText(
                                            amount = totalPiutang,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontFamily = ToyaNumericFontFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            minFontSize = 14.sp,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(ToyaRadius.pill),
                                    color = toyaColors.surfaceContainerLowest
                                ) {
                                    Text(
                                        text = stringResource(R.string.pelanggan_kasbon_customer_count, sortedKasbon.size),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    items(sortedKasbon, key = { it.syncId }, contentType = { "kasbon_customer_card" }) { cust ->
                        val unpaid = unpaidKasbonMap[cust.id].orEmpty()
                        val isExpanded = expandedCustomerIds.contains(cust.id)
                        val displayedUnpaid = if (isExpanded) unpaid else unpaid.take(3)
                        val kurirName = cust.id_kurir_langganan?.let { kurirById[it] }

                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.bentoCard),
                            color = MaterialTheme.toyaColors.surfaceContainerLowest,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .clip(RoundedCornerShape(ToyaRadius.bentoCard))
                                .clickable(role = Role.Button) { onOpenDetail(cust) }
                                .animateContentSize()
                                .testTag("kasbon_card_${cust.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        HighlightedSearchText(
                                            text = cust.nama,
                                            query = searchQuery,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val addrOrPhone = KaryawanScopeHelper.cleanPelangganAlamat(cust.alamat)
                                            .ifBlank { cust.no_hp.ifBlank { fallbackNote } }
                                        HighlightedSearchText(
                                            text = if (kurirName != null) "$addrOrPhone • $kurirName" else addrOrPhone,
                                            query = searchQuery,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        ToyaAdaptiveCurrencyText(
                                            amount = cust.sisa_kasbon,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = ToyaNumericFontFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.error,
                                            minFontSize = 12.sp,
                                            textAlign = TextAlign.End
                                        )
                                        if (unpaid.isNotEmpty()) {
                                            Text(
                                                text = stringResource(R.string.pelanggan_kasbon_unpaid_count, unpaid.size),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                if (unpaid.isNotEmpty()) {
                                    Surface(
                                        color = toyaColors.surfaceContainerLow,
                                        shape = RoundedCornerShape(ToyaRadius.md),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                                    text = stringResource(R.string.pelanggan_kasbon_breakdown_title, unpaid.size),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.error,
                                                    maxLines = 1,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (unpaid.size > 3) {
                                                    Box(
                                                        modifier = Modifier
                                                            .heightIn(min = ToyaSize.touchTarget)
                                                            .clip(RoundedCornerShape(ToyaRadius.xs))
                                                            .clickable(role = Role.Button) {
                                                                expandedCustomerIds = if (isExpanded) {
                                                                    expandedCustomerIds - cust.id
                                                                } else {
                                                                    expandedCustomerIds + cust.id
                                                                }
                                                            }
                                                            .padding(horizontal = 6.dp)
                                                            .testTag("btn_kasbon_toggle_notes_${cust.id}"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = if (isExpanded) {
                                                                stringResource(R.string.pelanggan_kasbon_collapse)
                                                            } else {
                                                                stringResource(R.string.pelanggan_kasbon_expand_more, unpaid.size - 3)
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }
                                            displayedUnpaid.forEach { t ->
                                                val noteSisaKasbon = t.transaksi.remainingKasbonAmount()
                                                val dpPaid = t.transaksi.uangMuka
                                                val isPartiallyPaid = dpPaid > 0L ||
                                                    (t.transaksi.total_harga > noteSisaKasbon && t.transaksi.jumlah > 0)
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = when {
                                                            dpPaid > 0L -> stringResource(
                                                                R.string.pelanggan_kasbon_item_dp,
                                                                FormatUtils.formatDateUi(t.transaksi.tanggal),
                                                                t.transaksi.jumlah,
                                                                FormatUtils.formatRupiah(dpPaid.toDouble())
                                                            )
                                                            isPartiallyPaid -> stringResource(
                                                                R.string.pelanggan_kasbon_item_partial,
                                                                FormatUtils.formatDateUi(t.transaksi.tanggal),
                                                                t.transaksi.jumlah
                                                            )
                                                            else -> stringResource(
                                                                R.string.pelanggan_kasbon_item_regular,
                                                                FormatUtils.formatDateUi(t.transaksi.tanggal),
                                                                t.transaksi.jumlah
                                                            )
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = FormatUtils.formatRupiah(noteSisaKasbon),
                                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                androidx.compose.material3.HorizontalDivider(
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(ToyaRadius.sm),
                                        color = toyaColors.surfaceContainerLow,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val unpaidTxList = unpaid.map { it.transaksi }
                                                val receipt = ToyaReceiptHelper.generateTagihanKasbon(
                                                    cust,
                                                    unpaidTxList,
                                                    depotProfile
                                                )
                                                onShowReceiptDialog(
                                                    ActiveReceiptDialog(
                                                        title = receiptTitlePattern.format(cust.nama),
                                                        receiptText = receipt,
                                                        customerPhone = cust.no_hp,
                                                        data = Pair(cust, unpaidTxList),
                                                        receiptBuilder = { profile ->
                                                            ToyaReceiptHelper.generateTagihanKasbon(
                                                                cust,
                                                                unpaidTxList,
                                                                profile
                                                            )
                                                        }
                                                    )
                                                )
                                            },
                                            modifier = Modifier
                                                .size(ToyaSize.touchTarget)
                                                .testTag("btn_kasbon_print_${cust.id}")
                                        ) {
                                            Icon(
                                                imageVector = IconixtoIcons.Linear.Print,
                                                contentDescription = stringResource(R.string.pelanggan_kasbon_print_cd),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(ToyaRadius.sm),
                                        color = toyaColors.surfaceContainerLow,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val unpaidTxList = unpaid.map { it.transaksi }
                                                val action: (DepotProfile) -> Unit = { activeProfile ->
                                                    val receipt = ToyaReceiptHelper.generateTagihanKasbon(
                                                        cust,
                                                        unpaidTxList,
                                                        activeProfile
                                                    )
                                                    ToyaReceiptHelper.shareReceiptText(
                                                        context = context,
                                                        text = receipt,
                                                        phoneNumber = cust.no_hp,
                                                        depotName = activeProfile.effectiveDepotName()
                                                    )
                                                }
                                                if (isOwner && !depotProfile.hasConfiguredDepotName()) {
                                                    onRequireQuickFill(action)
                                                } else {
                                                    action(depotProfile)
                                                }
                                            },
                                            modifier = Modifier
                                                .size(ToyaSize.touchTarget)
                                                .testTag("btn_kasbon_share_${cust.id}")
                                        ) {
                                            Icon(
                                                imageVector = IconixtoIcons.Linear.Share,
                                                contentDescription = stringResource(R.string.pelanggan_kasbon_share_cd),
                                                tint = toyaColors.success,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (cust.no_hp.isBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(ToyaRadius.sm),
                                            color = toyaColors.surfaceContainerLow,
                                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            IconButton(
                                                onClick = { onAddContactPhone(cust) },
                                                modifier = Modifier
                                                    .size(ToyaSize.touchTarget)
                                                    .testTag("btn_kasbon_add_contact_${cust.id}")
                                            ) {
                                                Icon(
                                                    imageVector = IconixtoIcons.Linear.ContactPhone,
                                                    contentDescription = stringResource(R.string.pelanggan_add_contact_cd),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Button(
                                        onClick = { onBayarKasbon(cust) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        shape = RoundedCornerShape(ToyaRadius.sm),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = ToyaSize.touchTarget)
                                            .testTag("btn_kasbon_bayar_${cust.id}")
                                    ) {
                                        Icon(
                                            imageVector = IconixtoIcons.Linear.Payments,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.pelanggan_kasbon_pay_btn),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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

    if (showKurirSheet && canFilterKurir) {
        PelangganKasbonKurirFilterSheet(
            initialKurirId = effectiveKurirId,
            kurirList = kurirList,
            onDismiss = { showKurirSheet = false },
            onApply = { newKurir ->
                selectedKurirId = newKurir
                showKurirSheet = false
            }
        )
    }
}
