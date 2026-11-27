package com.example.ui.components

import androidx.compose.foundation.BorderStroke

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.example.ui.icons.*
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.annotation.StringRes
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.entity.Pengeluaran
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.PengeluaranHelper
import com.example.util.PengeluaranThousandsFormatter
import com.example.util.RupiahThousandsVisualTransformation
import java.util.Calendar

private data class RoutineExpenseTemplate(
    val key: String,
    @StringRes val nameRes: Int,
    val category: String,
    val defaultNominal: Double? = null
)

private val ROUTINE_EXPENSE_TEMPLATES = listOf(
    RoutineExpenseTemplate("segel_galon", R.string.pengeluaran_template_segel_galon, "Tisu & Segel Galon", 40_000.0),
    RoutineExpenseTemplate("tisu_galon", R.string.pengeluaran_template_tisu_galon, "Tisu & Segel Galon", 35_000.0),
    RoutineExpenseTemplate("token_listrik", R.string.pengeluaran_template_token_listrik, "Listrik & Air", 100_000.0),
    RoutineExpenseTemplate("bensin_antar", R.string.pengeluaran_template_bensin_antar, "Bensin & Transport", 25_000.0),
    RoutineExpenseTemplate("air_tangki", R.string.pengeluaran_template_air_tangki, "Listrik & Air", 250_000.0),
    RoutineExpenseTemplate("ganti_sedimen", R.string.pengeluaran_template_ganti_sedimen, "Filter & Membran", 45_000.0),
    RoutineExpenseTemplate("konsumsi_staff", R.string.pengeluaran_template_konsumsi_staff, "Operasional", 30_000.0)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PengeluaranFormBottomSheet(
    editingItem: Pengeluaran?,
    onDismiss: () -> Unit,
    onSaveNew: (
        nama: String,
        kategori: String,
        nominal: Double,
        tanggal: Long
    ) -> Unit,
    onSaveEdit: (Pengeluaran) -> Unit
) {
    val context = LocalContext.current
    var namaItem by rememberSaveable(editingItem) { mutableStateOf(editingItem?.nama_item.orEmpty()) }
    var selectedKategori by rememberSaveable(editingItem) {
        val normalized = PengeluaranHelper.normalizeCategory(editingItem?.kategori ?: "Operasional")
        mutableStateOf(normalized)
    }
    var nominalStr by rememberSaveable(editingItem) {
        mutableStateOf(
            if (editingItem != null && editingItem.nominal > 0) {
                editingItem.nominal.toLong().toString()
            } else ""
        )
    }
    var tanggalMillis by rememberSaveable(editingItem) { mutableLongStateOf(editingItem?.tanggal ?: System.currentTimeMillis()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val isEditMode = editingItem != null
    val nominalFocusRequester = remember { FocusRequester() }
    val sheetFocusManager = LocalFocusManager.current
    val thousandsTransformation = remember { RupiahThousandsVisualTransformation() }

    val submitExpense = {
        val trimmed = namaItem.trim()
        val nominal = nominalStr.toDoubleOrNull()
        when {
            trimmed.isBlank() -> errorMessage = context.getString(R.string.pengeluaran_error_name_required)
            nominal == null || nominal <= 0 -> errorMessage = context.getString(R.string.pengeluaran_error_invalid_nominal)
            else -> {
                if (isEditMode && editingItem != null) {
                    onSaveEdit(
                        editingItem.copy(
                            nama_item = trimmed,
                            kategori = selectedKategori,
                            nominal = nominal,
                            tanggal = tanggalMillis,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                } else {
                    onSaveNew(
                        trimmed,
                        selectedKategori,
                        nominal,
                        tanggalMillis
                    )
                }
                onDismiss()
            }
        }
    }

    ToyaFormBottomSheet(
        title = if (isEditMode) stringResource(R.string.pengeluaran_sheet_edit_title) else stringResource(R.string.pengeluaran_sheet_title),
        subtitle = if (isEditMode) stringResource(R.string.pengeluaran_sheet_edit_subtitle) else stringResource(R.string.pengeluaran_sheet_subtitle),
        headerAccent = MaterialTheme.colorScheme.primary,
        headerContentColor = MaterialTheme.colorScheme.primary,
        headerIconContent = {
            if (isEditMode) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                HydroExpenseFlowIcon(
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        confirmLabel = if (isEditMode) stringResource(R.string.pengeluaran_btn_save_changes) else stringResource(R.string.action_save),
        confirmContainerColor = MaterialTheme.colorScheme.primary,
        confirmTestTag = "btn_submit_pengeluaran",
        dismissLabel = stringResource(R.string.pengeluaran_btn_cancel),
        onDismiss = onDismiss,
        onConfirm = { submitExpense() }
    ) {
        // 1. Date Row: DatePicker Button + "Hari Ini" Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = tanggalMillis }
                    DatePickerDialog(
                        context,
                        { _, y, m, d ->
                            val newCal = Calendar.getInstance().apply {
                                timeInMillis = tanggalMillis
                                set(y, m, d)
                            }
                            tanggalMillis = newCal.timeInMillis
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).show()
                },
                shape = RoundedCornerShape(ToyaRadius.pill),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.toyaColors.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_pick_expense_date")
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = FormatUtils.formatDate(tanggalMillis),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }

            FilledTonalButton(
                onClick = { tanggalMillis = System.currentTimeMillis() },
                shape = RoundedCornerShape(ToyaRadius.pill),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.toyaColors.pastelBlueCard,
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                modifier = Modifier
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_expense_date_today")
            ) {
                Text(
                    text = stringResource(R.string.tx_filter_today),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // 2. Quick Routine Depot Templates (1-tap fill)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ToyaSpacing.xs)
        ) {
            Text(
                text = stringResource(R.string.pengeluaran_template_label),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(ROUTINE_EXPENSE_TEMPLATES, key = { it.key }) { template ->
                    val templateName = stringResource(template.nameRes)
                    val isSelectedTemplate = namaItem.equals(templateName, ignoreCase = true)
                    val catColor = resolvePengeluaranCategoryColor(template.category)
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = if (isSelectedTemplate) catColor.copy(alpha = 0.14f) else MaterialTheme.toyaColors.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (isSelectedTemplate) catColor.copy(alpha = 0.42f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(RoundedCornerShape(ToyaRadius.pill))
                            .pressClickEffect(pressedScale = 0.95f) {
                                namaItem = templateName
                                selectedKategori = template.category
                                if (nominalStr.isBlank() && template.defaultNominal != null) {
                                    nominalStr = template.defaultNominal.toLong().toString()
                                }
                                errorMessage = null
                            }
                            .testTag("chip_expense_template_${template.key}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            PengeluaranCategoryIcon(
                                kategori = template.category,
                                namaItem = templateName,
                                tint = if (isSelectedTemplate) catColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = templateName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelectedTemplate) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelectedTemplate) catColor else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 3. Nama Pengeluaran Field
        OutlinedTextField(
            value = namaItem,
            onValueChange = { newText ->
                namaItem = newText
                errorMessage = null
            },
            label = { Text(stringResource(R.string.pengeluaran_name_label)) },
            placeholder = { Text(stringResource(R.string.pengeluaran_name_hint)) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { nominalFocusRequester.requestFocus() }
            ),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewOnFocus()
                .testTag("input_nama_pengeluaran"),
            shape = RoundedCornerShape(ToyaRadius.lg),
            colors = ToyaFieldDefaults.softOutlinedColors()
        )

        // 4. Kategori FlowRow
        Text(
            text = stringResource(R.string.pengeluaran_category_label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            PengeluaranHelper.CANONICAL_CATEGORIES.forEach { kat ->
                val isSelected = selectedKategori.equals(kat, ignoreCase = true)
                val katColor = resolvePengeluaranCategoryColor(kat)
                val katTag = "chip_expense_category_" + kat.lowercase()
                    .replace("&", "")
                    .trim()
                    .replace(Regex("\\s+"), "_")
                ToyaFilterPill(
                    label = localizedExpenseCategoryLabel(kat),
                    selected = isSelected,
                    onClick = {
                        selectedKategori = kat
                        errorMessage = null
                    },
                    selectedContainerColor = katColor.copy(alpha = 0.16f),
                    selectedContentColor = katColor,
                    leadingIconContent = {
                        PengeluaranCategoryIcon(
                            kategori = kat,
                            tint = if (isSelected) katColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    modifier = Modifier.testTag(katTag)
                )
            }
        }

        // 5. Nominal Field with Automatic Thousand-Dot Formatting + Live Rupiah Preview
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            OutlinedTextField(
                value = nominalStr,
                onValueChange = { raw ->
                    nominalStr = PengeluaranThousandsFormatter.sanitizeDigitInput(raw)
                    errorMessage = null
                },
                label = { Text(stringResource(R.string.pengeluaran_nominal_label)) },
                prefix = {
                    Text(
                        text = stringResource(R.string.pengeluaran_nominal_prefix),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                visualTransformation = thousandsTransformation,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.SemiBold
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        sheetFocusManager.clearFocus()
                        submitExpense()
                    }
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(nominalFocusRequester)
                    .bringIntoViewOnFocus()
                    .testTag("input_nominal_pengeluaran"),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = ToyaFieldDefaults.softOutlinedColors()
            )

            val parsedPreviewNominal = nominalStr.toDoubleOrNull()
            if (parsedPreviewNominal != null && parsedPreviewNominal > 0.0) {
                Text(
                    text = stringResource(R.string.pengeluaran_live_preview, FormatUtils.formatRupiah(parsedPreviewNominal)),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = ToyaSpacing.xs, top = 2.dp)
                )
            }
        }

        // 6. Shortcut Nominal Increments (+10rb, +20rb, +50rb, +100rb, +200rb, Reset)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ToyaSpacing.xs)
        ) {
            Text(
                text = stringResource(R.string.pengeluaran_nominal_shortcuts_label),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                val increments = listOf(
                    10_000L to R.string.pengeluaran_chip_plus_10k,
                    20_000L to R.string.pengeluaran_chip_plus_20k,
                    50_000L to R.string.pengeluaran_chip_plus_50k,
                    100_000L to R.string.pengeluaran_chip_plus_100k,
                    200_000L to R.string.pengeluaran_chip_plus_200k
                )
                items(increments, key = { it.first }) { (amount, stringRes) ->
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = MaterialTheme.toyaColors.pastelBlueCard,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(RoundedCornerShape(ToyaRadius.pill))
                            .pressClickEffect(pressedScale = 0.94f) {
                                val current = nominalStr.toLongOrNull() ?: 0L
                                nominalStr = (current + amount).toString()
                                errorMessage = null
                            }
                            .testTag("chip_expense_plus_${amount}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = stringResource(stringRes),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.24f)),
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(RoundedCornerShape(ToyaRadius.pill))
                            .pressClickEffect(pressedScale = 0.94f) {
                                nominalStr = ""
                                errorMessage = null
                            }
                            .testTag("chip_expense_reset_nominal")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.action_reset),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        // 7. Error Message
        if (errorMessage != null) {
            Text(
                text = errorMessage.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = ToyaSpacing.xs)
            )
        }
    }
}
