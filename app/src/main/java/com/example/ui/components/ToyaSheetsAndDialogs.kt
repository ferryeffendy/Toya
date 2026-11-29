package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import java.util.Calendar
import java.util.TimeZone
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.icons.Close
import com.example.ui.icons.IconixtoIcons
import androidx.compose.ui.draw.clip
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Returns true whenever the soft keyboard (IME) is currently visible.
 */
@Composable
fun rememberIsImeVisible(): Boolean {
    val density = LocalDensity.current
    return WindowInsets.ime.getBottom(density) > 0
}

/**
 * Automatically scrolls the focused text field cleanly above the soft keyboard.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.bringIntoViewOnFocus(): Modifier = composed {
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    this
        .bringIntoViewRequester(requester)
        .onFocusEvent { focusState ->
            if (focusState.isFocused) {
                scope.launch {
                    delay(180L)
                    requester.bringIntoView()
                }
            }
        }
}

/**
 * ModalBottomSheet formulir TOYA bergaya Soft UI:
 * - Sudut atas membulat lembut, pegangan kapsul tipis, pemisah hairline halus
 * - Mendukung ketinggian IME (navigationBarsPadding + imePadding)
 * - Footer aksi tetap di bawah dengan tombol kapsul dan target sentuh >= 48dp
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToyaFormBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    subtitle: String? = null,
    headerIcon: ImageVector? = null,
    headerAccent: Color = MaterialTheme.colorScheme.primary,
    dismissLabel: String = stringResource(R.string.action_cancel),
    confirmEnabled: Boolean = true,
    confirmContainerColor: Color = MaterialTheme.colorScheme.primary,
    confirmContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    confirmTestTag: String? = null,
    headerContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    headerIconContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = ToyaBreakpoint.sheetMaxWidth,
        shape = RoundedCornerShape(
            topStart = ToyaRadius.sheetTop,
            topEnd = ToyaRadius.sheetTop
        ),
        containerColor = MaterialTheme.toyaColors.sheetSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .background(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.90f),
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
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (headerIconContent != null || headerIcon != null) {
                        ToyaIconBadge(
                            containerColor = headerAccent.copy(alpha = 0.12f),
                            borderColor = headerAccent.copy(alpha = 0.25f),
                            size = 42.dp,
                            cornerRadius = 11.dp
                        ) {
                            if (headerIconContent != null) {
                                headerIconContent()
                            } else if (headerIcon != null) {
                                Icon(
                                    imageVector = headerIcon,
                                    contentDescription = null,
                                    tint = headerAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                ToyaTopBarIconButton(
                    icon = IconixtoIcons.Linear.Close,
                    contentDescription = stringResource(R.string.action_close),
                    onClick = onDismiss,
                    containerColor = MaterialTheme.toyaColors.surfaceContainerLow,
                    borderColor = MaterialTheme.colorScheme.outlineVariant
                )
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val actionShape = RoundedCornerShape(ToyaRadius.pill)
                val toyaColors = MaterialTheme.toyaColors
                val useOceanGradient = confirmContainerColor == MaterialTheme.colorScheme.primary
                val confirmGradientBrush = remember(
                    toyaColors.oceanHeroStart,
                    toyaColors.oceanHeroEnd,
                    confirmEnabled
                ) {
                    if (confirmEnabled) {
                        Brush.horizontalGradient(
                            colors = listOf(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd)
                        )
                    } else {
                        Brush.horizontalGradient(
                            colors = listOf(
                                toyaColors.oceanHeroStart.copy(alpha = 0.38f),
                                toyaColors.oceanHeroEnd.copy(alpha = 0.38f)
                            )
                        )
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    shape = actionShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                ) {
                    Text(
                        text = dismissLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val confirmModifier = Modifier
                    .weight(1.35f)
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(actionShape)
                    .then(if (useOceanGradient) Modifier.background(confirmGradientBrush) else Modifier)
                    .let { if (confirmTestTag != null) it.testTag(confirmTestTag) else it }
                Button(
                    onClick = onConfirm,
                    enabled = confirmEnabled,
                    shape = actionShape,
                    colors = if (useOceanGradient) {
                        ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            contentColor = toyaColors.onHero,
                            disabledContentColor = toyaColors.onHero.copy(alpha = 0.72f)
                        )
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = confirmContainerColor,
                            contentColor = confirmContentColor
                        )
                    },
                    elevation = if (useOceanGradient) {
                        ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp)
                    } else {
                        ButtonDefaults.buttonElevation()
                    },
                    modifier = confirmModifier
                ) {
                    Text(
                        text = confirmLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Dialog konfirmasi terstandar TOYA bergaya Light Frosted Minimalist:
 * permukaan kaca buram putih bersih (#F7FFFFFF), sudut 16dp, tombol utama solid biru tua / merah, dan tombol batal garis tepi netral.
 */
@Composable
fun ToyaConfirmDialog(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    dismissLabel: String = stringResource(R.string.action_cancel),
    isDestructive: Boolean = false,
    confirmEnabled: Boolean = true,
    icon: ImageVector? = null,
    confirmTestTag: String? = null,
    dismissTestTag: String? = null,
    bodyContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    val accentColor = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val confirmContentColor = if (isDestructive) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary

    val dialogActionShape = RoundedCornerShape(ToyaRadius.pill)
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ToyaRadius.xxl),
        containerColor = MaterialTheme.toyaColors.sheetSurface,
        icon = icon?.let { vec ->
            {
                ToyaIconBadge(
                    containerColor = accentColor.copy(alpha = 0.10f),
                    borderColor = accentColor.copy(alpha = 0.25f),
                    size = 46.dp,
                    cornerRadius = 12.dp
                ) {
                    Icon(
                        imageVector = vec,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!message.isNullOrBlank()) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (bodyContent != null) {
                    bodyContent()
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = confirmEnabled,
                shape = dialogActionShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = confirmContentColor
                ),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .let { if (confirmTestTag != null) it.testTag(confirmTestTag) else it }
            ) {
                Text(
                    text = confirmLabel,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = dialogActionShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .let { if (dismissTestTag != null) it.testTag(dismissTestTag) else it }
            ) {
                Text(
                    text = dismissLabel,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        modifier = modifier
    )
}

/**
 * Kanvas konten bersih Soft UI tanpa garis tepi keras.
 */
@Composable
fun FinWiseSheetSurface(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.background,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RectangleShape,
        color = containerColor,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            content()
        }
    }
}

private fun localMillisToUtcMidnight(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH)
        )
    }.timeInMillis
}

private fun utcMidnightToLocalYmd(utcMillis: Long): Triple<Int, Int, Int> {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    return Triple(
        utcCal.get(Calendar.YEAR),
        utcCal.get(Calendar.MONTH),
        utcCal.get(Calendar.DAY_OF_MONTH)
    )
}

/**
 * Dialog pemilih tanggal tunggal Material 3 Compose bergaya Pure Azure & Leaf TOYA.
 * Mengonversi tanggal secara aman antara zona waktu lokal dan UTC midnight milik Material 3 DatePicker.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToyaDatePickerDialog(
    initialDateMillis: Long,
    onDateSelected: (year: Int, month: Int, dayOfMonth: Int) -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.date_picker_single_title)
) {
    val toyaColors = MaterialTheme.toyaColors
    val initialUtc = remember(initialDateMillis) { localMillisToUtcMidnight(initialDateMillis) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtc)
    val pickerColors = DatePickerDefaults.colors(
        containerColor = toyaColors.sheetSurface,
        titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        headlineContentColor = MaterialTheme.colorScheme.onSurface,
        weekdayContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        subheadContentColor = MaterialTheme.colorScheme.onSurface,
        selectedDayContainerColor = MaterialTheme.colorScheme.primary,
        selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
        todayDateBorderColor = MaterialTheme.colorScheme.primary,
        todayContentColor = MaterialTheme.colorScheme.primary,
        dayInSelectionRangeContainerColor = MaterialTheme.colorScheme.primaryContainer,
        dayInSelectionRangeContentColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ToyaRadius.xxl),
        colors = pickerColors,
        confirmButton = {
            Button(
                onClick = {
                    val selectedUtc = datePickerState.selectedDateMillis ?: initialUtc
                    val (y, m, d) = utcMidnightToLocalYmd(selectedUtc)
                    onDateSelected(y, m, d)
                },
                shape = RoundedCornerShape(ToyaRadius.pill),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_confirm_date_picker")
            ) {
                Text(
                    text = stringResource(R.string.action_select),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(ToyaRadius.pill),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_cancel_date_picker")
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    ) {
        DatePicker(
            state = datePickerState,
            colors = pickerColors,
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            }
        )
    }
}

/**
 * Dialog pemilih rentang tanggal Material 3 Compose bergaya Pure Azure & Leaf TOYA.
 * Menggantikan dua DatePickerDialog native beruntun menjadi satu pemilihan rentang yang modern.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToyaDateRangePickerDialog(
    initialStartMillis: Long,
    initialEndMillis: Long,
    onRangeSelected: (startMillis: Long, endMillis: Long) -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.date_picker_range_title)
) {
    val toyaColors = MaterialTheme.toyaColors
    val initialStartUtc = remember(initialStartMillis) { localMillisToUtcMidnight(initialStartMillis) }
    val initialEndUtc = remember(initialEndMillis) { localMillisToUtcMidnight(initialEndMillis) }
    val safeStartUtc = minOf(initialStartUtc, initialEndUtc)
    val safeEndUtc = maxOf(initialStartUtc, initialEndUtc)

    val rangeState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = safeStartUtc,
        initialSelectedEndDateMillis = safeEndUtc
    )
    val pickerColors = DatePickerDefaults.colors(
        containerColor = toyaColors.sheetSurface,
        titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        headlineContentColor = MaterialTheme.colorScheme.onSurface,
        weekdayContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        subheadContentColor = MaterialTheme.colorScheme.onSurface,
        selectedDayContainerColor = MaterialTheme.colorScheme.primary,
        selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
        todayDateBorderColor = MaterialTheme.colorScheme.primary,
        todayContentColor = MaterialTheme.colorScheme.primary,
        dayInSelectionRangeContainerColor = MaterialTheme.colorScheme.primaryContainer,
        dayInSelectionRangeContentColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ToyaRadius.xxl),
        colors = pickerColors,
        confirmButton = {
            Button(
                onClick = {
                    val rawStartUtc = rangeState.selectedStartDateMillis ?: safeStartUtc
                    val rawEndUtc = rangeState.selectedEndDateMillis ?: rawStartUtc
                    val minUtc = minOf(rawStartUtc, rawEndUtc)
                    val maxUtc = maxOf(rawStartUtc, rawEndUtc)
                    val (sy, sm, sd) = utcMidnightToLocalYmd(minUtc)
                    val (ey, em, ed) = utcMidnightToLocalYmd(maxUtc)
                    val startLocal = Calendar.getInstance().apply {
                        set(sy, sm, sd, 0, 0, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    val endLocal = Calendar.getInstance().apply {
                        set(ey, em, ed, 23, 59, 59)
                        set(Calendar.MILLISECOND, 999)
                    }.timeInMillis
                    onRangeSelected(startLocal, endLocal)
                },
                enabled = rangeState.selectedStartDateMillis != null,
                shape = RoundedCornerShape(ToyaRadius.pill),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_confirm_date_range_picker")
            ) {
                Text(
                    text = stringResource(R.string.action_select),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(ToyaRadius.pill),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_cancel_date_range_picker")
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    ) {
        DateRangePicker(
            state = rangeState,
            colors = pickerColors,
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            },
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
