package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.icons.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.RoComparisonMetric
import com.example.util.RoMembraneApplicationType
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneInternetSpec
import com.example.util.RoMembraneSpecLookupService
import com.example.util.RoSpecComparisonWinner

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoMembraneCatalogSheet(
    activeSpecId: String?,
    cachedSpecs: List<RoMembraneInternetSpec>,
    compareSpecIds: List<String>,
    initialCategoryFilter: RoMembraneCategory? = null,
    initialStartInComparison: Boolean = false,
    onSelectSpec: (RoMembraneInternetSpec) -> Unit,
    onToggleCompare: (String) -> Unit,
    onClearCompare: () -> Unit,
    onOpenCustomEditor: (prefillSpec: RoMembraneInternetSpec?, queryText: String) -> Unit,
    onDeleteCustomSpec: (String) -> Unit,
    onCopiedComparison: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf(initialCategoryFilter) }
    var applicationFilter by remember { mutableStateOf<RoMembraneApplicationType?>(null) }
    var customOnly by remember { mutableStateOf(false) }
    var showComparisonView by remember(initialStartInComparison) {
        mutableStateOf(initialStartInComparison && compareSpecIds.size == 2)
    }

    val allMergedSpecs = remember(cachedSpecs) {
        RoMembraneSpecLookupService.filterCatalogSpecs(cachedSpecs = cachedSpecs)
    }
    val compareSpecs = remember(compareSpecIds, allMergedSpecs) {
        compareSpecIds.mapNotNull { id -> allMergedSpecs.firstOrNull { it.id == id } }
    }
    if (showComparisonView && compareSpecs.size < 2) {
        showComparisonView = false
    }

    val filteredSpecs = remember(searchQuery, categoryFilter, applicationFilter, customOnly, cachedSpecs) {
        RoMembraneSpecLookupService.filterCatalogSpecs(
            query = searchQuery,
            categoryFilter = categoryFilter,
            applicationFilter = applicationFilter,
            customOnly = customOnly,
            cachedSpecs = cachedSpecs
        )
    }

    val toyaColors = MaterialTheme.toyaColors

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
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = ToyaSpacing.pageHorizontal)
        ) {
            if (showComparisonView && compareSpecs.size == 2) {
                val left = compareSpecs[0]
                val right = compareSpecs[1]
                val rows = remember(left, right) {
                    RoMembraneSpecLookupService.buildComparisonRows(left, right)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { showComparisonView = false },
                            modifier = Modifier
                                .size(ToyaSize.touchTarget)
                                .testTag("btn_ro_compare_back")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.ArrowBack,
                                contentDescription = stringResource(R.string.ro_catalog_compare_back)
                            )
                        }
                        Text(
                            text = stringResource(R.string.ro_catalog_compare_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            val summary = RoMembraneSpecLookupService.formatComparisonSummaryText(left, right)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("ro_spec_comparison", summary))
                            onCopiedComparison()
                        },
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = toyaColors.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_ro_compare_copy")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.ro_catalog_compare_copy),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                // Header kolom kiri vs kanan
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompareHeaderSpecCard(
                        spec = left,
                        isActive = left.id == activeSpecId,
                        onUse = {
                            onSelectSpec(left)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    CompareHeaderSpecCard(
                        spec = right,
                        isActive = right.id == activeSpecId,
                        onUse = {
                            onSelectSpec(right)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(rows, key = { it.metric.name }, contentType = { "ro_compare_row" }) { row ->
                        ComparisonMetricRowCard(
                            metricLabel = comparisonMetricLabel(row.metric),
                            leftValue = row.leftValue,
                            rightValue = row.rightValue,
                            winner = row.winner
                        )
                    }
                }
            } else {
                // Header Katalog
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ToyaIconBadge(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            size = 42.dp,
                            cornerRadius = 11.dp
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Science,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.ro_catalog_sheet_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.ro_catalog_sheet_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(ToyaSize.touchTarget)
                            .testTag("btn_ro_catalog_close")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Close,
                            contentDescription = stringResource(R.string.action_close)
                        )
                    }
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )

                Spacer(modifier = Modifier.padding(top = 10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.ro_catalog_search_hint), maxLines = 1) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Search,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(ToyaSize.touchTarget)
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Clear,
                                    contentDescription = stringResource(R.string.cd_clear_search)
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    colors = ToyaFieldDefaults.softOutlinedColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_ro_catalog_search")
                )

                Spacer(modifier = Modifier.padding(top = 8.dp))

                // Filter ukuran elemen
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item(key = "cat_all") {
                        ToyaFilterPill(
                            label = stringResource(R.string.filter_all),
                            selected = categoryFilter == null,
                            onClick = { categoryFilter = null },
                            modifier = Modifier.testTag("chip_catalog_cat_all")
                        )
                    }
                    val cats = listOf(
                        RoMembraneCategory.SIZE_4040 to R.string.ro_calc_size_4040,
                        RoMembraneCategory.SIZE_4021 to R.string.ro_calc_size_4021,
                        RoMembraneCategory.SIZE_8040 to R.string.ro_calc_size_8040,
                        RoMembraneCategory.RUMAHAN to R.string.ro_calc_size_rumahan
                    )
                    items(cats, key = { it.first.name }) { (cat, labelRes) ->
                        ToyaFilterPill(
                            label = stringResource(labelRes),
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                            modifier = Modifier.testTag("chip_catalog_cat_${cat.name.lowercase()}")
                        )
                    }
                }

                // Filter jenis aplikasi & kustom
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val apps = listOf(
                        RoMembraneApplicationType.ULTRA_LOW_PRESSURE to R.string.ro_calc_spec_app_ulp,
                        RoMembraneApplicationType.BRACKISH to R.string.ro_calc_spec_app_brackish,
                        RoMembraneApplicationType.FOULING_RESISTANT to R.string.ro_calc_spec_app_fr,
                        RoMembraneApplicationType.SEAWATER to R.string.ro_calc_spec_app_seawater
                    )
                    items(apps, key = { it.first.name }) { (app, labelRes) ->
                        ToyaFilterPill(
                            label = stringResource(labelRes),
                            selected = applicationFilter == app,
                            onClick = { applicationFilter = if (applicationFilter == app) null else app },
                            modifier = Modifier.testTag("chip_catalog_app_${app.name.lowercase()}")
                        )
                    }
                    item(key = "filter_custom_only") {
                        ToyaFilterPill(
                            label = stringResource(R.string.ro_catalog_filter_custom_only),
                            selected = customOnly,
                            onClick = { customOnly = !customOnly },
                            modifier = Modifier.testTag("chip_catalog_custom_only")
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.ro_catalog_count_fmt, filteredSpecs.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { onOpenCustomEditor(null, searchQuery) },
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_catalog_new_custom")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.ro_calc_btn_add_custom_spec))
                    }
                }

                if (filteredSpecs.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.xxl),
                        color = toyaColors.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = stringResource(R.string.ro_catalog_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.padding(top = 4.dp))
                            Text(
                                text = stringResource(R.string.ro_catalog_empty_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.padding(top = 12.dp))
                            Button(
                                onClick = { onOpenCustomEditor(null, searchQuery) },
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                modifier = Modifier
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .testTag("btn_catalog_empty_add_custom")
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.ro_calc_btn_add_custom_spec))
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(filteredSpecs, key = { it.id }, contentType = { "ro_catalog_spec" }) { spec ->
                            val isActive = spec.id == activeSpecId
                            val isCompared = spec.id in compareSpecIds
                            CatalogSpecItemCard(
                                spec = spec,
                                isActive = isActive,
                                isCompared = isCompared,
                                onUse = {
                                    onSelectSpec(spec)
                                    onDismiss()
                                },
                                onToggleCompare = { onToggleCompare(spec.id) },
                                onEdit = { onOpenCustomEditor(spec, "") },
                                onDelete = { onDeleteCustomSpec(spec.id) }
                            )
                        }
                    }
                }

                if (compareSpecs.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.xl),
                        color = toyaColors.pastelBlueCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.ro_catalog_compare_bar_fmt,
                                    compareSpecs.size,
                                    compareSpecs.joinToString(" vs ") { it.modelCode }
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = toyaColors.onPastelCard,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = onClearCompare,
                                    modifier = Modifier
                                        .heightIn(min = ToyaSize.touchTarget)
                                        .testTag("btn_catalog_clear_compare")
                                ) {
                                    Text(stringResource(R.string.ro_catalog_compare_btn_clear))
                                }
                                Button(
                                    onClick = { showComparisonView = true },
                                    enabled = compareSpecs.size == 2,
                                    shape = RoundedCornerShape(ToyaRadius.pill),
                                    modifier = Modifier
                                        .heightIn(min = ToyaSize.touchTarget)
                                        .testTag("btn_catalog_open_comparison")
                                ) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.CompareArrows,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.ro_catalog_compare_btn_open))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


