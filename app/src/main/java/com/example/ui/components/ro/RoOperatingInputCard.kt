package com.example.ui.components.ro

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.StopwatchToLpmDialog
import com.example.ui.icons.*
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.RoMembraneCalculator
import com.example.util.RoMembraneInternetSpec
import com.example.util.RoMembraneSpecLookupService
import com.example.util.RoValidationFieldError

/**
 * Kartu input operasional membran RO (Stateless):
 * Menangani pembaruan state per kolom untuk TDS air baku, TDS permeate,
 * kapasitas GPD (beserta banner drift terhadap datasheet), debit permeate (LPM),
 * koreksi tekanan pompa (PSI) & suhu air baku (°C), serta aksi Hitung / Reset.
 *
 * State buka-tutup dan timer stopwatch debit diisolasi di dalam [RoFlowStopwatchLauncher]
 * agar pembaruan waktu per detik tidak memicu rekomposisi kartu input maupun katalog.
 */
@Composable
fun RoOperatingInputCard(
    tdsBakuInput: String,
    tdsJadiInput: String,
    gpdPerUnitInput: String,
    actualFlowLpmInput: String,
    operatingPsiInput: String,
    feedTempCelsiusInput: String,
    activeSpec: RoMembraneInternetSpec?,
    isGpdOverriddenFromSpec: Boolean,
    tdsBakuError: RoValidationFieldError?,
    tdsJadiError: RoValidationFieldError?,
    gpdError: RoValidationFieldError?,
    flowAktualError: RoValidationFieldError?,
    operatingPsiError: RoValidationFieldError?,
    feedTempError: RoValidationFieldError?,
    onTdsBakuChange: (String) -> Unit,
    onTdsJadiChange: (String) -> Unit,
    onGpdChange: (String) -> Unit,
    onResetGpdToSpec: () -> Unit,
    onActualFlowChange: (String) -> Unit,
    onOperatingPsiChange: (String) -> Unit,
    onFeedTempChange: (String) -> Unit,
    onOpenCustomEditorFromDrift: (spec: RoMembraneInternetSpec, parsedGpdInt: Int) -> Unit,
    onCalculate: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showNormalizationInputs by remember {
        mutableStateOf(
            operatingPsiInput.isNotBlank() ||
                feedTempCelsiusInput.isNotBlank() ||
                operatingPsiError != null ||
                feedTempError != null
        )
    }
    if (operatingPsiError != null || feedTempError != null) {
        showNormalizationInputs = true
    }

    val tdsBakuErrorMsg = mapRoFieldError(tdsBakuError)
    val tdsJadiErrorMsg = mapRoFieldError(tdsJadiError)
    val gpdErrorMsg = mapRoFieldError(gpdError)
    val flowErrorMsg = mapRoFieldError(flowAktualError)
    val maxSpecPsi = activeSpec?.maxOperatingPressurePsi ?: 600
    val operatingPsiErrorMsg = mapRoFieldError(
        error = operatingPsiError,
        isTemperatureField = false,
        maxOperatingPsi = maxSpecPsi
    )
    val feedTempErrorMsg = mapRoFieldError(feedTempError, isTemperatureField = true)

    val toyaColors = MaterialTheme.toyaColors
    val softFieldColors = ToyaFieldDefaults.softOutlinedColors()

    Surface(
        shape = RoundedCornerShape(ToyaRadius.bentoCard),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_ro_operating_input")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Bagian 1: TDS Air Baku & TDS Permeate (Air Jadi)
            Text(
                text = stringResource(R.string.ro_calc_section_tds_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = tdsBakuInput,
                    onValueChange = onTdsBakuChange,
                    label = { Text(stringResource(R.string.ro_calc_tds_baku_label)) },
                    placeholder = { Text(stringResource(R.string.ro_calc_tds_baku_hint)) },
                    isError = tdsBakuErrorMsg != null,
                    supportingText = tdsBakuErrorMsg?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    colors = softFieldColors,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_ro_tds_baku")
                )

                OutlinedTextField(
                    value = tdsJadiInput,
                    onValueChange = onTdsJadiChange,
                    label = { Text(stringResource(R.string.ro_calc_tds_jadi_label)) },
                    placeholder = { Text(stringResource(R.string.ro_calc_tds_jadi_hint)) },
                    isError = tdsJadiErrorMsg != null,
                    supportingText = tdsJadiErrorMsg?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    colors = softFieldColors,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_ro_tds_jadi")
                )
            }

            // Bagian 2: Kapasitas GPD & Debit Permeate Aktual (LPM)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.ro_calc_section_flow_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.ro_calc_section_flow_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = gpdPerUnitInput,
                onValueChange = onGpdChange,
                label = { Text(stringResource(R.string.ro_calc_gpd_label)) },
                placeholder = { Text(stringResource(R.string.ro_calc_gpd_hint)) },
                isError = gpdErrorMsg != null,
                supportingText = {
                    val parsedGpd = RoMembraneCalculator.parseDecimalInput(
                        gpdPerUnitInput,
                        allowThousandsDot = true
                    )
                    if (gpdErrorMsg != null) {
                        Text(gpdErrorMsg)
                    } else if (parsedGpd != null && parsedGpd > 0.0) {
                        val lpm = RoMembraneCalculator.convertGpdToLpm(parsedGpd)
                        val fillDuration = RoMembraneSpecLookupService.format19LFillDuration(parsedGpd) ?: "-"
                        Text(
                            stringResource(
                                R.string.ro_calc_gpd_single_preview,
                                RoMembraneCalculator.formatDecimalId(parsedGpd, 0),
                                RoMembraneCalculator.formatDecimalId(lpm, 2),
                                fillDuration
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
                    .testTag("input_ro_gpd")
            )

            if (isGpdOverriddenFromSpec && activeSpec != null) {
                val parsedGpdInt = RoMembraneCalculator.parseDecimalInput(
                    gpdPerUnitInput,
                    allowThousandsDot = true
                )?.toInt() ?: activeSpec.gpdPerUnit
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.xl),
                    color = toyaColors.warningContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("banner_ro_gpd_drift")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.ro_calc_gpd_drift_banner,
                                RoMembraneCalculator.formatDecimalId(parsedGpdInt.toDouble(), 0),
                                RoMembraneCalculator.formatDecimalId(activeSpec.gpdPerUnit.toDouble(), 0)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = toyaColors.onWarningContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(
                                onClick = onResetGpdToSpec,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .testTag("btn_ro_gpd_drift_reset")
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.ro_calc_gpd_drift_reset,
                                        RoMembraneCalculator.formatDecimalId(activeSpec.gpdPerUnit.toDouble(), 0)
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            TextButton(
                                onClick = { onOpenCustomEditorFromDrift(activeSpec, parsedGpdInt) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .testTag("btn_ro_gpd_drift_save_custom")
                            ) {
                                Text(
                                    text = stringResource(R.string.ro_calc_gpd_drift_save_custom),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = actualFlowLpmInput,
                onValueChange = onActualFlowChange,
                label = { Text(stringResource(R.string.ro_calc_flow_label)) },
                placeholder = { Text(stringResource(R.string.ro_calc_flow_hint)) },
                isError = flowErrorMsg != null,
                supportingText = flowErrorMsg?.let { msg -> { Text(msg) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = softFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_ro_actual_flow")
            )

            // Scope Stopwatch Terisolasi: buka-tutup dan detak timer tidak memicu rekomposisi input di atas
            RoFlowStopwatchLauncher(onApplyLpm = onActualFlowChange)

            // Panel opsional koreksi Tekanan Pompa (PSI) & Suhu Air Baku (°C)
            Surface(
                shape = RoundedCornerShape(ToyaRadius.xl),
                color = toyaColors.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(RoundedCornerShape(ToyaRadius.xl))
                            .clickable(role = Role.Button) { showNormalizationInputs = !showNormalizationInputs }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("toggle_ro_normalization"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.ro_calc_norm_toggle_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.ro_calc_norm_toggle_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = if (showNormalizationInputs) {
                                IconixtoIcons.Linear.ExpandLess
                            } else {
                                IconixtoIcons.Linear.ExpandMore
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = showNormalizationInputs) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = operatingPsiInput,
                                onValueChange = onOperatingPsiChange,
                                label = { Text(stringResource(R.string.ro_calc_operating_psi_label)) },
                                placeholder = { Text(stringResource(R.string.ro_calc_operating_psi_hint)) },
                                isError = operatingPsiErrorMsg != null,
                                supportingText = operatingPsiErrorMsg?.let { msg -> { Text(msg) } },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(ToyaRadius.lg),
                                colors = softFieldColors,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_ro_operating_psi")
                            )

                            OutlinedTextField(
                                value = feedTempCelsiusInput,
                                onValueChange = onFeedTempChange,
                                label = { Text(stringResource(R.string.ro_calc_feed_temp_label)) },
                                placeholder = { Text(stringResource(R.string.ro_calc_feed_temp_hint)) },
                                isError = feedTempErrorMsg != null,
                                supportingText = feedTempErrorMsg?.let { msg -> { Text(msg) } },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(ToyaRadius.lg),
                                colors = softFieldColors,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_ro_feed_temp")
                            )
                        }
                    }
                }
            }

            // Aksi Utama Hitung & Reset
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
                        .testTag("btn_calculate_ro_health")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Analytics,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.ro_calc_btn_calculate),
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
                        .testTag("btn_reset_ro_calc")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.RestartAlt,
                        contentDescription = stringResource(R.string.ro_calc_btn_reset),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Host terisolasi untuk tombol & dialog stopwatch debit.
 * Menyimpan state `showStopwatchDialog` di scope kecil ini agar interaksi dialog
 * dan detak timer per detik tidak merekomposisi kartu input operasional maupun katalog.
 */
@Composable
private fun RoFlowStopwatchLauncher(
    onApplyLpm: (String) -> Unit
) {
    var showStopwatchDialog by remember { mutableStateOf(false) }

    TextButton(
        onClick = { showStopwatchDialog = true },
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        modifier = Modifier
            .heightIn(min = ToyaSize.touchTarget)
            .testTag("btn_open_stopwatch_lpm")
    ) {
        Icon(
            imageVector = IconixtoIcons.Linear.Timer,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.ro_calc_stopwatch_cta),
            fontWeight = FontWeight.SemiBold
        )
    }

    if (showStopwatchDialog) {
        StopwatchToLpmDialog(
            onDismiss = { showStopwatchDialog = false },
            onApplyLpm = { lpmText ->
                onApplyLpm(lpmText)
                showStopwatchDialog = false
            }
        )
    }
}

@Composable
private fun mapRoFieldError(
    error: RoValidationFieldError?,
    isTemperatureField: Boolean = false,
    maxOperatingPsi: Int = 600
): String? {
    return when (error) {
        null -> null
        RoValidationFieldError.REQUIRED -> stringResource(R.string.ro_calc_err_required)
        RoValidationFieldError.MUST_BE_GREATER_THAN_ZERO -> stringResource(R.string.ro_calc_err_gt_zero)
        RoValidationFieldError.CANNOT_BE_NEGATIVE -> stringResource(R.string.ro_calc_err_negative)
        RoValidationFieldError.INVALID_NUMBER -> stringResource(R.string.ro_calc_err_invalid_number)
        RoValidationFieldError.TDS_JADI_EXCEEDS_BAKU -> stringResource(R.string.ro_calc_err_tds_jadi_exceeds_baku)
        RoValidationFieldError.PAIR_REQUIRED_WITH_FLOW -> stringResource(R.string.ro_calc_err_pair_with_flow)
        RoValidationFieldError.PAIR_REQUIRED_WITH_GPD -> stringResource(R.string.ro_calc_err_pair_with_gpd)
        RoValidationFieldError.OUT_OF_SAFE_RANGE -> if (isTemperatureField) {
            stringResource(R.string.ro_calc_err_out_of_range_temp)
        } else {
            stringResource(R.string.ro_calc_err_out_of_range_psi_dynamic, maxOf(600, maxOperatingPsi))
        }
    }
}
