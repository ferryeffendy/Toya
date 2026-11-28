package com.example.ui.components.ro

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.ToyaFilterPill
import com.example.ui.components.specApplicationLabel
import com.example.ui.icons.*
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneInternetSpec
import com.example.util.RoMembraneSpecLookupService

/**
 * Seksi perbandingan baseline & spesifikasi katalog membran RO (Stateless):
 * Memungkinkan pencarian merek/tipe membran, akses katalog & datasheet kustom,
 * tampilan spesifikasi teknis aktif beserta pratinjau target TDS ideal vs air baku,
 * rekomendasi seri tahan TDS tinggi, dan pemilihan ukuran housing membran.
 *
 * Terisolasi dari timer stopwatch maupun input operasional PSI/suhu/debit agar
 * pembaruan waktu stopwatch atau debit tidak memicu rekomposisi katalog/datasheet.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoBaselineComparisonSection(
    brandQuery: String,
    typeQuery: String,
    tdsBakuInput: String,
    gpdPerUnitInput: String,
    selectedCategory: RoMembraneCategory,
    activeSpec: RoMembraneInternetSpec?,
    cachedSpecs: List<RoMembraneInternetSpec>,
    compareSpecIds: List<String>,
    onBrandQueryChange: (String) -> Unit,
    onSelectBrand: (String) -> Unit,
    onTypeQueryChange: (String) -> Unit,
    onSelectModelSpec: (RoMembraneInternetSpec) -> Unit,
    onSelectCategory: (RoMembraneCategory) -> Unit,
    onOpenCatalog: (startInComparison: Boolean) -> Unit,
    onOpenCustomEditor: (initial: RoMembraneInternetSpec?, brand: String, model: String, gpd: String) -> Unit,
    onToggleCompareSpec: (String) -> Unit,
    onCopiedSpec: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var isBrandFieldFocused by remember { mutableStateOf(false) }
    var isTypeFieldFocused by remember { mutableStateOf(false) }

    val matchingBrands = remember(brandQuery, cachedSpecs) {
        RoMembraneSpecLookupService.filterBrands(brandQuery, cachedSpecs)
    }
    val matchingModels = remember(brandQuery, typeQuery, cachedSpecs) {
        RoMembraneSpecLookupService.filterModels(
            brandQuery = brandQuery,
            modelQuery = typeQuery,
            cachedSpecs = cachedSpecs
        )
    }

    val toyaColors = MaterialTheme.toyaColors
    val softFieldColors = ToyaFieldDefaults.softOutlinedColors()

    Surface(
        shape = RoundedCornerShape(ToyaRadius.bentoCard),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_ro_baseline_comparison")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.ro_calc_brand_type_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.ro_calc_brand_type_section_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { onOpenCatalog(compareSpecIds.size == 2) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_open_ro_catalog")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val catalogBtnLabel = if (compareSpecIds.isNotEmpty()) {
                        stringResource(R.string.ro_calc_btn_open_catalog_compared, compareSpecIds.size)
                    } else {
                        stringResource(R.string.ro_calc_btn_open_catalog)
                    }
                    Text(
                        text = catalogBtnLabel,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = {
                        onOpenCustomEditor(
                            null,
                            brandQuery,
                            if (activeSpec == null) typeQuery else "",
                            gpdPerUnitInput
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.pastelBlueCard,
                        contentColor = toyaColors.onPastelCard
                    ),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_add_custom_ro_spec")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.ro_calc_btn_add_custom_spec),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }

            // 1. Input & Autocomplete Merek Membran
            OutlinedTextField(
                value = brandQuery,
                onValueChange = {
                    onBrandQueryChange(it)
                    isBrandFieldFocused = true
                },
                label = { Text(stringResource(R.string.ro_calc_brand_label)) },
                placeholder = { Text(stringResource(R.string.ro_calc_brand_hint)) },
                singleLine = true,
                trailingIcon = {
                    if (brandQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onBrandQueryChange("")
                                isBrandFieldFocused = true
                            },
                            modifier = Modifier.size(ToyaSize.touchTarget)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Clear,
                                contentDescription = stringResource(R.string.depot_profile_clear_field_cd),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = softFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isBrandFieldFocused = it.isFocused }
                    .testTag("input_ro_brand")
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(matchingBrands, key = { it }, contentType = { "ro_brand_pill" }) { brandName ->
                    val isSelected = brandQuery.equals(brandName, ignoreCase = true)
                    ToyaFilterPill(
                        label = brandName,
                        selected = isSelected,
                        onClick = {
                            onSelectBrand(brandName)
                            isBrandFieldFocused = false
                        },
                        modifier = Modifier.testTag(
                            "chip_ro_brand_${brandName.lowercase().filter { it.isLetterOrDigit() }}"
                        )
                    )
                }
            }

            // 2. Input & Autocomplete Tipe / Seri Membran
            OutlinedTextField(
                value = typeQuery,
                onValueChange = {
                    onTypeQueryChange(it)
                    isTypeFieldFocused = true
                },
                label = { Text(stringResource(R.string.ro_calc_type_label)) },
                placeholder = { Text(stringResource(R.string.ro_calc_type_hint)) },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (typeQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onTypeQueryChange("")
                                isTypeFieldFocused = true
                            },
                            modifier = Modifier.size(ToyaSize.touchTarget)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Clear,
                                contentDescription = stringResource(R.string.depot_profile_clear_field_cd),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        isTypeFieldFocused = false
                        focusManager.clearFocus()
                    }
                ),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = softFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isTypeFieldFocused = it.isFocused }
                    .testTag("input_ro_type")
            )

            val showModelSuggestions = matchingModels.isNotEmpty() &&
                (isTypeFieldFocused || isBrandFieldFocused || activeSpec == null ||
                    !activeSpec.modelCode.equals(typeQuery.trim(), ignoreCase = true))

            AnimatedVisibility(visible = showModelSuggestions) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.xl),
                    color = toyaColors.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("list_ro_model_suggestions")
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        matchingModels.take(6).forEach { spec ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .clickable(role = Role.Button) {
                                        onSelectModelSpec(spec)
                                        isTypeFieldFocused = false
                                        isBrandFieldFocused = false
                                        focusManager.clearFocus()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("item_ro_model_suggestion_${spec.id}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${spec.brand} • ${spec.modelCode}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.ro_suggestion_meta_fmt,
                                            roCategoryDisplayName(spec.category),
                                            spec.psiHint,
                                            RoMembraneCalculator.formatDecimalId(spec.maxFeedTdsPpm.toDouble(), 0)
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(ToyaRadius.pill),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.ro_gpd_value_fmt,
                                            RoMembraneCalculator.formatDecimalId(spec.gpdPerUnit.toDouble(), 0)
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (typeQuery.isNotBlank() && activeSpec == null && matchingModels.isEmpty()) {
                FilledTonalButton(
                    onClick = {
                        onOpenCustomEditor(
                            null,
                            brandQuery,
                            typeQuery,
                            gpdPerUnitInput
                        )
                    },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_save_unmatched_custom_spec")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.ro_calc_btn_save_query_custom, typeQuery.trim()),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Kartu Perbandingan Baseline Datasheet Membran Aktif
            activeSpec?.let { spec ->
                RoActiveMembraneSpecCard(
                    spec = spec,
                    tdsBakuInput = tdsBakuInput,
                    cachedSpecs = cachedSpecs,
                    isCompared = spec.id in compareSpecIds,
                    compareCount = compareSpecIds.size,
                    onSelectRecommendedAlternative = onSelectModelSpec,
                    onToggleCompare = {
                        if (spec.id in compareSpecIds && compareSpecIds.size == 2) {
                            onOpenCatalog(true)
                        } else {
                            onToggleCompareSpec(spec.id)
                            if (compareSpecIds.size == 1 && spec.id !in compareSpecIds) {
                                onOpenCatalog(true)
                            }
                        }
                    },
                    onEditOrDuplicate = {
                        onOpenCustomEditor(spec, spec.brand, spec.modelCode, spec.gpdPerUnit.toString())
                    },
                    onCopiedSpec = onCopiedSpec
                )
            }

            // Ukuran Membran (Tersinkron otomatis dengan tipe membran & Kalkulator CIP)
            Text(
                text = stringResource(R.string.ro_calc_size_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val categories = listOf(
                    RoMembraneCategory.SIZE_4040 to R.string.ro_calc_size_4040,
                    RoMembraneCategory.SIZE_4021 to R.string.ro_calc_size_4021,
                    RoMembraneCategory.SIZE_8040 to R.string.ro_calc_size_8040,
                    RoMembraneCategory.RUMAHAN to R.string.ro_calc_size_rumahan
                )
                items(categories, key = { it.first.name }, contentType = { "ro_category_pill" }) { (cat, labelRes) ->
                    ToyaFilterPill(
                        label = stringResource(labelRes),
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(cat) },
                        modifier = Modifier.testTag("chip_ro_cat_${cat.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoActiveMembraneSpecCard(
    spec: RoMembraneInternetSpec,
    tdsBakuInput: String,
    cachedSpecs: List<RoMembraneInternetSpec>,
    isCompared: Boolean,
    compareCount: Int,
    onSelectRecommendedAlternative: (RoMembraneInternetSpec) -> Unit,
    onToggleCompare: () -> Unit,
    onEditOrDuplicate: () -> Unit,
    onCopiedSpec: () -> Unit
) {
    val context = LocalContext.current
    val toyaColors = MaterialTheme.toyaColors
    var showFullDetails by remember(spec.id) { mutableStateOf(false) }

    val gpdDouble = spec.gpdPerUnit.toDouble()
    val stdLpm = RoMembraneCalculator.convertGpdToLpm(gpdDouble)
    val fillDuration19L = RoMembraneSpecLookupService.format19LFillDuration(gpdDouble) ?: "-"
    val parsedTdsBaku = RoMembraneCalculator.parseDecimalInput(tdsBakuInput, allowThousandsDot = true)

    val idealPermeateTds = remember(parsedTdsBaku, spec.nominalRejectionPercent) {
        parsedTdsBaku?.let {
            RoMembraneSpecLookupService.estimateIdealPermeateTdsPpm(it, spec.nominalRejectionPercent)
        }
    }
    val healthyTdsThreshold = remember(parsedTdsBaku, spec.id, spec.minRejectionPercent) {
        parsedTdsBaku?.let {
            RoMembraneSpecLookupService.estimateHealthyTdsThresholdPpm(it, spec)
        }
    }
    val isFeedTdsExceeded = parsedTdsBaku != null && parsedTdsBaku > spec.maxFeedTdsPpm
    val recommendedAlternative = remember(spec, parsedTdsBaku, cachedSpecs) {
        if (parsedTdsBaku != null && isFeedTdsExceeded) {
            RoMembraneSpecLookupService.recommendAlternativeForHighTds(spec, parsedTdsBaku, cachedSpecs)
        } else {
            null
        }
    }

    val isCustom = spec.isCustomLocal || spec.isFromInternet

    Surface(
        shape = RoundedCornerShape(ToyaRadius.xxl),
        color = toyaColors.pastelBlueCard,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_ro_active_spec")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isCustom) IconixtoIcons.Linear.AutoAwesome else IconixtoIcons.Linear.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${spec.brand} • ${spec.modelCode}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = toyaColors.onPastelCard,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.surfaceContainerLowest
                ) {
                    Text(
                        text = stringResource(
                            if (isCustom) R.string.ro_calc_spec_badge_custom else R.string.ro_calc_spec_badge_catalog
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.surfaceContainerLowest
                ) {
                    Text(
                        text = specApplicationLabel(spec.applicationType),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.surfaceContainerLowest
                ) {
                    Text(
                        text = stringResource(
                            R.string.ro_calc_spec_metric_capacity,
                            RoMembraneCalculator.formatDecimalId(gpdDouble, 0),
                            RoMembraneCalculator.formatDecimalId(stdLpm, 2)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.surfaceContainerLowest
                ) {
                    Text(
                        text = stringResource(R.string.ro_calc_spec_metric_19l_time, fillDuration19L),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (spec.activeAreaSqFt != null && spec.activeAreaSqFt > 0) {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = toyaColors.surfaceContainerLowest
                    ) {
                        Text(
                            text = stringResource(
                                R.string.ro_calc_spec_metric_active_area,
                                RoMembraneCalculator.formatDecimalId(spec.activeAreaSqFt.toDouble(), 0)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = stringResource(
                    R.string.ro_calc_spec_metric_psi_rejection,
                    spec.psiHint,
                    RoMembraneCalculator.formatDecimalId(spec.nominalRejectionPercent, 1),
                    RoMembraneCalculator.formatDecimalId(spec.minRejectionPercent, 1)
                ),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = stringResource(R.string.ro_calc_spec_metric_max_tds, spec.maxFeedTdsHint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TextButton(
                onClick = { showFullDetails = !showFullDetails },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_ro_spec_toggle_details")
            ) {
                Icon(
                    imageVector = if (showFullDetails) IconixtoIcons.Linear.ExpandLess else IconixtoIcons.Linear.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(
                        if (showFullDetails) {
                            R.string.ro_calc_spec_toggle_detail_less
                        } else {
                            R.string.ro_calc_spec_toggle_detail_more
                        }
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            AnimatedVisibility(visible = showFullDetails) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(
                            R.string.ro_calc_spec_metric_test_condition,
                            spec.resolvedTestConditionSummary
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            R.string.ro_calc_spec_salt_passage,
                            RoMembraneCalculator.formatDecimalId(spec.saltPassagePercent, 1)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecKeyValueTile(
                            label = stringResource(R.string.ro_calc_spec_label_dimensions),
                            value = spec.dimensionsLabel,
                            modifier = Modifier.weight(1f)
                        )
                        SpecKeyValueTile(
                            label = stringResource(R.string.ro_calc_spec_label_spacer),
                            value = stringResource(R.string.ro_calc_spec_value_spacer, spec.feedSpacerMil),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecKeyValueTile(
                            label = stringResource(R.string.ro_calc_spec_label_delta_psi),
                            value = stringResource(R.string.ro_calc_spec_value_delta_psi, spec.maxDeltaPsi),
                            modifier = Modifier.weight(1f)
                        )
                        SpecKeyValueTile(
                            label = stringResource(R.string.ro_calc_spec_label_recovery),
                            value = stringResource(
                                R.string.ro_calc_spec_value_recovery,
                                spec.testRecoveryPercent,
                                spec.maxRecoveryPercent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecKeyValueTile(
                            label = stringResource(R.string.ro_calc_spec_label_sdi),
                            value = stringResource(R.string.ro_calc_spec_value_sdi, spec.maxFeedSdi),
                            modifier = Modifier.weight(1f)
                        )
                        SpecKeyValueTile(
                            label = stringResource(R.string.ro_calc_spec_label_chlorine),
                            value = stringResource(
                                R.string.ro_spec_chlorine_limit_fmt,
                                RoMembraneCalculator.formatDecimalId(spec.freeChlorineMaxPpm, 2)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.ro_calc_spec_metric_cip_limits,
                            spec.operatingPhRange,
                            spec.cipSafePhRange,
                            spec.cipMaxTempCelsius
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            R.string.ro_calc_spec_metric_operating_limits,
                            spec.maxOperatingPressurePsi,
                            RoMembraneCalculator.formatDecimalId(spec.freeChlorineMaxPpm, 2)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (spec.notes.isNotBlank()) {
                        Text(
                            text = spec.notes,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Pratinjau Target TDS Air Jadi Ideal & Batas Sehat berdasarkan Rejeksi Pabrikan
            if (parsedTdsBaku != null && parsedTdsBaku > 0.0 && idealPermeateTds != null) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.pastelGreenCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.ro_calc_spec_ideal_permeate_preview,
                                RoMembraneCalculator.formatDecimalId(parsedTdsBaku, 0),
                                RoMembraneCalculator.formatDecimalId(spec.nominalRejectionPercent, 1),
                                RoMembraneCalculator.formatDecimalId(idealPermeateTds, 1)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = toyaColors.onSuccessContainer
                        )
                        if (healthyTdsThreshold != null) {
                            Text(
                                text = stringResource(
                                    R.string.ro_calc_spec_healthy_tds_threshold,
                                    RoMembraneCalculator.formatDecimalId(healthyTdsThreshold, 1),
                                    RoMembraneCalculator.formatDecimalId(spec.minRejectionPercent, 1)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = toyaColors.onSuccessContainer.copy(alpha = 0.90f)
                            )
                        }
                    }
                }
            }

            // Peringatan Kecocokan TDS Air Baku & Rekomendasi Seri Tahan TDS Tinggi
            if (isFeedTdsExceeded) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.warningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.WarningAmber,
                                contentDescription = null,
                                tint = toyaColors.onWarningContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.ro_calc_spec_feed_tds_warning,
                                    RoMembraneCalculator.formatDecimalId(parsedTdsBaku, 0),
                                    spec.displayTitle,
                                    RoMembraneCalculator.formatDecimalId(spec.maxFeedTdsPpm.toDouble(), 0)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = toyaColors.onWarningContainer
                            )
                        }
                        if (recommendedAlternative != null) {
                            TextButton(
                                onClick = { onSelectRecommendedAlternative(recommendedAlternative) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .testTag("btn_ro_apply_high_tds_alternative")
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.ro_calc_spec_feed_tds_rec_cta,
                                        recommendedAlternative.displayTitle,
                                        RoMembraneCalculator.formatDecimalId(
                                            recommendedAlternative.maxFeedTdsPpm.toDouble(),
                                            0
                                        )
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Aksi cepat datasheet aktif: Salin, Bandingkan, Ubah/Duplikat
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val summary = RoMembraneSpecLookupService.formatSpecSummaryText(spec)
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("ro_membrane_spec", summary))
                        onCopiedSpec()
                    },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_ro_spec_copy")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.ro_calc_spec_btn_copy),
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                FilledTonalButton(
                    onClick = onToggleCompare,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_ro_spec_compare")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.CompareArrows,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    val label = if (isCompared) {
                        stringResource(R.string.ro_calc_spec_btn_compared_count_fmt, compareCount)
                    } else {
                        stringResource(R.string.ro_calc_spec_btn_compare)
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                FilledTonalButton(
                    onClick = onEditOrDuplicate,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_ro_spec_edit_duplicate")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.ro_calc_spec_btn_duplicate_edit),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecKeyValueTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(ToyaRadius.lg),
        color = MaterialTheme.toyaColors.surfaceContainerLowest,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun roCategoryDisplayName(category: RoMembraneCategory): String {
    return when (category) {
        RoMembraneCategory.SIZE_4040 -> stringResource(R.string.ro_calc_size_4040)
        RoMembraneCategory.SIZE_4021 -> stringResource(R.string.ro_calc_size_4021)
        RoMembraneCategory.SIZE_8040 -> stringResource(R.string.ro_calc_size_8040)
        RoMembraneCategory.RUMAHAN -> stringResource(R.string.ro_calc_size_rumahan)
    }
}
