package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.icons.*
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.RoMembraneCalculator
import java.util.Locale
import kotlinx.coroutines.delay

private class StopwatchTimerHolder {
    var isRunning by mutableStateOf(false)
    var elapsedMillis by mutableLongStateOf(0L)
}

/**
 * Dialog konversi Stopwatch ke LPM dilengkapi Stopwatch Langsung (Mulai / Berhenti / Ulang)
 * dan preset wadah cepat (1 L, 5 L, 19 L Galon).
 *
 * State detak timer (`elapsedMillis`) diisolasi di [StopwatchLiveTimerCard] dan
 * [StopwatchLiveSecondsAndPreview] sehingga pembaruan waktu tidak merekomposisi
 * chip preset volume, kolom volume, judul dialog, ataupun form input utama di belakangnya.
 */
@Composable
fun StopwatchToLpmDialog(
    onDismiss: () -> Unit,
    onApplyLpm: (String) -> Unit
) {
    val timerHolder = remember { StopwatchTimerHolder() }
    var volumeInput by remember { mutableStateOf("19") }
    var manualSecondsInput by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    val toyaColors = MaterialTheme.toyaColors
    val softFieldColors = ToyaFieldDefaults.softOutlinedColors()

    AlertDialog(
        onDismissRequest = {
            timerHolder.isRunning = false
            onDismiss()
        },
        shape = RoundedCornerShape(ToyaRadius.xxl),
        containerColor = toyaColors.sheetSurface,
        icon = {
            ToyaIconBadge(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                size = 46.dp,
                cornerRadius = ToyaRadius.sm
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.ro_calc_stopwatch_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.ro_calc_stopwatch_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Scope 1 Terisolasi: Stopwatch Live & ticker coroutine
                StopwatchLiveTimerCard(
                    timerHolder = timerHolder,
                    onStoppedWithSeconds = { formattedSecs ->
                        manualSecondsInput = formattedSecs
                        showError = false
                    },
                    onReset = {
                        manualSecondsInput = ""
                        showError = false
                    }
                )

                // Kontrol Volume Wadah (tidak membaca elapsedMillis -> bebas rekomposisi saat timer berjalan)
                Text(
                    text = stringResource(R.string.ro_calc_stopwatch_preset_volume),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val quickVols = remember {
                        listOf(
                            "1" to R.string.ro_calc_stopwatch_vol_1,
                            "5" to R.string.ro_calc_stopwatch_vol_5,
                            "19" to R.string.ro_calc_stopwatch_vol_19
                        )
                    }
                    quickVols.forEach { (valStr, labelRes) ->
                        ToyaFilterPill(
                            label = stringResource(labelRes),
                            selected = volumeInput.trim() == valStr,
                            onClick = {
                                volumeInput = valStr
                                showError = false
                            },
                            modifier = Modifier.testTag("chip_stopwatch_vol_$valStr")
                        )
                    }
                }

                OutlinedTextField(
                    value = volumeInput,
                    onValueChange = {
                        volumeInput = it
                        showError = false
                    },
                    label = { Text(stringResource(R.string.ro_calc_stopwatch_volume_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    colors = softFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_stopwatch_volume")
                )

                Text(
                    text = stringResource(R.string.ro_calc_stopwatch_or_manual),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Scope 2 Terisolasi: Input detik & pratinjau LPM yang membaca timer saat aktif
                StopwatchLiveSecondsAndPreview(
                    timerHolder = timerHolder,
                    volumeInput = volumeInput,
                    manualSecondsInput = manualSecondsInput,
                    onManualSecondsChange = {
                        manualSecondsInput = it
                        showError = false
                    }
                )

                if (showError) {
                    Text(
                        text = stringResource(R.string.ro_calc_stopwatch_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedVolume = RoMembraneCalculator.parseDecimalInput(volumeInput)
                    val activeSecondsText = if (timerHolder.isRunning || (manualSecondsInput.isBlank() && timerHolder.elapsedMillis > 0L)) {
                        RoMembraneCalculator.formatPlainDecimalId(timerHolder.elapsedMillis / 1000.0, 1)
                    } else {
                        manualSecondsInput
                    }
                    val parsedSeconds = RoMembraneCalculator.parseDecimalInput(
                        activeSecondsText,
                        allowThousandsDot = true
                    )
                    val computedLpm = if (parsedVolume != null && parsedSeconds != null) {
                        RoMembraneCalculator.calculateFlowLpmFromStopwatch(parsedVolume, parsedSeconds)
                    } else {
                        null
                    }
                    if (computedLpm != null) {
                        timerHolder.isRunning = false
                        onApplyLpm(RoMembraneCalculator.formatPlainDecimalId(computedLpm, 2))
                    } else {
                        showError = true
                    }
                },
                shape = RoundedCornerShape(ToyaRadius.pill),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_stopwatch_apply")
            ) {
                Text(stringResource(R.string.ro_calc_stopwatch_apply))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    timerHolder.isRunning = false
                    onDismiss()
                },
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
        }
    )
}

@Composable
private fun StopwatchLiveTimerCard(
    timerHolder: StopwatchTimerHolder,
    onStoppedWithSeconds: (String) -> Unit,
    onReset: () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    val isRunning = timerHolder.isRunning

    LaunchedEffect(isRunning) {
        if (isRunning) {
            var lastTickMillis = System.currentTimeMillis()
            while (timerHolder.isRunning) {
                delay(100L)
                val now = System.currentTimeMillis()
                timerHolder.elapsedMillis += (now - lastTickMillis).coerceAtLeast(0L)
                lastTickMillis = now
            }
        }
    }

    val elapsedMillis = timerHolder.elapsedMillis
    val minutesPart = (elapsedMillis / 60000L).toInt()
    val secondsPart = ((elapsedMillis % 60000L) / 1000.0)
    val timerDisplay = String.format(Locale.forLanguageTag("id-ID"), "%02d:%04.1f", minutesPart, secondsPart)

    Surface(
        shape = RoundedCornerShape(ToyaRadius.xl),
        color = toyaColors.pastelBlueCard,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.ro_calc_stopwatch_live_title),
                style = MaterialTheme.typography.labelMedium,
                color = toyaColors.onPastelCardMuted
            )
            Text(
                text = timerDisplay,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = ToyaNumericFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        val nextRunning = !timerHolder.isRunning
                        timerHolder.isRunning = nextRunning
                        if (!nextRunning && timerHolder.elapsedMillis > 0L) {
                            onStoppedWithSeconds(
                                RoMembraneCalculator.formatPlainDecimalId(timerHolder.elapsedMillis / 1000.0, 1)
                            )
                        }
                    },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        contentColor = if (isRunning) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_stopwatch_toggle")
                ) {
                    Icon(
                        imageVector = if (isRunning) IconixtoIcons.Linear.Stop else IconixtoIcons.Linear.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (isRunning) R.string.ro_calc_stopwatch_stop else R.string.ro_calc_stopwatch_start
                        ),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                FilledTonalButton(
                    onClick = {
                        timerHolder.isRunning = false
                        timerHolder.elapsedMillis = 0L
                        onReset()
                    },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_stopwatch_reset")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Refresh,
                        contentDescription = stringResource(R.string.ro_calc_stopwatch_reset),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StopwatchLiveSecondsAndPreview(
    timerHolder: StopwatchTimerHolder,
    volumeInput: String,
    manualSecondsInput: String,
    onManualSecondsChange: (String) -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    val softFieldColors = ToyaFieldDefaults.softOutlinedColors()

    val displayedSeconds = if (timerHolder.isRunning) {
        RoMembraneCalculator.formatPlainDecimalId(timerHolder.elapsedMillis / 1000.0, 1)
    } else {
        manualSecondsInput
    }
    val parsedVolume = RoMembraneCalculator.parseDecimalInput(volumeInput)
    val parsedSeconds = RoMembraneCalculator.parseDecimalInput(displayedSeconds, allowThousandsDot = true)
    val computedLpm = if (parsedVolume != null && parsedSeconds != null) {
        RoMembraneCalculator.calculateFlowLpmFromStopwatch(parsedVolume, parsedSeconds)
    } else {
        null
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = displayedSeconds,
            onValueChange = {
                if (!timerHolder.isRunning) {
                    onManualSecondsChange(it)
                }
            },
            label = { Text(stringResource(R.string.ro_calc_stopwatch_seconds_label)) },
            placeholder = { Text(stringResource(R.string.ro_calc_operating_psi_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(ToyaRadius.lg),
            colors = softFieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_stopwatch_seconds")
        )

        if (computedLpm != null) {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = toyaColors.successContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(
                        R.string.ro_calc_stopwatch_preview,
                        RoMembraneCalculator.formatDecimalId(computedLpm, 2)
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = toyaColors.onSuccessContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}
