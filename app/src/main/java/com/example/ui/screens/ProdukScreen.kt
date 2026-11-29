package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.example.ui.icons.*
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.Produk
import com.example.ui.components.HydroGalonIcon
import com.example.ui.components.ListCardSkeletonColumn
import com.example.ui.components.ProdukCategoryIcon
import com.example.ui.components.SkeletonCrossfadeContainer
import com.example.ui.components.ToyaAdaptiveCurrencyText
import com.example.ui.components.ToyaConfirmDialog
import com.example.ui.components.ToyaEmptyState
import com.example.ui.components.ToyaEmptyType
import com.example.ui.components.ToyaFormBottomSheet
import com.example.ui.components.ToyaIconBadge
import com.example.ui.components.ToyaKeycapFab
import com.example.ui.components.ToyaSectionBanner
import com.example.ui.components.bringIntoViewOnFocus
import com.example.ui.components.rememberIsImeVisible
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.viewmodel.ToyaScreen
import com.example.viewmodel.ToyaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProdukScreen(
    viewModel: ToyaViewModel,
    produkList: List<Produk> = emptyList(),
    onBack: () -> Unit = { viewModel.navigateTo(ToyaScreen.DASHBOARD) },
    modifier: Modifier = Modifier
) {
    val isKaryawan by viewModel.isKaryawan.collectAsStateWithLifecycle()
    if (isKaryawan) return

    val haptic = LocalHapticFeedback.current
    val vmList by viewModel.allProduk.collectAsStateWithLifecycle()
    val isInitialDataLoaded by viewModel.isInitialDataLoaded.collectAsStateWithLifecycle()
    val displayList = if (produkList.isNotEmpty()) produkList else vmList

    var showAddDialog by remember { mutableStateOf(false) }
    var editingProduk by remember { mutableStateOf<Produk?>(null) }
    var produkToDelete by remember { mutableStateOf<Produk?>(null) }

    val isImeVisible = rememberIsImeVisible()

    val toyaColors = MaterialTheme.toyaColors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("produk_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = ToyaBreakpoint.contentMaxWidth)
        ) {
        SkeletonCrossfadeContainer(
            isLoading = !isInitialDataLoaded && displayList.isEmpty(),
            skeletonContent = {
                ListCardSkeletonColumn(
                    itemCount = 4,
                    message = stringResource(R.string.skeleton_loading_produk),
                    modifier = Modifier.fillMaxSize()
                )
            },
            modifier = Modifier.fillMaxSize()
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                val columns = when {
                    maxWidth >= 960.dp -> 3
                    maxWidth >= ToyaBreakpoint.compactMax -> 2
                    else -> 1
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = ToyaSpacing.pageHorizontal,
                        end = ToyaSpacing.pageHorizontal,
                        top = ToyaSpacing.pageTop,
                        bottom = ToyaSpacing.listBottomWithFab
                    ),
                    horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.gridGap),
                    verticalArrangement = Arrangement.spacedBy(ToyaSpacing.cardGap)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ToyaSectionBanner(
                            title = stringResource(R.string.produk_tab_daftar),
                            subtitle = stringResource(R.string.produk_banner_subtitle),
                            badgeText = stringResource(R.string.produk_banner_badge, displayList.size),
                            accentColor = MaterialTheme.colorScheme.primary,
                            onAccentColor = MaterialTheme.colorScheme.onPrimary,
                            iconContent = {
                                HydroGalonIcon(
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        )
                    }

                    if (displayList.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ToyaEmptyState(
                                emptyType = ToyaEmptyType.DEPOT,
                                title = stringResource(R.string.produk_empty_title),
                                subtitle = stringResource(R.string.produk_empty_subtitle),
                                primaryActionLabel = stringResource(R.string.cd_add_product),
                                primaryActionIcon = IconixtoIcons.Linear.Add,
                                onPrimaryAction = { showAddDialog = true },
                                primaryActionTestTag = "btn_empty_add_produk",
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    } else {
                        items(displayList, key = { it.syncId }, contentType = { "produk_card" }) { produk ->
                            val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
                            Surface(
                                shape = cardShape,
                                color = toyaColors.surfaceContainerLowest,
                                border = BorderStroke(
                                    ToyaCardDefaults.borderWidth,
                                    MaterialTheme.colorScheme.outlineVariant
                                ),
                                shadowElevation = ToyaCardDefaults.elevation,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(cardShape)
                                    .pressClickEffect(
                                        pressedScale = 0.985f,
                                        onClick = { editingProduk = produk }
                                    )
                                    .testTag("produk_item_${produk.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = ToyaCardDefaults.contentPaddingHorizontal,
                                            end = 8.dp,
                                            top = ToyaCardDefaults.contentPaddingVertical,
                                            bottom = ToyaCardDefaults.contentPaddingVertical
                                        ),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        ToyaIconBadge(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                                            size = ToyaIconSize.badgeLg,
                                            cornerRadius = ToyaRadius.md
                                        ) {
                                            ProdukCategoryIcon(
                                                namaProduk = produk.nama_produk,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(ToyaIconSize.xl)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = produk.nama_produk,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            ToyaAdaptiveCurrencyText(
                                                amount = produk.harga,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = ToyaNumericFontFamily
                                                ),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                minFontSize = 12.sp,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        IconButton(
                                            onClick = { editingProduk = produk },
                                            modifier = Modifier
                                                .size(ToyaSize.touchTarget)
                                                .testTag("btn_edit_produk_${produk.id}")
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(ToyaRadius.sm),
                                                color = toyaColors.surfaceContainerLow,
                                                border = BorderStroke(
                                                    ToyaCardDefaults.borderWidth,
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                                ),
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = IconixtoIcons.Linear.Edit,
                                                        contentDescription = stringResource(R.string.cd_edit_product),
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(ToyaIconSize.sm)
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = { produkToDelete = produk },
                                            modifier = Modifier
                                                .size(ToyaSize.touchTarget)
                                                .testTag("btn_delete_produk_${produk.id}")
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(ToyaRadius.sm),
                                                color = MaterialTheme.colorScheme.errorContainer.copy(
                                                    alpha = if (toyaColors.isDark) 0.65f else 0.55f
                                                ),
                                                border = BorderStroke(
                                                    ToyaCardDefaults.borderWidth,
                                                    MaterialTheme.colorScheme.error.copy(alpha = 0.24f)
                                                ),
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = IconixtoIcons.Linear.Delete,
                                                        contentDescription = stringResource(R.string.cd_delete_product),
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(ToyaIconSize.sm)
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
        }

        AnimatedVisibility(
            visible = !isImeVisible,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(ToyaSpacing.pageHorizontal)
        ) {
            ToyaKeycapFab(
                onClick = { showAddDialog = true },
                icon = IconixtoIcons.Linear.Add,
                contentDescription = stringResource(R.string.cd_add_product),
                modifier = Modifier.testTag("fab_add_produk")
            )
        }
        }
    }

    if (showAddDialog || editingProduk != null) {
        val target = editingProduk
        var nama by remember(target) { mutableStateOf(target?.nama_produk ?: "") }
        var harga by remember(target) { mutableStateOf(target?.harga?.toLong()?.toString() ?: "6000") }
        var errorMessage by remember(target) { mutableStateOf<String?>(null) }
        val hargaFocusRequester = remember { FocusRequester() }
        val sheetFocusManager = LocalFocusManager.current
        val sheetContext = LocalContext.current

        val submitProduk = {
            val trimmedNama = nama.trim()
            val hVal = harga.toDoubleOrNull() ?: 0.0
            when {
                trimmedNama.isBlank() -> errorMessage = sheetContext.getString(R.string.produk_err_name)
                hVal <= 0.0 -> errorMessage = sheetContext.getString(R.string.produk_err_price)
                else -> {
                    if (target == null) {
                        viewModel.addProduk(
                            nama = trimmedNama,
                            harga = hVal
                        )
                        showAddDialog = false
                    } else {
                        viewModel.updateProduk(
                            target.copy(
                                nama_produk = trimmedNama,
                                harga = hVal
                            )
                        )
                        editingProduk = null
                    }
                }
            }
        }

        ToyaFormBottomSheet(
            title = stringResource(
                if (target == null) R.string.produk_form_add_title
                else R.string.produk_form_edit_title
            ),
            subtitle = stringResource(R.string.produk_form_subtitle),
            headerIconContent = {
                ProdukCategoryIcon(
                    namaProduk = nama,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(21.dp)
                )
            },
            confirmLabel = stringResource(
                if (target == null) R.string.action_save
                else R.string.action_update
            ),
            confirmTestTag = "btn_submit_produk",
            onDismiss = {
                showAddDialog = false
                editingProduk = null
            },
            onConfirm = { submitProduk() }
        ) {
            OutlinedTextField(
                value = nama,
                onValueChange = {
                    nama = it
                    errorMessage = null
                },
                label = { Text(stringResource(R.string.produk_name_label)) },
                placeholder = { Text(stringResource(R.string.produk_name_hint)) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { hargaFocusRequester.requestFocus() }
                ),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus()
                    .testTag("input_nama_produk"),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = ToyaFieldDefaults.softOutlinedColors()
            )
            OutlinedTextField(
                value = harga,
                onValueChange = {
                    harga = it.filter { c -> c.isDigit() }
                    errorMessage = null
                },
                label = { Text(stringResource(R.string.produk_price_label)) },
                prefix = {
                    Text(
                        text = stringResource(R.string.currency_rp_prefix),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.SemiBold
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        sheetFocusManager.clearFocus()
                        submitProduk()
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(hargaFocusRequester)
                    .bringIntoViewOnFocus()
                    .testTag("input_harga_produk"),
                shape = RoundedCornerShape(ToyaRadius.lg),
                colors = ToyaFieldDefaults.softOutlinedColors()
            )
            if (errorMessage != null) {
                Text(
                    text = errorMessage ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    produkToDelete?.let { target ->
        ToyaConfirmDialog(
            title = stringResource(R.string.produk_delete_title),
            message = stringResource(R.string.produk_delete_msg, target.nama_produk),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            icon = IconixtoIcons.Linear.Warning,
            confirmTestTag = "btn_confirm_delete_produk",
            dismissTestTag = "btn_cancel_delete_produk",
            onDismiss = { produkToDelete = null },
            onConfirm = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.deleteProduk(target)
                produkToDelete = null
            }
        ) {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.sm),
                color = MaterialTheme.toyaColors.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = target.nama_produk,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            R.string.produk_delete_price,
                            FormatUtils.formatRupiah(target.harga)
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Text(
                text = stringResource(R.string.produk_delete_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
