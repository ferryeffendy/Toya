package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.example.ui.icons.*
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.RoMembraneApplicationType
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneCatalogData
import com.example.util.RoMembraneCategory
import com.example.util.RoMembraneInternetSpec
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoMembraneCustomSpecSheet(
    initialSpec: RoMembraneInternetSpec? = null,
    prefillBrand: String = "",
    prefillModel: String = "",
    prefillCategory: RoMembraneCategory = RoMembraneCategory.SIZE_4040,
    prefillGpd: String = "",
    onSaveSpec: (RoMembraneInternetSpec) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditingExistingCustom = initialSpec != null && (initialSpec.isCustomLocal || initialSpec.isFromInternet)

    var brand by remember(initialSpec, prefillBrand) {
        mutableStateOf(initialSpec?.brand ?: prefillBrand)
    }
    var modelCode by remember(initialSpec, prefillModel) {
        mutableStateOf(initialSpec?.modelCode ?: prefillModel)
    }
    var category by remember(initialSpec, prefillCategory) {
        mutableStateOf(initialSpec?.category ?: prefillCategory)
    }
    var applicationType by remember(initialSpec, prefillCategory) {
        mutableStateOf(
            initialSpec?.applicationType ?: when (prefillCategory) {
                RoMembraneCategory.RUMAHAN -> RoMembraneApplicationType.RESIDENTIAL
                else -> RoMembraneApplicationType.ULTRA_LOW_PRESSURE
            }
        )
    }
    var gpdText by remember(initialSpec, prefillGpd) {
        mutableStateOf(
            initialSpec?.gpdPerUnit?.toString()
                ?: prefillGpd.ifBlank {
                    when (prefillCategory) {
                        RoMembraneCategory.SIZE_4040 -> "2600"
                        RoMembraneCategory.SIZE_4021 -> "950"
                        RoMembraneCategory.SIZE_8040 -> "10500"
                        RoMembraneCategory.RUMAHAN -> "100"
                    }
                }
        )
    }
    var testPsiText by remember(initialSpec) {
        mutableStateOf(
            (initialSpec?.testPressurePsi ?: if (category == RoMembraneCategory.RUMAHAN) 60 else 150).toString()
        )
    }
    var maxOpPsiText by remember(initialSpec) {
        mutableStateOf(
            (initialSpec?.maxOperatingPressurePsi ?: if (category == RoMembraneCategory.RUMAHAN) 300 else 600).toString()
        )
    }
    var testNaClText by remember(initialSpec) {
        mutableStateOf(
            (initialSpec?.testFeedNaClPpm ?: if (category == RoMembraneCategory.RUMAHAN) 250 else 1500).toString()
        )
    }
    var maxFeedTdsText by remember(initialSpec) {
        mutableStateOf(
            (initialSpec?.maxFeedTdsPpm ?: if (category == RoMembraneCategory.RUMAHAN) 1000 else 2000).toString()
        )
    }
    var nomRejectionText by remember(initialSpec) {
        mutableStateOf(
            RoMembraneCalculator.formatPlainDecimalId(initialSpec?.nominalRejectionPercent ?: 99.0, 1)
        )
    }
    var minRejectionText by remember(initialSpec) {
        mutableStateOf(
            RoMembraneCalculator.formatPlainDecimalId(initialSpec?.minRejectionPercent ?: 98.5, 1)
        )
    }
    var areaText by remember(initialSpec) {
        mutableStateOf(initialSpec?.activeAreaSqFt?.toString() ?: "")
    }
    var recoveryText by remember(initialSpec) {
        mutableStateOf(
            (initialSpec?.testRecoveryPercent ?: RoMembraneCatalogData.defaultTestRecoveryForCategory(category)).toString()
        )
    }
    var deltaPsiText by remember(initialSpec) {
        mutableStateOf(
            (initialSpec?.maxDeltaPsi ?: RoMembraneCatalogData.defaultDeltaPsiForCategory(category)).toString()
        )
    }
    var spacerText by remember(initialSpec) {
        mutableStateOf(
            (initialSpec?.feedSpacerMil
                ?: RoMembraneCatalogData.defaultFeedSpacerForApplication(applicationType, category)).toString()
        )
    }
    var cipPhRangeText by remember(initialSpec) {
        mutableStateOf(initialSpec?.cipSafePhRange ?: "pH 2,0 – 12,0")
    }
    var cipMaxTempText by remember(initialSpec) {
        mutableStateOf((initialSpec?.cipMaxTempCelsius ?: 45).toString())
    }
    var notesText by remember(initialSpec) {
        mutableStateOf(initialSpec?.notes ?: "")
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val requiredErrMsg = stringResource(R.string.ro_custom_err_required)

    val toyaColors = MaterialTheme.toyaColors
    val softFieldColors = ToyaFieldDefaults.softOutlinedColors()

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
                            text = stringResource(
                                if (isEditingExistingCustom) {
                                    R.string.ro_custom_sheet_title_edit
                                } else {
                                    R.string.ro_custom_sheet_title_add
                                }
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.ro_custom_sheet_subtitle),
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
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = {
                            brand = it
                            validationError = null
                        },
                        label = { Text(stringResource(R.string.ro_custom_field_brand)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        colors = softFieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_custom_spec_brand")
                    )
                    OutlinedTextField(
                        value = modelCode,
                        onValueChange = {
                            modelCode = it
                            validationError = null
                        },
                        label = { Text(stringResource(R.string.ro_custom_field_model)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        colors = softFieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_custom_spec_model")
                    )
                }

                Text(
                    text = stringResource(R.string.ro_custom_field_category),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(
                        items = RoMembraneCategory.entries,
                        key = { it.name },
                        contentType = { "ro_custom_cat_pill" }
                    ) { cat ->
                        ToyaFilterPill(
                            label = specCategoryLabel(cat),
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (cat == RoMembraneCategory.RUMAHAN) {
                                    applicationType = RoMembraneApplicationType.RESIDENTIAL
                                } else if (applicationType == RoMembraneApplicationType.RESIDENTIAL) {
                                    applicationType = RoMembraneApplicationType.ULTRA_LOW_PRESSURE
                                }
                                recoveryText = RoMembraneCatalogData.defaultTestRecoveryForCategory(cat).toString()
                                deltaPsiText = RoMembraneCatalogData.defaultDeltaPsiForCategory(cat).toString()
                            },
                            modifier = Modifier.testTag("chip_custom_spec_cat_${cat.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.ro_custom_field_app_type),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(
                        items = RoMembraneApplicationType.entries,
                        key = { it.name },
                        contentType = { "ro_custom_app_pill" }
                    ) { app ->
                        ToyaFilterPill(
                            label = specApplicationLabel(app),
                            selected = applicationType == app,
                            onClick = {
                                applicationType = app
                                spacerText = RoMembraneCatalogData
                                    .defaultFeedSpacerForApplication(app, category)
                                    .toString()
                                if (app == RoMembraneApplicationType.SEAWATER) {
                                    testPsiText = "800"
                                    maxOpPsiText = "1000"
                                    testNaClText = "32000"
                                    maxFeedTdsText = "40000"
                                }
                            },
                            modifier = Modifier.testTag("chip_custom_spec_app_${app.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = gpdText,
                    onValueChange = {
                        gpdText = it
                        validationError = null
                    },
                    label = { Text(stringResource(R.string.ro_custom_field_gpd)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    colors = softFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_custom_spec_gpd")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = testPsiText,
                        onValueChange = { testPsiText = it },
                        label = { Text(stringResource(R.string.ro_custom_field_test_psi)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        colors = softFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxOpPsiText,
                        onValueChange = { maxOpPsiText = it },
                        label = { Text(stringResource(R.string.ro_custom_field_max_psi)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        colors = softFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = testNaClText,
                        onValueChange = { testNaClText = it },
                        label = { Text(stringResource(R.string.ro_custom_field_test_nacl)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        colors = softFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxFeedTdsText,
                        onValueChange = { maxFeedTdsText = it },
                        label = { Text(stringResource(R.string.ro_custom_field_max_tds)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        colors = softFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nomRejectionText,
                        onValueChange = { nomRejectionText = it },
                        label = { Text(stringResource(R.string.ro_custom_field_nom_rej)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        colors = softFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minRejectionText,
                        onValueChange = { minRejectionText = it },
                        label = { Text(stringResource(R.string.ro_custom_field_min_rej)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        colors = softFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = areaText,
                        onValueChange = { areaText = it },
                        label = { Text(stringResource(R.string.ro_custom_field_area)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        colors = softFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = recoveryText,
                        onValueChange = { recoveryText = it },
                        label = { Text(stringResource(R.string.ro_custom_field_recovery)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        colors = softFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = deltaPsiText,
                        onValueChange = { deltaPsiText = it },
                        label = { Text(stringResource(R.string.ro_custom_field_delta_psi)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        colors = softFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = spacerText,
                        onValueChange = { spacerText = it },
                        label = { Text(stringResource(R.string.ro_custom_field_spacer)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        colors = softFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = cipPhRangeText,
                        onValueChange = { cipPhRangeText = it },
                        label = { Text(stringResource(R.string.ro_custom_field_cip_ph)) },
                        singleLine = true,
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        colors = softFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cipMaxTempText,
                        onValueChange = { cipMaxTempText = it },
                        label = { Text(stringResource(R.string.ro_custom_field_cip_temp)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(ToyaRadius.lg),
                        colors = softFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text(stringResource(R.string.ro_custom_field_notes)) },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    colors = softFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Button(
                onClick = {
                    val cleanBrand = brand.trim()
                    val cleanModel = modelCode.trim()
                    val parsedGpd = RoMembraneCalculator.parseDecimalInput(gpdText, allowThousandsDot = true)?.toInt()
                    if (cleanBrand.isEmpty() || cleanModel.isEmpty() || parsedGpd == null || parsedGpd <= 0) {
                        validationError = requiredErrMsg
                        return@Button
                    }
                    val testPsi = testPsiText.trim().toIntOrNull()
                        ?: if (category == RoMembraneCategory.RUMAHAN) 60 else 150
                    val maxOpPsi = maxOpPsiText.trim().toIntOrNull()
                        ?: if (category == RoMembraneCategory.RUMAHAN) 300 else 600
                    val testNaCl = testNaClText.trim().toIntOrNull()
                        ?: if (category == RoMembraneCategory.RUMAHAN) 250 else 1500
                    val maxFeedTds = maxFeedTdsText.trim().toIntOrNull()
                        ?: if (category == RoMembraneCategory.RUMAHAN) 1000 else 2000
                    val nomRej = RoMembraneCalculator.parseDecimalInput(nomRejectionText) ?: 99.0
                    val minRej = RoMembraneCalculator.parseDecimalInput(minRejectionText) ?: (nomRej - 0.5)
                    val area = areaText.trim().toIntOrNull()
                    val rec = recoveryText.trim().toIntOrNull()
                        ?: RoMembraneCatalogData.defaultTestRecoveryForCategory(category, parsedGpd)
                    val deltaPsi = deltaPsiText.trim().toIntOrNull()
                        ?: RoMembraneCatalogData.defaultDeltaPsiForCategory(category)
                    val spacer = spacerText.trim().toIntOrNull()
                        ?: RoMembraneCatalogData.defaultFeedSpacerForApplication(applicationType, category)
                    val maxTemp = cipMaxTempText.trim().toIntOrNull() ?: 45

                    val specId = if (isEditingExistingCustom && initialSpec != null) {
                        initialSpec.id
                    } else {
                        "custom_${UUID.randomUUID().toString().take(8)}"
                    }
                    val spec = RoMembraneInternetSpec(
                        id = specId,
                        brand = cleanBrand,
                        modelCode = cleanModel,
                        category = category,
                        gpdPerUnit = parsedGpd,
                        psiHint = context.getString(R.string.ro_custom_psi_hint_fmt, testPsi),
                        maxFeedTdsPpm = maxFeedTds,
                        maxFeedTdsHint = context.getString(
                            R.string.ro_custom_max_tds_hint_fmt,
                            RoMembraneCalculator.formatDecimalId(maxFeedTds.toDouble(), 0)
                        ),
                        nominalRejectionPercent = nomRej,
                        minRejectionPercent = minRej,
                        testPressurePsi = testPsi,
                        testFeedNaClPpm = testNaCl,
                        activeAreaSqFt = area,
                        cipSafePhRange = cipPhRangeText.trim().ifBlank { "pH 2,0 – 12,0" },
                        cipMaxTempCelsius = maxTemp,
                        maxOperatingPressurePsi = maxOpPsi,
                        notes = notesText.trim(),
                        isFromInternet = false,
                        applicationType = applicationType,
                        testRecoveryPercent = rec,
                        maxRecoveryPercent = maxOf(rec, RoMembraneCatalogData.defaultMaxRecoveryForCategory(category)),
                        maxDeltaPsi = deltaPsi,
                        feedSpacerMil = spacer,
                        dimensionsLabel = RoMembraneCatalogData.defaultDimensionsForCategory(category, cleanModel),
                        isCustomLocal = true
                    )
                    onSaveSpec(spec)
                    onDismiss()
                },
                shape = RoundedCornerShape(ToyaRadius.pill),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_save_custom_spec")
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.ro_custom_btn_save),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
