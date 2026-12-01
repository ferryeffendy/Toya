package com.example.ui.screens

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.PengeluaranCategoryIcon
import com.example.ui.components.ROUTINE_EXPENSE_TEMPLATES
import com.example.ui.components.ToyaIconBadge
import com.example.ui.components.localizedExpenseCategoryLabel
import com.example.ui.components.resolvePengeluaranCategoryColor
import com.example.ui.components.resolvePengeluaranCategoryContainerColor
import com.example.ui.components.resolvePengeluaranCategoryOnContainerColor
import com.example.ui.icons.*
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.PengeluaranHelper
import com.example.util.PengeluaranThousandsFormatter
import com.example.util.RupiahThousandsVisualTransformation

internal enum class PengeluaranDateFilter(@param:StringRes val labelRes: Int) {
    SEMUA(R.string.filter_all),
    HARI_INI(R.string.tx_filter_today),
    MINGGU_INI(R.string.laporan_period_weekly),
    BULAN_INI(R.string.crm_ranking_period_bulan_ini),
    RENTANG(R.string.pengeluaran_filter_custom)
}

@Composable
internal fun PengeluaranQuickAddCard(
    isQuickAddExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onOpenFullForm: () -> Unit,
    quickKategori: String,
    onSelectQuickKategori: (String) -> Unit,
    quickNominalStr: String,
    onQuickNominalChange: (String) -> Unit,
    quickNamaItem: String,
    onQuickNamaItemChange: (String) -> Unit,
    quickErrorMessage: String?,
    thousandsTransformation: RupiahThousandsVisualTransformation,
    onSubmitQuickExpense: () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_quick_add_pengeluaran")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = toyaColors.pastelBlueCard,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                        size = 36.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.pengeluaran_quick_add_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isQuickAddExpanded) {
                            Text(
                                text = stringResource(R.string.pengeluaran_quick_add_collapsed_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(RoundedCornerShape(ToyaRadius.pill))
                            .clickable(role = Role.Button) { onOpenFullForm() }
                            .testTag("btn_pengeluaran_open_full_form"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = toyaColors.pastelBlueCard,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.pengeluaran_quick_add_full_form_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleExpanded,
                        modifier = Modifier
                            .size(ToyaSize.touchTarget)
                            .testTag("btn_toggle_quick_add_pengeluaran")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(toyaColors.pastelBlueCard),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isQuickAddExpanded) {
                                    IconixtoIcons.Linear.KeyboardArrowUp
                                } else {
                                    IconixtoIcons.Linear.KeyboardArrowDown
                                },
                                contentDescription = stringResource(
                                    if (isQuickAddExpanded) {
                                        R.string.pengeluaran_quick_add_collapse_cd
                                    } else {
                                        R.string.pengeluaran_quick_add_expand_cd
                                    }
                                ),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isQuickAddExpanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    )

                    // Category selector pills (including Tutup Galon)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(PengeluaranHelper.CANONICAL_CATEGORIES, key = { it }) { kat ->
                            val isSelected = quickKategori.equals(kat, ignoreCase = true)
                            val katColor = resolvePengeluaranCategoryColor(kat)
                            val katContainer = resolvePengeluaranCategoryContainerColor(kat)
                            val katOnContainer = resolvePengeluaranCategoryOnContainerColor(kat)
                            Box(
                                modifier = Modifier
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .clip(RoundedCornerShape(ToyaRadius.pill))
                                    .semantics {
                                        selected = isSelected
                                    }
                                    .clickable(role = Role.RadioButton) {
                                        onSelectQuickKategori(kat)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(ToyaRadius.pill),
                                    color = if (isSelected) {
                                        katContainer
                                    } else {
                                        toyaColors.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) {
                                            katColor.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    modifier = Modifier.heightIn(min = 34.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        PengeluaranCategoryIcon(
                                            kategori = kat,
                                            tint = if (isSelected) katOnContainer else katColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = localizedExpenseCategoryLabel(kat),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) katOnContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Primary Nominal + Save CTA + Optional Note (immediately visible above the fold)
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val stackQuickInputs = maxWidth < 360.dp || LocalDensity.current.fontScale >= 1.15f
                        val nominalField: @Composable (Modifier) -> Unit = { fieldMod ->
                            OutlinedTextField(
                                value = quickNominalStr,
                                onValueChange = { raw ->
                                    onQuickNominalChange(PengeluaranThousandsFormatter.sanitizeDigitInput(raw))
                                },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.pengeluaran_quick_add_nominal_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                visualTransformation = thousandsTransformation,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Next
                                ),
                                shape = RoundedCornerShape(ToyaRadius.md),
                                colors = ToyaFieldDefaults.softOutlinedColors(
                                    focusedContainerColor = toyaColors.surfaceContainerLowest,
                                    unfocusedContainerColor = toyaColors.surfaceContainerLow,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = fieldMod.testTag("input_quick_nominal_pengeluaran")
                            )
                        }
                        val noteField: @Composable (Modifier) -> Unit = { fieldMod ->
                            OutlinedTextField(
                                value = quickNamaItem,
                                onValueChange = onQuickNamaItemChange,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.pengeluaran_quick_add_note_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { onSubmitQuickExpense() }
                                ),
                                shape = RoundedCornerShape(ToyaRadius.md),
                                colors = ToyaFieldDefaults.softOutlinedColors(
                                    focusedContainerColor = toyaColors.surfaceContainerLowest,
                                    unfocusedContainerColor = toyaColors.surfaceContainerLow,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = fieldMod.testTag("input_quick_note_pengeluaran")
                            )
                        }
                        val saveButton: @Composable () -> Unit = {
                            Button(
                                onClick = onSubmitQuickExpense,
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .testTag("btn_quick_save_pengeluaran")
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Check,
                                    contentDescription = stringResource(R.string.action_save),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (stackQuickInputs) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    nominalField(Modifier.weight(1f))
                                    saveButton()
                                }
                                noteField(Modifier.fillMaxWidth())
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                nominalField(Modifier.weight(0.95f))
                                noteField(Modifier.weight(1.1f))
                                saveButton()
                            }
                        }
                    }

                    // 1-Tap Depot Quick Presets (Tutup Galon, Segel, Tisu, Token Listrik, Bensin)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.pengeluaran_quick_presets_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(ROUTINE_EXPENSE_TEMPLATES.take(5), key = { it.key }) { preset ->
                                val presetName = stringResource(preset.nameRes)
                                val isActive = quickNamaItem.equals(presetName, ignoreCase = true)
                                val catColor = resolvePengeluaranCategoryColor(preset.category)
                                val catContainer = resolvePengeluaranCategoryContainerColor(preset.category)
                                val catOnContainer = resolvePengeluaranCategoryOnContainerColor(preset.category)
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = ToyaSize.touchTarget)
                                        .clip(RoundedCornerShape(ToyaRadius.pill))
                                        .pressClickEffect(pressedScale = 0.95f) {
                                            onSelectQuickKategori(preset.category)
                                            onQuickNamaItemChange(presetName)
                                            if (quickNominalStr.isBlank() && preset.defaultNominal != null) {
                                                onQuickNominalChange(preset.defaultNominal.toLong().toString())
                                            }
                                        }
                                        .testTag("btn_quick_preset_${preset.key}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(ToyaRadius.pill),
                                        color = if (isActive) catContainer else toyaColors.surfaceContainerLow,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isActive) catColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.heightIn(min = 34.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            PengeluaranCategoryIcon(
                                                kategori = preset.category,
                                                namaItem = presetName,
                                                tint = if (isActive) catOnContainer else catColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = presetName,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isActive) catOnContainer else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Quick nominal increment pills
                    val quickIncrements = listOf(
                        10_000L to R.string.pengeluaran_chip_plus_10k,
                        25_000L to R.string.pengeluaran_chip_plus_25k,
                        50_000L to R.string.pengeluaran_chip_plus_50k,
                        100_000L to R.string.pengeluaran_chip_plus_100k
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(quickIncrements, key = { it.first }) { (amount, resId) ->
                            Box(
                                modifier = Modifier
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .clip(RoundedCornerShape(ToyaRadius.pill))
                                    .pressClickEffect(pressedScale = 0.94f) {
                                        val current = quickNominalStr.toLongOrNull() ?: 0L
                                        onQuickNominalChange((current + amount).toString())
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(ToyaRadius.pill),
                                    color = toyaColors.pastelBlueCard,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                    modifier = Modifier.heightIn(min = 32.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = stringResource(resId),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = ToyaNumericFontFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (quickErrorMessage != null) {
                        Text(
                            text = quickErrorMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = toyaColors.danger
                        )
                    }
                }
            }
        }
    }
}
