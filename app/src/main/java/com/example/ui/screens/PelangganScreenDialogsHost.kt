package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.DeletePelangganConfirmDialog
import com.example.ui.components.DepotQuickFillDialog
import com.example.ui.components.PelangganFormDialog
import com.example.ui.components.PelunasanKasbonDialog
import com.example.ui.components.ToyaConfirmDialog
import com.example.ui.components.ToyaEmptyState
import com.example.ui.components.ToyaEmptyType
import com.example.ui.icons.*
import com.example.ui.screens.pelanggan.PelangganDetailContent
import com.example.ui.screens.pelanggan.PelangganDetailScreen
import com.example.ui.theme.ToyaSpacing
import com.example.util.CrmFollowUpContext
import com.example.util.CrmFollowUpHelper
import com.example.util.CrmOrderPrediction
import com.example.util.CustomerSpendStats
import com.example.util.KaryawanScopeHelper
import com.example.util.PelangganAuditHelper
import com.example.util.ToyaReceiptHelper
import com.example.viewmodel.ActiveReceiptDialog
import com.example.viewmodel.PelangganUiModel
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel

@Composable
internal fun PelangganDetailPaneHost(
    selectedDetailUiModel: PelangganUiModel?,
    isExpandedSplitPane: Boolean,
    currentPage: Int,
    effectiveTransaksiList: List<TransaksiDetail>,
    customerSpendStats: Map<Int, CustomerSpendStats>,
    kurirList: List<Kurir>,
    kurirById: Map<Int, String>,
    depotProfile: DepotProfile,
    isOwnerProfile: Boolean,
    receiptTitlePattern: String,
    crmContactedTimestamps: Map<Int, Long>,
    context: Context,
    pelangganViewModel: PelangganViewModel,
    transaksiViewModel: TransaksiViewModel,
    onDismissDetail: () -> Unit,
    onSelectPayingKasbon: (Pelanggan) -> Unit,
    onSelectEditingPelanggan: (Pelanggan) -> Unit,
    onRequestQuickFill: ((DepotProfile) -> Unit) -> Unit,
    onLaunchDepotAwareWhatsApp: (Pelanggan, CrmOrderPrediction, CrmFollowUpContext, Long?) -> Unit,
    onStartContactPickFor: (Pelanggan) -> Unit
) {
    if (isExpandedSplitPane) {
        val activeModel = selectedDetailUiModel
        if (activeModel != null) {
            val targetId = activeModel.pelanggan.id
            val detailPelanggan = activeModel.pelanggan
            val detailStats = customerSpendStats[targetId]
            val isFromPassiveTab = currentPage == 3
            val customerTransactions = remember(effectiveTransaksiList, targetId) {
                effectiveTransaksiList.filter {
                    it.transaksi.id_pelanggan == targetId &&
                        !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi)
                }
            }
            val kasbonLogs by remember(targetId) {
                pelangganViewModel.getKasbonLogsByPelanggan(targetId)
            }.collectAsStateWithLifecycle(initialValue = emptyList())

            PelangganDetailContent(
                pelangganUiModel = activeModel,
                customerTransactions = customerTransactions,
                kasbonLogs = kasbonLogs,
                stats = detailStats,
                kurirList = kurirList,
                kurirById = kurirById,
                onBack = onDismissDetail,
                onPesanGalon = { transaksiViewModel.openTransaksiForPelanggan(targetId) },
                onBayarKasbon = { onSelectPayingKasbon(detailPelanggan) },
                onEdit = { onSelectEditingPelanggan(detailPelanggan) },
                onPrintTagihan = {
                    val unpaid = PelangganAuditHelper.filterActiveUnpaidKasbonNotes(
                        pelangganId = targetId,
                        transaksiList = effectiveTransaksiList
                    ).map { it.transaksi }
                    val receipt = ToyaReceiptHelper.generateTagihanKasbon(detailPelanggan, unpaid, depotProfile)
                    transaksiViewModel.showReceiptDialog(
                        ActiveReceiptDialog(
                            title = receiptTitlePattern.format(detailPelanggan.nama),
                            receiptText = receipt,
                            customerPhone = detailPelanggan.no_hp,
                            data = Pair(detailPelanggan, unpaid),
                            receiptBuilder = { profile ->
                                ToyaReceiptHelper.generateTagihanKasbon(detailPelanggan, unpaid, profile)
                            }
                        )
                    )
                },
                onShareTagihan = {
                    val unpaid = PelangganAuditHelper.filterActiveUnpaidKasbonNotes(
                        pelangganId = targetId,
                        transaksiList = effectiveTransaksiList
                    ).map { it.transaksi }
                    val action: (DepotProfile) -> Unit = { activeProfile ->
                        val receipt = ToyaReceiptHelper.generateTagihanKasbon(detailPelanggan, unpaid, activeProfile)
                        ToyaReceiptHelper.shareReceiptText(
                            context = context,
                            text = receipt,
                            phoneNumber = detailPelanggan.no_hp,
                            depotName = activeProfile.effectiveDepotName()
                        )
                    }
                    if (isOwnerProfile && !depotProfile.hasConfiguredDepotName()) {
                        onRequestQuickFill(action)
                    } else {
                        action(depotProfile)
                    }
                },
                onWhatsAppFollowUp = {
                    val ctx = CrmFollowUpHelper.resolveFollowUpContext(
                        prediction = activeModel.crmPrediction,
                        isPassiveTab = isFromPassiveTab
                    )
                    val passiveDays = if (isFromPassiveTab || CrmFollowUpHelper.isChurnRiskPrediction(activeModel.crmPrediction)) {
                        CrmFollowUpHelper.calculatePassiveDays(detailStats?.lastOrderMillis)
                    } else null
                    onLaunchDepotAwareWhatsApp(detailPelanggan, activeModel.crmPrediction, ctx, passiveDays)
                },
                onAddContactPhone = { onStartContactPickFor(detailPelanggan) },
                lastContactedMillis = crmContactedTimestamps[targetId],
                isPassiveContext = isFromPassiveTab,
                onMarkContacted = { pelangganViewModel.markCrmCustomerContacted(it) },
                onClearContacted = { pelangganViewModel.clearCrmCustomerContacted(it) },
                depotName = depotProfile.depotName.trim().takeIf { it.isNotBlank() },
                isEmbeddedPane = true
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(ToyaSpacing.xl),
                contentAlignment = Alignment.Center
            ) {
                ToyaEmptyState(
                    emptyType = ToyaEmptyType.PELANGGAN,
                    title = stringResource(R.string.pelanggan_list_detail_empty_title),
                    subtitle = stringResource(R.string.pelanggan_list_detail_empty_subtitle)
                )
            }
        }
    } else {
        selectedDetailUiModel?.let { detailUiModel ->
            val targetId = detailUiModel.pelanggan.id
            val detailPelanggan = detailUiModel.pelanggan
            val detailStats = customerSpendStats[targetId]
            val isFromPassiveTab = currentPage == 3
            val customerTransactions = remember(effectiveTransaksiList, targetId) {
                effectiveTransaksiList.filter {
                    it.transaksi.id_pelanggan == targetId &&
                        !KaryawanScopeHelper.isDeletedTransaksi(it.transaksi)
                }
            }
            val kasbonLogs by remember(targetId) {
                pelangganViewModel.getKasbonLogsByPelanggan(targetId)
            }.collectAsStateWithLifecycle(initialValue = emptyList())

            PelangganDetailScreen(
                pelangganUiModel = detailUiModel,
                customerTransactions = customerTransactions,
                kasbonLogs = kasbonLogs,
                stats = detailStats,
                kurirList = kurirList,
                kurirById = kurirById,
                onDismiss = onDismissDetail,
                onPesanGalon = {
                    onDismissDetail()
                    transaksiViewModel.openTransaksiForPelanggan(targetId)
                },
                onBayarKasbon = {
                    onDismissDetail()
                    onSelectPayingKasbon(detailPelanggan)
                },
                onEdit = {
                    onDismissDetail()
                    onSelectEditingPelanggan(detailPelanggan)
                },
                onPrintTagihan = {
                    val unpaid = PelangganAuditHelper.filterActiveUnpaidKasbonNotes(
                        pelangganId = targetId,
                        transaksiList = effectiveTransaksiList
                    ).map { it.transaksi }
                    val receipt = ToyaReceiptHelper.generateTagihanKasbon(detailPelanggan, unpaid, depotProfile)
                    transaksiViewModel.showReceiptDialog(
                        ActiveReceiptDialog(
                            title = receiptTitlePattern.format(detailPelanggan.nama),
                            receiptText = receipt,
                            customerPhone = detailPelanggan.no_hp,
                            data = Pair(detailPelanggan, unpaid),
                            receiptBuilder = { profile ->
                                ToyaReceiptHelper.generateTagihanKasbon(detailPelanggan, unpaid, profile)
                            }
                        )
                    )
                },
                onShareTagihan = {
                    val unpaid = PelangganAuditHelper.filterActiveUnpaidKasbonNotes(
                        pelangganId = targetId,
                        transaksiList = effectiveTransaksiList
                    ).map { it.transaksi }
                    val action: (DepotProfile) -> Unit = { activeProfile ->
                        val receipt = ToyaReceiptHelper.generateTagihanKasbon(detailPelanggan, unpaid, activeProfile)
                        ToyaReceiptHelper.shareReceiptText(
                            context = context,
                            text = receipt,
                            phoneNumber = detailPelanggan.no_hp,
                            depotName = activeProfile.effectiveDepotName()
                        )
                    }
                    if (isOwnerProfile && !depotProfile.hasConfiguredDepotName()) {
                        onRequestQuickFill(action)
                    } else {
                        action(depotProfile)
                    }
                },
                onWhatsAppFollowUp = {
                    val ctx = CrmFollowUpHelper.resolveFollowUpContext(
                        prediction = detailUiModel.crmPrediction,
                        isPassiveTab = isFromPassiveTab
                    )
                    val passiveDays = if (isFromPassiveTab || CrmFollowUpHelper.isChurnRiskPrediction(detailUiModel.crmPrediction)) {
                        CrmFollowUpHelper.calculatePassiveDays(detailStats?.lastOrderMillis)
                    } else null
                    onLaunchDepotAwareWhatsApp(detailPelanggan, detailUiModel.crmPrediction, ctx, passiveDays)
                },
                onAddContactPhone = { onStartContactPickFor(detailPelanggan) },
                lastContactedMillis = crmContactedTimestamps[targetId],
                isPassiveContext = isFromPassiveTab,
                onMarkContacted = { pelangganViewModel.markCrmCustomerContacted(it) },
                onClearContacted = { pelangganViewModel.clearCrmCustomerContacted(it) },
                depotName = depotProfile.depotName.trim().takeIf { it.isNotBlank() }
            )
        }
    }
}

@Composable
internal fun PelangganScreenDialogsHost(
    showAddDialog: Boolean,
    onDismissAddDialog: () -> Unit,
    editingPelanggan: Pelanggan?,
    onDismissEditingPelanggan: () -> Unit,
    payingKasbonPelanggan: Pelanggan?,
    onDismissPayingKasbon: () -> Unit,
    pelangganToDelete: Pelanggan?,
    onDismissPelangganToDelete: () -> Unit,
    duplicatePhoneConfirm: Triple<Pelanggan, String, Pelanggan>?,
    onDismissDuplicatePhoneConfirm: () -> Unit,
    quickFillPendingAction: ((DepotProfile) -> Unit)?,
    onClearQuickFillPendingAction: () -> Unit,
    activePelangganList: List<Pelanggan>,
    effectiveTransaksiList: List<TransaksiDetail>,
    kurirList: List<Kurir>,
    effectiveIsKaryawan: Boolean,
    effectiveActiveKaryawan: Kurir?,
    depotProfile: DepotProfile,
    settlementReceiptTitle: String,
    viewModel: ToyaViewModel,
    pelangganViewModel: PelangganViewModel,
    transaksiViewModel: TransaksiViewModel
) {
    if (showAddDialog) {
        PelangganFormDialog(
            title = stringResource(R.string.pelanggan_form_add_title),
            pelanggan = null,
            existingPelanggan = activePelangganList,
            kurirList = kurirList,
            isKaryawan = effectiveIsKaryawan,
            activeKaryawan = effectiveActiveKaryawan,
            onDismiss = onDismissAddDialog,
            onConfirm = { nama, alamat, noHp, hargaKhusus, idKurirLangganan ->
                pelangganViewModel.addPelanggan(
                    nama = nama,
                    alamat = alamat,
                    noHp = noHp,
                    hargaKhusus = hargaKhusus,
                    idKurirLangganan = idKurirLangganan
                )
                onDismissAddDialog()
            }
        )
    }

    editingPelanggan?.let { target ->
        PelangganFormDialog(
            title = stringResource(R.string.pelanggan_form_edit_title),
            pelanggan = target,
            existingPelanggan = activePelangganList,
            kurirList = kurirList,
            isKaryawan = effectiveIsKaryawan,
            activeKaryawan = effectiveActiveKaryawan,
            onDismiss = onDismissEditingPelanggan,
            onConfirm = { nama, alamat, noHp, hargaKhusus, idKurirLangganan ->
                pelangganViewModel.updatePelanggan(
                    target.copy(
                        nama = nama,
                        alamat = alamat,
                        no_hp = noHp,
                        harga_khusus = hargaKhusus,
                        id_kurir_langganan = idKurirLangganan
                    )
                )
                onDismissEditingPelanggan()
            }
        )
    }

    payingKasbonPelanggan?.let { target ->
        val unpaidTargetList = remember(effectiveTransaksiList, target.id) {
            PelangganAuditHelper.filterActiveUnpaidKasbonNotes(target.id, effectiveTransaksiList)
        }
        PelunasanKasbonDialog(
            pelanggan = target,
            unpaidList = unpaidTargetList,
            onDismiss = onDismissPayingKasbon,
            onConfirmBayar = { breakdown, metodeBayar ->
                pelangganViewModel.bayarKasbon(target.id, breakdown.receivedAmount, metodeBayar)
                val receipt = ToyaReceiptHelper.generatePelunasanReceipt(
                    pelanggan = target,
                    nominalBayar = breakdown.effectivePaid,
                    sisaKasbon = breakdown.remainingAfterPay,
                    uangDiterima = breakdown.receivedAmount,
                    kembalian = breakdown.kembalian,
                    depotProfile = depotProfile
                )
                transaksiViewModel.showReceiptDialog(
                    ActiveReceiptDialog(
                        title = settlementReceiptTitle,
                        receiptText = receipt,
                        customerPhone = target.no_hp,
                        data = Triple(target, breakdown.effectivePaid, breakdown.remainingAfterPay),
                        receiptBuilder = { profile ->
                            ToyaReceiptHelper.generatePelunasanReceipt(
                                pelanggan = target,
                                nominalBayar = breakdown.effectivePaid,
                                sisaKasbon = breakdown.remainingAfterPay,
                                uangDiterima = breakdown.receivedAmount,
                                kembalian = breakdown.kembalian,
                                depotProfile = profile
                            )
                        }
                    )
                )
                onDismissPayingKasbon()
            }
        )
    }

    pelangganToDelete?.let { target ->
        DeletePelangganConfirmDialog(
            pelanggan = target,
            isKaryawan = effectiveIsKaryawan,
            activeKaryawanNama = effectiveActiveKaryawan?.nama,
            onDismiss = onDismissPelangganToDelete,
            onConfirm = { isPermanentDelete ->
                if (isPermanentDelete) {
                    pelangganViewModel.permanentDeletePelanggan(target)
                } else {
                    pelangganViewModel.deletePelanggan(target)
                }
                onDismissPelangganToDelete()
            }
        )
    }

    duplicatePhoneConfirm?.let { (target, normalizedPhone, existingOwner) ->
        ToyaConfirmDialog(
            title = stringResource(R.string.pelanggan_contact_duplicate_title),
            message = stringResource(
                R.string.pelanggan_contact_duplicate_body,
                normalizedPhone,
                existingOwner.nama,
                target.nama
            ),
            confirmLabel = stringResource(R.string.pelanggan_contact_duplicate_confirm),
            icon = IconixtoIcons.Linear.ContactPhone,
            confirmTestTag = "btn_confirm_duplicate_phone",
            onDismiss = onDismissDuplicatePhoneConfirm,
            onConfirm = {
                pelangganViewModel.updatePelangganNoHp(target, normalizedPhone)
                onDismissDuplicatePhoneConfirm()
            }
        )
    }

    if (quickFillPendingAction != null) {
        DepotQuickFillDialog(
            initialProfile = depotProfile,
            onDismiss = onClearQuickFillPendingAction,
            onSaveAndContinue = { name, addr, phone ->
                val action = quickFillPendingAction
                onClearQuickFillPendingAction()
                viewModel.quickSaveDepotProfile(name, addr, phone) { updated ->
                    action.invoke(updated)
                }
            },
            onSkip = {
                val action = quickFillPendingAction
                onClearQuickFillPendingAction()
                action.invoke(depotProfile)
            }
        )
    }
}
