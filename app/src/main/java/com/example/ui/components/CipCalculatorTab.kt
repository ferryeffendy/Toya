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


