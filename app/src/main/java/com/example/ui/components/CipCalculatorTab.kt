package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import com.example.ui.icons.*
import androidx.compose.foundation.clickable
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.CipCleaningMode
import com.example.util.CipDosageCalculator
import com.example.util.CipDosageResult
import com.example.util.CipHousingSize
import com.example.util.CipPhCompatibilityStatus
import com.example.util.CipRecommendationPlan
import com.example.util.CipValidationError
import com.example.util.FormatUtils
import com.example.viewmodel.CipCalculatorUiState

/**
 * Panel Kalkulator Takaran Pencucian Membran RO (CIP) untuk sub-tab 1 pada tab Cek Membran.
 * Menggunakan wizard 3 langkah (Housing → Kimia → Resep) pada layar kompak agar formulir ringkas
 * dan terfokus, sementara layar lebar tetap menampilkan 2 kolom berdampingan.
 */
@Composable
fun CipCalculatorTab(
    state: CipCalculatorUiState,
    onSelectMode: (CipCleaningMode) -> Unit,
    onSelectHousing: (CipHousingSize) -> Unit,
    @Suppress("UNUSED_PARAMETER") onUpdateTubeCount: (Int) -> Unit,
    onUpdateWaterVolume: (String) -> Unit,
    onApplySuggestedVolume: () -> Unit,
    onUpdateConcentration: (String) -> Unit,
    onUpdateBiaya: (String) -> Unit,
    onUpdateExtraNote: (String) -> Unit,
    onCalculate: () -> Unit,
    onReset: () -> Unit,
    onSaveToHistory: (namaPerawatan: String, modeShortLabel: String, housingLabel: String, linkToSchedule: Boolean) -> Unit,
    onCopiedRecipe: () -> Unit,
    linkedMembranSchedule: com.example.data.entity.PerawatanItem? = null,
    modifier: Modifier = Modifier
) {
    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    var previousResult by remember { mutableStateOf(state.result) }
    var showSafetyGuide by remember { mutableStateOf(false) }

    // Pindah otomatis ke langkah Resep saat hasil perhitungan baru tersedia
    LaunchedEffect(state.result) {
        if (state.result != null && state.result != previousResult) {
            currentStep = 2
        }
        previousResult = state.result
    }

    // Arahkan otomatis ke langkah yang mengalami galat validasi
    LaunchedEffect(state.volumeError, state.concentrationError) {
        when {
            state.volumeError != null -> currentStep = 0
            state.concentrationError != null -> currentStep = 1
        }
    }

    val wizardSteps = listOf(
        PerawatanWizardStepSpec(
            label = stringResource(R.string.cip_wizard_step_1),
            isCompleted = currentStep > 0 && state.volumeError == null,
            hasError = state.volumeError != null,
            testTag = "step_cip_wizard_0"
        ),
        PerawatanWizardStepSpec(
            label = stringResource(R.string.cip_wizard_step_2),
            isCompleted = state.result != null && state.concentrationError == null,
            hasError = state.concentrationError != null,
            testTag = "step_cip_wizard_1"
        ),
        PerawatanWizardStepSpec(
            label = stringResource(R.string.cip_wizard_step_3),
            isCompleted = state.result != null && currentStep == 2,
            testTag = "step_cip_wizard_2"
        )
    )

    val effectiveMaxTemp = state.result?.maxTemperatureCelsius
        ?: minOf(state.selectedMode.maxTemperatureCelsius, state.activeMembraneMaxTempCelsius)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= ToyaBreakpoint.compactMax

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = ToyaSpacing.pageHorizontal,
                end = ToyaSpacing.pageHorizontal,
                top = ToyaSpacing.sm,
                bottom = ToyaSpacing.listBottom
            ),
            verticalArrangement = Arrangement.spacedBy(ToyaSpacing.md)
        ) {
            item(key = "cip_banner") {
                CipBannerHeaderCard()
            }

            if (state.recommendedFromDiagnosis != null) {
                item(key = "cip_diagnosis_rec") {
                    CipDiagnosisRecommendationBanner(
                        mode = state.recommendedFromDiagnosis,
                        plan = state.cipRecommendationPlan,
                        feedSpacerMil = state.activeMembraneFeedSpacerMil,
                        maxDeltaPsi = state.activeMembraneMaxDeltaPsi
                    )
                }
            }

            if (isWide) {
                item(key = "cip_wide_grid") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.05f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CipVesselStepCard(
                                state = state,
                                onSelectHousing = onSelectHousing,
                                onUpdateWaterVolume = onUpdateWaterVolume,
                                onApplySuggestedVolume = onApplySuggestedVolume
                            )
                            CipChemicalStepCard(
                                state = state,
                                showVesselSummaryChip = false,
                                onChangeVessel = {},
                                onSelectMode = onSelectMode,
                                onUpdateConcentration = onUpdateConcentration,
                                onCalculate = onCalculate,
                                onReset = onReset
                            )
                        }
                        Column(
                            modifier = Modifier.weight(0.95f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            state.result?.let { res ->
                                CipResultAndSaveCard(
                                    result = res,
                                    activeMembraneBrandModel = state.activeMembraneBrandModel,
                                    biayaInput = state.biayaInput,
                                    extraNoteInput = state.extraNoteInput,
                                    isSavedToHistory = state.isSavedToHistory,
                                    linkedMembranSchedule = linkedMembranSchedule,
                                    onUpdateBiaya = onUpdateBiaya,
                                    onUpdateExtraNote = onUpdateExtraNote,
                                    onSaveToHistory = onSaveToHistory,
                                    onCopiedRecipe = onCopiedRecipe
                                )
                            }
                            CipProcessInfographicCard(
                                activeMode = state.selectedMode,
                                effectiveMaxTempCelsius = effectiveMaxTemp
                            )
                            CipSafetyGuideCard(
                                expanded = showSafetyGuide,
                                onToggle = { showSafetyGuide = !showSafetyGuide }
                            )
                        }
                    }
                }
            } else {
                item(key = "cip_wizard_stepper") {
                    PerawatanWizardStepperBar(
                        steps = wizardSteps,
                        currentStep = currentStep,
                        onSelectStep = { currentStep = it }
                    )
                }

                item(key = "cip_wizard_body") {
                    AnimatedContent(
                        targetState = currentStep,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "cip_wizard_step_content"
                    ) { step ->
                        when (step) {
                            0 -> {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    CipVesselStepCard(
                                        state = state,
                                        onSelectHousing = onSelectHousing,
                                        onUpdateWaterVolume = onUpdateWaterVolume,
                                        onApplySuggestedVolume = onApplySuggestedVolume
                                    )
                                    PerawatanWizardNavFooter(
                                        showBack = false,
                                        onBack = {},
                                        nextLabel = stringResource(R.string.cip_wizard_next_to_chemical),
                                        onNext = { currentStep = 1 },
                                        nextTestTag = "btn_cip_wizard_next_chemical"
                                    )
                                }
                            }

                            1 -> {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    CipChemicalStepCard(
                                        state = state,
                                        showVesselSummaryChip = true,
                                        onChangeVessel = { currentStep = 0 },
                                        onSelectMode = onSelectMode,
                                        onUpdateConcentration = onUpdateConcentration,
                                        onCalculate = onCalculate,
                                        onReset = onReset
                                    )
                                    PerawatanWizardNavFooter(
                                        showBack = true,
                                        onBack = { currentStep = 0 },
                                        backTestTag = "btn_cip_wizard_back_vessel"
                                    )
                                }
                            }

                            else -> {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    val result = state.result
                                    if (result != null) {
                                        CipResultAndSaveCard(
                                            result = result,
                                            activeMembraneBrandModel = state.activeMembraneBrandModel,
                                            biayaInput = state.biayaInput,
                                            extraNoteInput = state.extraNoteInput,
                                            isSavedToHistory = state.isSavedToHistory,
                                            linkedMembranSchedule = linkedMembranSchedule,
                                            onUpdateBiaya = onUpdateBiaya,
                                            onUpdateExtraNote = onUpdateExtraNote,
                                            onSaveToHistory = onSaveToHistory,
                                            onCopiedRecipe = onCopiedRecipe
                                        )
                                        CipProcessInfographicCard(
                                            activeMode = state.selectedMode,
                                            effectiveMaxTempCelsius = effectiveMaxTemp
                                        )
                                        CipSafetyGuideCard(
                                            expanded = showSafetyGuide,
                                            onToggle = { showSafetyGuide = !showSafetyGuide }
                                        )
                                        PerawatanWizardNavFooter(
                                            showBack = true,
                                            onBack = { currentStep = 1 },
                                            backTestTag = "btn_cip_wizard_back_chemical"
                                        )
                                    } else {
                                        PerawatanWizardEmptyResultCard(
                                            title = stringResource(R.string.cip_wizard_empty_result_title),
                                            subtitle = stringResource(R.string.cip_wizard_empty_result_subtitle),
                                            ctaLabel = stringResource(R.string.cip_wizard_empty_result_cta),
                                            onCtaClick = { currentStep = 1 },
                                            testTag = "card_cip_wizard_empty_result"
                                        )
                                        CipSafetyGuideCard(
                                            expanded = showSafetyGuide,
                                            onToggle = { showSafetyGuide = !showSafetyGuide }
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
}

@Composable
private fun CipBannerHeaderCard() {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_cip_hero_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pureAzureHeroWaves(MaterialTheme.colorScheme.primary)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ToyaIconBadge(
                containerColor = toyaColors.pastelGreenCard,
                borderColor = toyaColors.success.copy(alpha = 0.25f),
                size = 44.dp,
                cornerRadius = ToyaRadius.sm
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.CleaningServices,
                    contentDescription = null,
                    tint = toyaColors.success,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.cip_calc_banner_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.cip_calc_banner_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CipDiagnosisRecommendationBanner(
    mode: CipCleaningMode,
    plan: CipRecommendationPlan? = null,
    feedSpacerMil: Int? = null,
    maxDeltaPsi: Int = 15
) {
    val toyaColors = MaterialTheme.toyaColors
    val bodyRes = when {
        plan?.isTwoStepRecommended == true -> R.string.cip_calc_diag_rec_two_step
        mode == CipCleaningMode.SPECIALTY_LIQUID -> R.string.cip_calc_diag_rec_specialty
        else -> R.string.cip_calc_diag_rec_citric
    }
    Surface(
        shape = RoundedCornerShape(ToyaRadius.bentoCard),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("banner_cip_diagnosis_rec")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = IconixtoIcons.Linear.AutoFixHigh,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.cip_calc_diag_rec_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = toyaColors.onPastelCard
                )
                Text(
                    text = stringResource(bodyRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = toyaColors.onPastelCardMuted
                )
                if (plan?.isFoulingResistantFlowNote == true && feedSpacerMil != null) {
                    Text(
                        text = stringResource(
                            R.string.cip_calc_diag_rec_fr_note,
                            feedSpacerMil,
                            maxDeltaPsi
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = toyaColors.onPastelCard
                    )
                }
            }
        }
    }
}

@Composable
private fun CipVesselStepCard(
    state: CipCalculatorUiState,
    onSelectHousing: (CipHousingSize) -> Unit,
    onUpdateWaterVolume: (String) -> Unit,
    onApplySuggestedVolume: () -> Unit
) {
    val suggestedLiters = CipDosageCalculator.suggestWaterVolumeLiters(
        state.selectedHousing,
        CipDosageCalculator.MIN_TUBE_COUNT
    )
    val suggestedStr = CipDosageCalculator.formatDecimalId(suggestedLiters, 1)
    val volumeErrorMsg = mapCipValidationError(state.volumeError)

    val toyaColors = MaterialTheme.toyaColors
    val softFieldColors = ToyaFieldDefaults.softOutlinedColors()

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_cip_step_vessel")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.cip_calc_section_vessel_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.cip_calc_section_vessel_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (state.activeMembraneBrandModel.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.pastelBlueCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_cip_membrane_spec")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.cip_calc_membrane_spec_banner_title,
                                state.activeMembraneBrandModel
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = toyaColors.onPastelCard
                        )
                        Text(
                            text = stringResource(
                                R.string.cip_calc_membrane_spec_banner_desc_v2,
                                state.activeMembraneSafePhRange,
                                state.activeMembraneMaxTempCelsius,
                                state.activeMembraneMaxDeltaPsi,
                                state.activeMembraneFeedSpacerMil ?: 28,
                                housingLabel(state.selectedHousing)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = toyaColors.onPastelCardMuted
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.cip_calc_housing_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(CipHousingSize.entries, key = { it.name }, contentType = { "cip_housing_pill" }) { housing ->
                    ToyaFilterPill(
                        label = housingLabel(housing),
                        selected = state.selectedHousing == housing,
                        onClick = { onSelectHousing(housing) },
                        modifier = Modifier.testTag("chip_cip_housing_${housing.name.lowercase()}")
                    )
                }
            }

            Text(
                text = housingDescription(state.selectedHousing),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = state.waterVolumeInput,
                onValueChange = onUpdateWaterVolume,
                label = { Text(stringResource(R.string.cip_calc_water_volume_label)) },
                placeholder = { Text(stringResource(R.string.cip_calc_water_volume_hint)) },
                isError = volumeErrorMsg != null,
                supportingText = {
                    if (volumeErrorMsg != null) {
                        Text(volumeErrorMsg)
                    } else {
                        Text(
                            stringResource(
                                R.string.cip_calc_water_suggested_single,
                                housingLabel(state.selectedHousing),
                                suggestedStr
                            )
                        )
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = softFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_cip_water_volume")
            )

            if (state.isCustomWaterVolume) {
                TextButton(
                    onClick = onApplySuggestedVolume,
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_cip_apply_suggested_volume")
                ) {
                    Text(stringResource(R.string.cip_calc_use_suggested_volume, suggestedStr))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CipChemicalStepCard(
    state: CipCalculatorUiState,
    showVesselSummaryChip: Boolean,
    onChangeVessel: () -> Unit,
    onSelectMode: (CipCleaningMode) -> Unit,
    onUpdateConcentration: (String) -> Unit,
    onCalculate: () -> Unit,
    onReset: () -> Unit
) {
    val concErrorMsg = mapCipValidationError(state.concentrationError, state.selectedMode)
    val toyaColors = MaterialTheme.toyaColors
    val softFieldColors = ToyaFieldDefaults.softOutlinedColors()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (showVesselSummaryChip) {
            val volumeDisplay = state.waterVolumeInput.ifBlank {
                CipDosageCalculator.formatDecimalId(
                    CipDosageCalculator.suggestWaterVolumeLiters(
                        state.selectedHousing,
                        CipDosageCalculator.MIN_TUBE_COUNT
                    ),
                    1
                )
            }
            Surface(
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = toyaColors.pastelBlueCard,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chip_cip_vessel_summary")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.cip_wizard_vessel_summary_chip,
                                housingLabel(state.selectedHousing),
                                volumeDisplay
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = toyaColors.onPastelCard,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = onChangeVessel,
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_cip_change_vessel")
                    ) {
                        Text(
                            text = stringResource(R.string.perawatan_wizard_step_change),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
            color = toyaColors.surfaceContainerLowest,
            border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = ToyaCardDefaults.elevation,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_cip_step_chemical")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.cip_calc_section_chemical_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                CipCleaningMode.entries.forEach { mode ->
                    val phCompat = CipDosageCalculator.evaluateModePhCompatibility(
                        mode = mode,
                        membraneSafePhRange = state.activeMembraneSafePhRange
                    )
                    CipModeCard(
                        mode = mode,
                        selected = state.selectedMode == mode,
                        phCompatibility = phCompat,
                        onClick = { onSelectMode(mode) }
                    )
                }

                val isLiquid = state.selectedMode == CipCleaningMode.SPECIALTY_LIQUID
                val concLabelRes = if (isLiquid) {
                    R.string.cip_calc_concentration_label_liquid
                } else {
                    R.string.cip_calc_concentration_label_solid
                }
                val concExample = CipDosageCalculator.formatDecimalId(state.selectedMode.defaultConcentrationPercent, 2)

                OutlinedTextField(
                    value = state.concentrationInput,
                    onValueChange = onUpdateConcentration,
                    label = { Text(stringResource(concLabelRes)) },
                    placeholder = { Text(stringResource(R.string.cip_calc_concentration_hint, concExample)) },
                    isError = concErrorMsg != null,
                    supportingText = concErrorMsg?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    colors = softFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_cip_concentration")
                )

                Text(
                    text = stringResource(R.string.cip_calc_preset_conc_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CipDosageCalculator.presetConcentrationsForMode(state.selectedMode).forEach { pct ->
                        val pctText = CipDosageCalculator.formatDecimalId(pct, 2)
                        val parsedCurrent = CipDosageCalculator.parseDecimalInput(state.concentrationInput)
                        val isSelected = parsedCurrent != null && kotlin.math.abs(parsedCurrent - pct) < 0.001
                        ToyaFilterPill(
                            label = stringResource(R.string.cip_calc_preset_conc_chip, pctText),
                            selected = isSelected,
                            onClick = { onUpdateConcentration(pctText) },
                            modifier = Modifier.testTag("chip_cip_conc_$pctText")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCalculate,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_calculate_cip")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Calculate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.cip_calc_btn_calculate),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = onReset,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = toyaColors.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_reset_cip")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.RestartAlt,
                            contentDescription = stringResource(R.string.cip_calc_btn_reset),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CipModeCard(
    mode: CipCleaningMode,
    selected: Boolean,
    phCompatibility: CipPhCompatibilityStatus,
    onClick: () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    val (titleRes, subtitleRes, concBadgeRes, phBadgeRes) = when (mode) {
        CipCleaningMode.CITRIC_ACID -> QuadStrings(
            R.string.cip_calc_mode_a_title,
            R.string.cip_calc_mode_a_subtitle,
            R.string.cip_calc_mode_a_badge_conc,
            R.string.cip_calc_mode_a_badge_ph
        )
        CipCleaningMode.CAUSTIC_SODA_NAOH -> QuadStrings(
            R.string.cip_calc_mode_b_title,
            R.string.cip_calc_mode_b_subtitle,
            R.string.cip_calc_mode_b_badge_conc,
            R.string.cip_calc_mode_b_badge_ph
        )
        CipCleaningMode.SPECIALTY_LIQUID -> QuadStrings(
            R.string.cip_calc_mode_c_title,
            R.string.cip_calc_mode_c_subtitle,
            R.string.cip_calc_mode_c_badge_conc,
            R.string.cip_calc_mode_c_badge_ph
        )
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(ToyaRadius.DEFAULT),
        color = if (selected) toyaColors.pastelBlueCard else toyaColors.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_cip_mode_${mode.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) toyaColors.onPastelCard else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(subtitleRes),
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) toyaColors.onPastelCardMuted else MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = if (selected) toyaColors.surfaceContainerLowest else toyaColors.surfaceContainerHigh
                ) {
                    Text(
                        text = stringResource(concBadgeRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = if (selected) toyaColors.surfaceContainerLowest else toyaColors.surfaceContainerHigh
                ) {
                    Text(
                        text = stringResource(phBadgeRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                val (compatLabelRes, compatBg, compatFg) = when (phCompatibility) {
                    CipPhCompatibilityStatus.COMPATIBLE -> Triple(
                        R.string.cip_calc_ph_badge_compatible,
                        toyaColors.successContainer,
                        toyaColors.onSuccessContainer
                    )
                    CipPhCompatibilityStatus.RISK_EXCEEDS_PH -> Triple(
                        R.string.cip_calc_ph_badge_risk,
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.onErrorContainer
                    )
                    CipPhCompatibilityStatus.SPECIALTY_NEUTRAL -> Triple(
                        R.string.cip_calc_mode_c_badge_ph,
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = compatBg,
                    modifier = Modifier.testTag("badge_cip_mode_ph_${mode.name.lowercase()}")
                ) {
                    Text(
                        text = stringResource(compatLabelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = compatFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CipResultAndSaveCard(
    result: CipDosageResult,
    activeMembraneBrandModel: String,
    biayaInput: String,
    extraNoteInput: String,
    isSavedToHistory: Boolean,
    linkedMembranSchedule: com.example.data.entity.PerawatanItem?,
    onUpdateBiaya: (String) -> Unit,
    onUpdateExtraNote: (String) -> Unit,
    onSaveToHistory: (namaPerawatan: String, modeShortLabel: String, housingLabel: String, linkToSchedule: Boolean) -> Unit,
    onCopiedRecipe: () -> Unit
) {
    var linkToSchedule by remember(linkedMembranSchedule?.syncId, isSavedToHistory) {
        mutableStateOf(linkedMembranSchedule != null)
    }
    val context = LocalContext.current
    val toyaColors = MaterialTheme.toyaColors
    val accentColor = if (result.isOutsideRecommendedRange) toyaColors.warning else MaterialTheme.colorScheme.primary

    val modeShort = modeShortLabel(result.mode)
    val housingText = housingLabel(result.housingSize)
    val logName = stringResource(R.string.cip_calc_log_name)

    val dosageStr = CipDosageCalculator.formatDecimalId(result.dosageAmount, 1)
    val unitStr = if (result.mode == CipCleaningMode.SPECIALTY_LIQUID) {
        stringResource(R.string.cip_calc_result_unit_ml)
    } else {
        stringResource(R.string.cip_calc_result_unit_gram)
    }
    val perLiterStr = CipDosageCalculator.formatDecimalId(result.dosagePerLiter, 1)
    val waterStr = CipDosageCalculator.formatDecimalId(result.waterVolumeLiters, 1)

    val softFieldColors = ToyaFieldDefaults.softOutlinedColors()

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_cip_dosage_result")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.cip_calc_result_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = if (result.isOutsideRecommendedRange) toyaColors.warningContainer else toyaColors.pastelBlueCard,
                border = BorderStroke(
                    1.dp,
                    if (result.isOutsideRecommendedRange) toyaColors.warning.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "$dosageStr $unitStr",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (result.isOutsideRecommendedRange) accentColor else MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = stringResource(R.string.cip_calc_result_per_liter, perLiterStr, unitStr, waterStr),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (result.isOutsideRecommendedRange) toyaColors.onWarningContainer else toyaColors.onPastelCard
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.cip_calc_result_target_ph, result.targetPhRange),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    color = toyaColors.surfaceContainerLow
                ) {
                    Text(
                        text = stringResource(R.string.cip_calc_result_max_temp, result.maxTemperatureCelsius),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.chip),
                    color = toyaColors.pastelBlueCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = stringResource(
                            R.string.cip_calc_result_rec_flow_v2,
                            result.recommendedFlowRange,
                            result.membraneMaxDeltaPsi
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = toyaColors.onPastelCard,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = stringResource(
                    R.string.cip_calc_result_vessel_summary,
                    result.tubeCount,
                    housingText,
                    waterStr
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val practicalText = when (result.mode) {
                CipCleaningMode.CITRIC_ACID -> stringResource(
                    R.string.cip_calc_result_practical_citric,
                    CipDosageCalculator.formatDecimalId(result.dosageAmount / 10.0, 1)
                )
                CipCleaningMode.CAUSTIC_SODA_NAOH -> stringResource(R.string.cip_calc_result_practical_naoh)
                CipCleaningMode.SPECIALTY_LIQUID -> stringResource(
                    R.string.cip_calc_result_practical_liquid,
                    dosageStr,
                    waterStr
                )
            }
            Surface(
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = toyaColors.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = practicalText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }

            if (result.isPhRiskForMembrane && result.membraneSafePhRange != null) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("warning_cip_ph_risk")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.cip_calc_warning_ph_risk,
                                result.targetPhRange,
                                result.membraneSafePhRange
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            if (result.isTempCappedByHighPh) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.warningContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("warning_cip_high_ph_temp")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.WarningAmber,
                            contentDescription = null,
                            tint = toyaColors.warning,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.cip_calc_warning_high_ph_temp_cap,
                                result.membraneMaxTempCelsius ?: 45,
                                result.maxTemperatureCelsius
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = toyaColors.onWarningContainer
                        )
                    }
                }
            }

            if (result.isHouseholdReplacementRecommended) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.pastelBlueCard,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_cip_household_replace")
                ) {
                    Text(
                        text = stringResource(R.string.cip_calc_warning_household_replace),
                        style = MaterialTheme.typography.bodySmall,
                        color = toyaColors.onPastelCard,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (result.isOutsideRecommendedRange) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = toyaColors.warningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.WarningAmber,
                            contentDescription = null,
                            tint = toyaColors.warning,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.cip_calc_warning_outside_recommended,
                                CipDosageCalculator.formatDecimalId(result.concentrationPercent, 2),
                                CipDosageCalculator.formatDecimalId(result.mode.recommendedMinPercent, 2),
                                CipDosageCalculator.formatDecimalId(result.mode.recommendedMaxPercent, 2)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = toyaColors.onWarningContainer
                        )
                    }
                }
            }

            val biayaNominal = biayaInput.toLongOrNull()?.toDouble() ?: 0.0
            OutlinedTextField(
                value = biayaInput,
                onValueChange = onUpdateBiaya,
                label = { Text(stringResource(R.string.cip_calc_cost_label)) },
                placeholder = { Text(stringResource(R.string.cip_calc_cost_hint)) },
                supportingText = {
                    Text(
                        if (biayaNominal > 0.0) {
                            stringResource(
                                R.string.cip_calc_cost_support_preview,
                                FormatUtils.formatRupiah(biayaNominal)
                            )
                        } else {
                            stringResource(R.string.cip_calc_cost_support_empty)
                        }
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = softFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_cip_biaya")
            )

            OutlinedTextField(
                value = extraNoteInput,
                onValueChange = onUpdateExtraNote,
                label = { Text(stringResource(R.string.cip_calc_extra_note_label)) },
                placeholder = { Text(stringResource(R.string.cip_calc_extra_note_hint)) },
                supportingText = { Text(stringResource(R.string.cip_calc_extra_note_support)) },
                maxLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = softFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_cip_extra_note")
            )

            if (linkedMembranSchedule != null && !isSavedToHistory) {
                val previewNextDue = remember(linkedMembranSchedule.intervalHari) {
                    com.example.util.PerawatanScheduler.calculateNextDueDateMillis(
                        completionDateMillis = System.currentTimeMillis(),
                        intervalHari = linkedMembranSchedule.intervalHari
                    )
                }
                Surface(
                    onClick = { linkToSchedule = !linkToSchedule },
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    color = if (linkToSchedule) toyaColors.pastelGreenCard else toyaColors.sheetSurface,
                    border = BorderStroke(
                        1.dp,
                        if (linkToSchedule) toyaColors.success.copy(alpha = 0.40f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("toggle_link_cip_to_membran_schedule")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = linkToSchedule,
                            onCheckedChange = { linkToSchedule = it }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    R.string.perawatan_link_cip_schedule_title,
                                    linkedMembranSchedule.nama
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(
                                    R.string.perawatan_link_cip_schedule_preview,
                                    linkedMembranSchedule.nama,
                                    FormatUtils.formatDateUi(previewNextDue)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { onSaveToHistory(logName, modeShort, housingText, linkToSchedule) },
                    enabled = !isSavedToHistory,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_save_cip_history")
                ) {
                    Icon(
                        imageVector = if (isSavedToHistory) IconixtoIcons.Linear.BookmarkAdded else IconixtoIcons.Linear.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (isSavedToHistory) R.string.ro_calc_btn_saved_history else R.string.cip_calc_btn_save_history
                        ),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                FilledTonalButton(
                    onClick = {
                        val recipeText = CipDosageCalculator.buildHistoryNote(
                            result = result,
                            modeShortLabel = modeShort,
                            housingLabel = housingText,
                            extraNote = extraNoteInput,
                            membraneBrandModel = activeMembraneBrandModel
                        )
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText(logName, recipeText))
                        onCopiedRecipe()
                    },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_copy_cip_recipe")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.cip_calc_btn_copy_recipe),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun mapCipValidationError(
    error: CipValidationError?,
    mode: CipCleaningMode = CipCleaningMode.CITRIC_ACID
): String? {
    return when (error) {
        null -> null
        CipValidationError.VOLUME_REQUIRED -> stringResource(R.string.cip_calc_err_volume_required)
        CipValidationError.VOLUME_MUST_BE_POSITIVE -> stringResource(R.string.cip_calc_err_volume_positive)
        CipValidationError.VOLUME_CANNOT_BE_NEGATIVE -> stringResource(R.string.cip_calc_err_volume_negative)
        CipValidationError.VOLUME_INVALID_NUMBER -> stringResource(R.string.cip_calc_err_volume_invalid)
        CipValidationError.VOLUME_EXCEEDS_MAX_LIMIT -> stringResource(
            R.string.cip_calc_err_volume_exceeds,
            CipDosageCalculator.formatDecimalId(CipDosageCalculator.MAX_WATER_VOLUME_LITERS, 0)
        )
        CipValidationError.CONCENTRATION_REQUIRED -> stringResource(R.string.cip_calc_err_conc_required)
        CipValidationError.CONCENTRATION_MUST_BE_POSITIVE -> stringResource(R.string.cip_calc_err_conc_positive)
        CipValidationError.CONCENTRATION_CANNOT_BE_NEGATIVE -> stringResource(R.string.cip_calc_err_conc_negative)
        CipValidationError.CONCENTRATION_INVALID_NUMBER -> stringResource(R.string.cip_calc_err_conc_invalid)
        CipValidationError.NAOH_EXCEEDS_MAX_SAFE_LIMIT -> stringResource(R.string.cip_calc_err_naoh_exceeds)
        CipValidationError.CONCENTRATION_EXCEEDS_MAX_LIMIT -> stringResource(
            R.string.cip_calc_err_conc_exceeds,
            CipDosageCalculator.formatDecimalId(mode.maxAllowedPercent, 1)
        )
    }
}

@Composable
private fun housingLabel(housing: CipHousingSize): String {
    return when (housing) {
        CipHousingSize.HOUSING_4040 -> stringResource(R.string.cip_calc_housing_4040)
        CipHousingSize.HOUSING_4021 -> stringResource(R.string.cip_calc_housing_4021)
        CipHousingSize.HOUSING_8040 -> stringResource(R.string.cip_calc_housing_8040)
        CipHousingSize.HOUSING_HOUSEHOLD -> stringResource(R.string.cip_calc_housing_household)
    }
}

@Composable
private fun housingDescription(housing: CipHousingSize): String {
    return when (housing) {
        CipHousingSize.HOUSING_4040 -> stringResource(R.string.cip_calc_housing_4040_desc)
        CipHousingSize.HOUSING_4021 -> stringResource(R.string.cip_calc_housing_4021_desc)
        CipHousingSize.HOUSING_8040 -> stringResource(R.string.cip_calc_housing_8040_desc)
        CipHousingSize.HOUSING_HOUSEHOLD -> stringResource(R.string.cip_calc_housing_household_desc)
    }
}

@Composable
private fun modeShortLabel(mode: CipCleaningMode): String {
    return when (mode) {
        CipCleaningMode.CITRIC_ACID -> stringResource(R.string.cip_calc_mode_a_short)
        CipCleaningMode.CAUSTIC_SODA_NAOH -> stringResource(R.string.cip_calc_mode_b_short)
        CipCleaningMode.SPECIALTY_LIQUID -> stringResource(R.string.cip_calc_mode_c_short)
    }
}

private data class QuadStrings(
    val titleRes: Int,
    val subtitleRes: Int,
    val concBadgeRes: Int,
    val phBadgeRes: Int
)
