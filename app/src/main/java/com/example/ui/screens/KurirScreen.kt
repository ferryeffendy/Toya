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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaFieldDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaOperationalTypography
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
            .testTag("kurir_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = ToyaBreakpoint.contentMaxWidth)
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
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                val columns = if (maxWidth >= ToyaBreakpoint.compactMax) 2 else 1
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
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
                            KurirItemCard(
                                kurir = kurir,
                                kurirTx = kurirTx,
                                onEdit = { editingKurir = kurir },
                                onDelete = { kurirToDelete = kurir }
                            )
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
