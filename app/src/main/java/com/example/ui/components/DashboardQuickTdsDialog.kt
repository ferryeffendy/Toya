package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.WaterDrop
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaOperationalTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.PerawatanAnalyticsEngine
import com.example.util.RoMembraneCalculator
import com.example.util.TdsWaterQuality

/**
 * Dialog Input Cepat TDS Air RO langsung dari Beranda (3 detik).
 */
@Composable
fun QuickTdsInputDialog(
    initialTdsBaku: String,
    initialTdsJadi: String,
    onDismiss: () -> Unit,
    onSaveQuickTds: (tdsBaku: String, tdsJadi: String) -> Unit,
    onOpenFullCalculator: () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    val softFieldColors = ToyaFieldDefaults.softOutlinedColors()

    var tdsBaku by remember(initialTdsBaku) { mutableStateOf(initialTdsBaku) }
    var tdsJadi by remember(initialTdsJadi) { mutableStateOf(initialTdsJadi) }

    val parsedBaku = RoMembraneCalculator.parseDecimalInput(tdsBaku, allowThousandsDot = true)
    val parsedJadi = RoMembraneCalculator.parseDecimalInput(tdsJadi, allowThousandsDot = true)

    val isJadiValid = parsedJadi != null && parsedJadi >= 0.0
    val isJadiInvalidInput = tdsJadi.isNotBlank() && !isJadiValid
    val isBakuInvalidInput = tdsBaku.isNotBlank() && (parsedBaku == null || parsedBaku <= 0.0)
    val isBakuConflict = parsedBaku != null && parsedJadi != null && parsedJadi > parsedBaku
    val canSave = isJadiValid && !isBakuConflict && !isBakuInvalidInput

    val jadiErrorText = when {
        isJadiInvalidInput -> stringResource(R.string.dashboard_quick_tds_error_jadi_invalid)
        isBakuConflict -> stringResource(R.string.dashboard_quick_tds_error_jadi_exceeds_baku)
        else -> null
    }
    val bakuErrorText = if (isBakuInvalidInput) {
        stringResource(R.string.dashboard_quick_tds_error_baku_invalid)
    } else null

    val previewQuality = if (parsedJadi != null && parsedJadi >= 0.0) {
        PerawatanAnalyticsEngine.classifyTdsQuality(parsedJadi)
    } else null
    val previewRejection = if (
        parsedJadi != null &&
        parsedBaku != null &&
        parsedBaku > 0.0 &&
        parsedJadi <= parsedBaku
    ) {
        (((parsedBaku - parsedJadi) / parsedBaku) * 100.0).coerceIn(0.0, 100.0)
    } else null

    val fontScale = LocalDensity.current.fontScale

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ToyaRadius.xxl),
        containerColor = toyaColors.sheetSurface,
        icon = {
            ToyaIconBadge(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                size = 46.dp,
                cornerRadius = ToyaRadius.sm
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.WaterDrop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.dashboard_quick_tds_dialog_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackFieldsVertically = maxWidth < 300.dp || fontScale >= 1.15f
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (stackFieldsVertically) {
                        OutlinedTextField(
                            value = tdsJadi,
                            onValueChange = { tdsJadi = it },
                            label = { Text(stringResource(R.string.ro_calc_tds_jadi_label)) },
                            placeholder = { Text(stringResource(R.string.ro_calc_tds_jadi_hint)) },
                            isError = jadiErrorText != null,
                            supportingText = jadiErrorText?.let { err ->
                                { Text(text = err, color = MaterialTheme.colorScheme.error) }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(ToyaRadius.lg),
                            colors = softFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_quick_tds_jadi")
                        )

                        OutlinedTextField(
                            value = tdsBaku,
                            onValueChange = { tdsBaku = it },
                            label = { Text(stringResource(R.string.ro_calc_tds_baku_label)) },
                            placeholder = { Text(stringResource(R.string.ro_calc_tds_baku_hint)) },
                            isError = bakuErrorText != null,
                            supportingText = bakuErrorText?.let { err ->
                                { Text(text = err, color = MaterialTheme.colorScheme.error) }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(ToyaRadius.lg),
                            colors = softFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_quick_tds_baku")
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = tdsJadi,
                                onValueChange = { tdsJadi = it },
                                label = { Text(stringResource(R.string.ro_calc_tds_jadi_label)) },
                                placeholder = { Text(stringResource(R.string.ro_calc_tds_jadi_hint)) },
                                isError = jadiErrorText != null,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(ToyaRadius.lg),
                                colors = softFieldColors,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_quick_tds_jadi")
                            )

                            OutlinedTextField(
                                value = tdsBaku,
                                onValueChange = { tdsBaku = it },
                                label = { Text(stringResource(R.string.ro_calc_tds_baku_label)) },
                                placeholder = { Text(stringResource(R.string.ro_calc_tds_baku_hint)) },
                                isError = bakuErrorText != null,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(ToyaRadius.lg),
                                colors = softFieldColors,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_quick_tds_baku")
                            )
                        }

                        val inlineError = jadiErrorText ?: bakuErrorText
                        if (inlineError != null) {
                            Text(
                                text = inlineError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("quick_tds_validation_error")
                            )
                        }
                    }

                    if (previewQuality != null && !isBakuConflict && !isBakuInvalidInput) {
                        val (previewLabel, previewBg, previewFg) = when (previewQuality) {
                            TdsWaterQuality.MURNI -> Triple(
                                stringResource(R.string.dashboard_water_status_pure),
                                toyaColors.successContainer,
                                toyaColors.onSuccessContainer
                            )
                            TdsWaterQuality.LAYAK -> Triple(
                                stringResource(R.string.dashboard_water_status_normal),
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            TdsWaterQuality.PERLU_CEK -> Triple(
                                stringResource(R.string.dashboard_water_status_check),
                                MaterialTheme.colorScheme.errorContainer,
                                MaterialTheme.colorScheme.onErrorContainer
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.md),
                            color = toyaColors.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_tds_who_preview")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(ToyaRadius.pill),
                                    color = previewBg
                                ) {
                                    Text(
                                        text = previewLabel,
                                        style = ToyaOperationalTypography.statusLabel,
                                        color = previewFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }

                                Text(
                                    text = if (previewRejection != null) {
                                        stringResource(
                                            R.string.dashboard_quick_tds_preview_rejection_fmt,
                                            RoMembraneCalculator.formatDecimalId(previewRejection, 1)
                                        )
                                    } else {
                                        stringResource(R.string.dashboard_tds_bar_who_standard_tag)
                                    },
                                    style = ToyaOperationalTypography.metaLabel,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = onOpenFullCalculator,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_quick_tds_open_full")
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_quick_tds_open_full_calc),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(ToyaRadius.pill),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.heightIn(min = ToyaSize.touchTarget)
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveQuickTds(tdsBaku, tdsJadi) },
                enabled = canSave,
                shape = RoundedCornerShape(ToyaRadius.pill),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_save_quick_tds")
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
