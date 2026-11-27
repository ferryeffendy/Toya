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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.R
import com.example.data.entity.Kurir
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.HydroCourierWaveIcon
import com.example.ui.components.ListCardSkeletonColumn
import com.example.ui.components.SkeletonCrossfadeContainer
import com.example.ui.components.ToyaAdaptiveCurrencyText
import com.example.ui.components.ToyaConfirmDialog
import com.example.ui.components.ToyaEmptyState
import com.example.ui.components.ToyaEmptyType
import com.example.ui.components.ToyaFormBottomSheet
import com.example.ui.components.ToyaKeycapFab
import com.example.ui.components.ToyaSectionBanner
import com.example.ui.components.bringIntoViewOnFocus
import com.example.ui.components.rememberIsImeVisible
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.KomisiCalculator
import com.example.viewmodel.ToyaScreen
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KurirScreen(
    viewModel: ToyaViewModel,
    transaksiViewModel: TransaksiViewModel,
    kurirList: List<Kurir> = emptyList(),
    transaksiList: List<TransaksiDetail> = emptyList(),
    onBack: () -> Unit = { viewModel.navigateTo(ToyaScreen.DASHBOARD) },
    modifier: Modifier = Modifier
) {
    val isKaryawan by viewModel.isKaryawan.collectAsStateWithLifecycle()
    if (isKaryawan) return

    val haptic = LocalHapticFeedback.current
    val vmKurirList by viewModel.allKurir.collectAsStateWithLifecycle()
    val vmTransaksiList by transaksiViewModel.allTransaksi.collectAsStateWithLifecycle()
    val isInitialDataLoaded by viewModel.isInitialDataLoaded.collectAsStateWithLifecycle()
    val displayKurirList = if (kurirList.isNotEmpty()) kurirList else vmKurirList
    val rawTransaksiList = if (transaksiList.isNotEmpty()) transaksiList else vmTransaksiList
    val displayTransaksiList = remember(rawTransaksiList) {
        rawTransaksiList.filter { !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi) }
    }
    val txByKurirId = remember(displayTransaksiList) {
        displayTransaksiList.groupBy { it.transaksi.id_kurir }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingKurir by remember { mutableStateOf<Kurir?>(null) }
    var kurirToDelete by remember { mutableStateOf<Kurir?>(null) }

    val isImeVisible = rememberIsImeVisible()
    val colors = MaterialTheme.toyaColors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("kurir_screen")
    ) {
        SkeletonCrossfadeContainer(
            isLoading = !isInitialDataLoaded && displayKurirList.isEmpty(),
            skeletonContent = {
                ListCardSkeletonColumn(
                    itemCount = 4,
                    message = stringResource(R.string.skeleton_loading_kurir),
                    modifier = Modifier.fillMaxSize()
                )
            },
            modifier = Modifier.fillMaxSize()
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = if (maxWidth >= ToyaBreakpoint.compactMax) 2 else 1
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = ToyaSpacing.pageHorizontal,
                        end = ToyaSpacing.pageHorizontal,
                        top = 10.dp,
                        bottom = ToyaSpacing.listBottomWithFab
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        val googleAccountCount = remember(displayKurirList) {
                            displayKurirList.count { it.email.isNotBlank() }
                        }
                        ToyaSectionBanner(
                            title = stringResource(R.string.kurir_banner_staff_title),
                            subtitle = stringResource(R.string.kurir_banner_staff_desc),
                            badgeText = stringResource(
                                R.string.kurir_summary_active_count,
                                displayKurirList.size,
                                googleAccountCount
                            ),
                            accentColor = MaterialTheme.colorScheme.primary,
                            onAccentColor = MaterialTheme.colorScheme.onPrimary,
                            iconContent = {
                                HydroCourierWaveIcon(
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        )
                    }

                    if (displayKurirList.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ToyaEmptyState(
                                emptyType = ToyaEmptyType.DEPOT,
                                title = stringResource(R.string.kurir_empty_title),
                                subtitle = stringResource(R.string.kurir_empty_subtitle),
                                primaryActionLabel = stringResource(R.string.kurir_form_add_title),
                                primaryActionIcon = IconixtoIcons.Linear.Add,
                                onPrimaryAction = { showAddDialog = true },
                                primaryActionTestTag = "btn_empty_add_kurir",
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    } else {
                        items(displayKurirList, key = { it.syncId }, contentType = { "kurir_card" }) { kurir ->
                            val kurirTx = txByKurirId[kurir.id].orEmpty()
                            val compSummary = remember(kurir, kurirTx) {
                                KomisiCalculator.summarizeCourierCompensation(kurir, kurirTx)
                            }
                            val ruleSummaryText = remember(kurir) {
                                KomisiCalculator.formatCompactRuleSummary(kurir)
                            }
                            val isActive = kurir.akses_aktif

                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.bentoCard),
                                color = colors.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("kurir_card_${kurir.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Top Row: Avatar + Name/Subtitle + Minimal Status Indicator + Actions
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            val initials = remember(kurir.nama) {
                                                val parts = kurir.nama.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
                                                when {
                                                    parts.size >= 2 -> "${parts[0].take(1)}${parts[1].take(1)}".uppercase()
                                                    parts.size == 1 -> parts[0].take(2).uppercase()
                                                    else -> "K"
                                                }
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                                                modifier = Modifier.size(42.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = initials,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = kurir.nama,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = ruleSummaryText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                shape = RoundedCornerShape(ToyaRadius.pill),
                                                color = if (isActive) colors.successContainer else MaterialTheme.colorScheme.errorContainer,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isActive) colors.success.copy(alpha = 0.25f) else colors.danger.copy(alpha = 0.25f)
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isActive) {
                                                                    colors.success
                                                                } else {
                                                                    colors.danger
                                                                }
                                                            )
                                                    )
                                                    Text(
                                                        text = if (isActive) {
                                                            stringResource(R.string.kurir_badge_active)
                                                        } else {
                                                            stringResource(R.string.kurir_badge_blocked)
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isActive) {
                                                            MaterialTheme.colorScheme.onSurface
                                                        } else {
                                                            colors.danger
                                                        }
                                                    )
                                                }
                                            }

                                            IconButton(
                                                onClick = { editingKurir = kurir },
                                                modifier = Modifier
                                                    .size(ToyaSize.touchTarget)
                                                    .testTag("btn_edit_kurir_${kurir.id}")
                                            ) {
                                                Icon(
                                                    imageVector = IconixtoIcons.Linear.Edit,
                                                    contentDescription = stringResource(R.string.kurir_form_edit_title),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { kurirToDelete = kurir },
                                                modifier = Modifier
                                                    .size(ToyaSize.touchTarget)
                                                    .testTag("btn_delete_kurir_${kurir.id}")
                                            ) {
                                                Icon(
                                                    imageVector = IconixtoIcons.Linear.Delete,
                                                    contentDescription = stringResource(R.string.cd_delete_staff),
                                                    tint = colors.danger,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }

                                    // 2-Column Bordered Metric Grid (Deliveries & Commission)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(ToyaRadius.md),
                                            color = colors.surfaceContainerLow,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    HydroCourierWaveIcon(
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = stringResource(
                                                            R.string.kurir_total_deliveries_fmt,
                                                            FormatUtils.formatNumber(compSummary.totalGallons),
                                                            compSummary.totalOrders
                                                        ),
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontFamily = ToyaNumericFontFamily,
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(ToyaRadius.md),
                                            color = colors.surfaceContainerLow,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                ToyaAdaptiveCurrencyText(
                                                    amount = compSummary.totalKomisi,
                                                    customText = stringResource(
                                                        R.string.kurir_total_commission_fmt,
                                                        FormatUtils.formatRupiah(compSummary.totalKomisi)
                                                    ),
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontFamily = ToyaNumericFontFamily
                                                    ),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    minFontSize = 12.sp
                                                )
                                            }
                                        }
                                    }

                                    if (kurir.email.isNotBlank()) {
                                        val displayEmail = kurir.email.trim()
                                        Surface(
                                            shape = RoundedCornerShape(ToyaRadius.md),
                                            color = colors.surfaceContainerLow,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = colors.surfaceContainerLowest,
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = IconixtoIcons.Linear.People,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = stringResource(R.string.kurir_google_email_fmt, displayEmail),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                Text(
                                                    text = if (isActive) {
                                                        stringResource(R.string.kurir_badge_active)
                                                    } else {
                                                        stringResource(R.string.kurir_badge_blocked)
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isActive) colors.success else colors.danger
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
                contentDescription = stringResource(R.string.kurir_form_add_title),
                modifier = Modifier.testTag("tambah_kurir_fab")
            )
        }
    }

    if (showAddDialog) {
        KurirFormDialog(
            title = stringResource(R.string.kurir_form_add_title),
            confirmLabel = stringResource(R.string.action_save),
            initialKurir = null,
            existingKurirList = displayKurirList,
            onDismiss = { showAddDialog = false },
            onSubmit = { nama, komisi, emailGoogle, aksesAktif ->
                viewModel.addKurir(
                    nama = nama,
                    komisi = komisi,
                    email = emailGoogle,
                    aksesAktif = aksesAktif
                )
                showAddDialog = false
            }
        )
    }

    editingKurir?.let { target ->
        KurirFormDialog(
            title = stringResource(R.string.kurir_form_edit_title),
            confirmLabel = stringResource(R.string.action_update),
            initialKurir = target,
            existingKurirList = displayKurirList,
            onDismiss = { editingKurir = null },
            onSubmit = { nama, komisi, emailGoogle, aksesAktif ->
                viewModel.updateKurir(
                    target.copy(
                        nama = nama,
                        komisi_per_galon = komisi,
                        email = emailGoogle,
                        akses_aktif = if (emailGoogle.isBlank()) true else aksesAktif,
                        skema_komisi = "TETAP",
                        aturan_komisi = ""
                    )
                )
                editingKurir = null
            }
        )
    }

    kurirToDelete?.let { kurir ->
        ToyaConfirmDialog(
            title = stringResource(R.string.kurir_delete_title),
            message = stringResource(R.string.kurir_delete_msg, kurir.nama),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            icon = IconixtoIcons.Linear.Delete,
            confirmTestTag = "btn_confirm_delete_kurir",
            dismissTestTag = "btn_cancel_delete_kurir",
            onDismiss = { kurirToDelete = null },
            onConfirm = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.deleteKurir(kurir)
                kurirToDelete = null
            }
        )
    }
}

@Composable
private fun KurirFormDialog(
    title: String,
    confirmLabel: String,
    initialKurir: Kurir?,
    existingKurirList: List<Kurir>,
    onDismiss: () -> Unit,
    onSubmit: (
        nama: String,
        komisi: Double,
        emailGoogle: String,
        aksesAktif: Boolean
    ) -> Unit
) {
    var nama by remember(initialKurir) { mutableStateOf(initialKurir?.nama ?: "") }
    var komisiStr by remember(initialKurir) {
        mutableStateOf(
            if (initialKurir != null) initialKurir.komisi_per_galon.toLong().toString() else "1000"
        )
    }
    var emailInput by remember(initialKurir) {
        mutableStateOf(initialKurir?.email?.trim().orEmpty())
    }
    var aksesAktif by remember(initialKurir) { mutableStateOf(initialKurir?.akses_aktif ?: true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val komisiFocusRequester = remember { FocusRequester() }
    val emailFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

    val validateAndSubmit = {
        val trimmedNama = nama.trim()
        val komisi = komisiStr.toDoubleOrNull()
        val rawEmail = emailInput.trim().lowercase()
        val cleanEmail = if (rawEmail.isBlank()) "" else rawEmail
        val targetId = initialKurir?.id
        val isDuplicate = cleanEmail.isNotBlank() && existingKurirList.any { existing ->
            if (existing.id == targetId) return@any false
            KaryawanScopeHelper.normalizeEmail(existing.email) == cleanEmail
        }
        when {
            trimmedNama.isBlank() -> errorMessage = context.getString(R.string.kurir_err_name)
            komisi == null || komisi < 0.0 -> errorMessage = context.getString(R.string.kurir_err_commission)
            cleanEmail.isNotBlank() && !KaryawanScopeHelper.isValidEmail(cleanEmail) ->
                errorMessage = context.getString(R.string.kurir_err_email)
            isDuplicate -> errorMessage = context.getString(R.string.kurir_err_duplicate_email, cleanEmail)
            else -> onSubmit(trimmedNama, komisi, cleanEmail, aksesAktif)
        }
    }

    ToyaFormBottomSheet(
        title = title,
        subtitle = stringResource(R.string.kurir_form_subtitle),
        headerAccent = MaterialTheme.colorScheme.primary,
        headerIconContent = {
            HydroCourierWaveIcon(
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(21.dp)
            )
        },
        confirmLabel = confirmLabel,
        confirmTestTag = "btn_simpan_kurir",
        onDismiss = onDismiss,
        onConfirm = { validateAndSubmit() }
    ) {
        OutlinedTextField(
            value = nama,
            onValueChange = {
                nama = it
                errorMessage = null
            },
            label = { Text(stringResource(R.string.kurir_name_label)) },
            placeholder = { Text(stringResource(R.string.kurir_name_placeholder)) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { komisiFocusRequester.requestFocus() }
            ),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .bringIntoViewOnFocus()
                .testTag("input_kurir_nama"),
            shape = RoundedCornerShape(ToyaRadius.lg),
            colors = ToyaFieldDefaults.softOutlinedColors()
        )

        OutlinedTextField(
            value = komisiStr,
            onValueChange = {
                komisiStr = it.filter { char -> char.isDigit() }
                errorMessage = null
            },
            label = { Text(stringResource(R.string.kurir_komisi_label)) },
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
            supportingText = {
                Text(stringResource(R.string.kurir_komisi_helper))
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { emailFocusRequester.requestFocus() }
            ),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(komisiFocusRequester)
                .bringIntoViewOnFocus()
                .testTag("input_kurir_komisi"),
            shape = RoundedCornerShape(ToyaRadius.lg),
            colors = ToyaFieldDefaults.softOutlinedColors()
        )

        Text(
            text = stringResource(R.string.kurir_google_section_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 4.dp)
        )

        OutlinedTextField(
            value = emailInput,
            onValueChange = {
                emailInput = it.replace(" ", "").lowercase()
                errorMessage = null
            },
            label = { Text(stringResource(R.string.kurir_google_email_label)) },
            placeholder = { Text(stringResource(R.string.kurir_google_email_placeholder)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus() }
            ),
            supportingText = {
                Text(stringResource(R.string.kurir_google_email_helper))
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(emailFocusRequester)
                .bringIntoViewOnFocus()
                .testTag(if (initialKurir == null) "input_kurir_email" else "input_edit_kurir_email"),
            shape = RoundedCornerShape(ToyaRadius.lg),
            colors = ToyaFieldDefaults.softOutlinedColors()
        )

        if (emailInput.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.kurir_access_title),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.kurir_access_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = aksesAktif,
                    onCheckedChange = { aksesAktif = it },
                    modifier = Modifier.testTag(
                        if (initialKurir == null) "switch_kurir_akses" else "switch_edit_kurir_akses"
                    )
                )
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage ?: "",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
