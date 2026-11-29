package com.example.viewmodel

import android.content.SharedPreferences
import com.example.R
import com.example.data.entity.PerawatanItem
import com.example.data.entity.PerawatanLog
import com.example.util.CipDosageCalculator
import com.example.util.FormatUtils
import com.example.util.PerawatanScheduler
import com.example.util.RoMembraneCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Delegasi operasi CRUD jadwal perawatan, riwayat perawatan, pencatatan cepat TDS dari Dashboard,
 * serta penyimpanan riwayat hasil cek membran & dosis CIP untuk [PerawatanViewModel].
 */
internal object PerawatanScheduleCrudDelegate {

    fun addPerawatan(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        nama: String,
        intervalHari: Int,
        jadwalPertama: Long? = null
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_manage))
            return
        }
        val cleanName = nama.trim().take(PerawatanScheduler.MAX_SCHEDULE_NAME_LENGTH)
        if (cleanName.isBlank() || intervalHari < 1) return
        val safeInterval = intervalHari.coerceIn(
            PerawatanScheduler.MIN_INTERVAL_DAYS,
            PerawatanScheduler.MAX_INTERVAL_DAYS
        )
        val nextDue = jadwalPertama ?: PerawatanScheduler.calculateNextDueDateMillis(
            completionDateMillis = System.currentTimeMillis(),
            intervalHari = safeInterval
        )
        sharedDeps.launchGuardedAction(scope, "Menambahkan jadwal perawatan...") {
            sharedDeps.repository.insertPerawatan(
                PerawatanItem(
                    nama = cleanName,
                    intervalHari = safeInterval,
                    terakhirSelesai = null,
                    jadwalBerikutnya = nextDue
                )
            )
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_added, cleanName))
        }
    }

    fun updatePerawatan(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        item: PerawatanItem,
        namaBaru: String,
        intervalHariBaru: Int,
        jadwalBerikutnyaBaru: Long? = null
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_edit))
            return
        }
        val cleanName = namaBaru.trim().take(PerawatanScheduler.MAX_SCHEDULE_NAME_LENGTH)
        if (cleanName.isBlank() || intervalHariBaru < 1) return
        val safeInterval = intervalHariBaru.coerceIn(
            PerawatanScheduler.MIN_INTERVAL_DAYS,
            PerawatanScheduler.MAX_INTERVAL_DAYS
        )
        val updatedDue = jadwalBerikutnyaBaru ?: if (item.terakhirSelesai != null) {
            PerawatanScheduler.calculateNextDueDateMillis(item.terakhirSelesai, safeInterval)
        } else {
            item.jadwalBerikutnya
        }
        sharedDeps.launchGuardedAction(scope, "Memperbarui jadwal perawatan...") {
            sharedDeps.repository.updatePerawatan(
                item.copy(
                    nama = cleanName,
                    intervalHari = safeInterval,
                    jadwalBerikutnya = updatedDue
                )
            )
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_updated, cleanName))
        }
    }

    fun reschedulePerawatan(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        item: PerawatanItem,
        newDueMillis: Long
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_snooze))
            return
        }
        sharedDeps.launchGuardedAction(scope, "Menggeser jadwal perawatan...") {
            val saved = sharedDeps.repository.reschedulePerawatan(item, newDueMillis)
            if (saved) {
                sharedDeps.showSnackbar(
                    sharedDeps.appString(R.string.msg_perawatan_snoozed, item.nama, FormatUtils.formatDateUi(newDueMillis))
                )
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_not_found))
            }
        }
    }

    fun restoreMissingDefaultPerawatan(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_manage))
            return
        }
        sharedDeps.launchGuardedAction(scope, "Memulihkan templat standar...") {
            val restoredCount = sharedDeps.repository.restoreMissingDefaultPerawatan()
            if (restoredCount > 0) {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_templates_added, restoredCount))
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_templates_all_exist))
            }
        }
    }

    fun completePerawatanBatch(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        items: List<PerawatanItem>,
        tanggalSelesai: Long,
        catatan: String
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_complete))
            return
        }
        if (items.isEmpty()) return
        sharedDeps.launchGuardedAction(scope, "Menyimpan penyelesaian massal...") {
            val completed = sharedDeps.repository.completePerawatanBatch(
                items = items,
                tanggalSelesai = tanggalSelesai,
                catatan = catatan
            )
            if (completed > 0) {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_batch_done, completed))
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_batch_none))
            }
        }
    }

    fun deletePerawatan(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        item: PerawatanItem
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_delete))
            return
        }
        sharedDeps.launchGuardedAction(scope, "Menghapus jadwal perawatan...") {
            sharedDeps.repository.deletePerawatan(item)
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_deleted, item.nama))
        }
    }

    fun completePerawatan(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        item: PerawatanItem,
        tanggalSelesai: Long,
        biaya: Double,
        catatan: String
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_complete))
            return
        }
        sharedDeps.launchGuardedAction(scope, "Menyimpan penyelesaian perawatan...") {
            val saved = sharedDeps.repository.completePerawatan(
                item = item,
                tanggalSelesai = tanggalSelesai,
                biaya = biaya,
                catatan = catatan.trim().take(500)
            )
            if (saved) {
                val msg = if (biaya > 0.0) {
                    sharedDeps.appString(R.string.msg_perawatan_completed_with_cost, item.nama, FormatUtils.formatRupiah(biaya))
                } else {
                    sharedDeps.appString(R.string.msg_perawatan_completed, item.nama)
                }
                sharedDeps.showSnackbar(msg)
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_not_found))
            }
        }
    }

    fun updatePerawatanLog(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        log: PerawatanLog,
        tanggalSelesaiBaru: Long,
        biayaBaru: Double,
        catatanBaru: String
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_log_edit))
            return
        }
        val cleanBiaya = biayaBaru.coerceAtLeast(0.0)
        sharedDeps.launchGuardedAction(scope, "Memperbarui riwayat perawatan...") {
            val saved = sharedDeps.repository.updatePerawatanLog(
                log = log,
                tanggalSelesaiBaru = tanggalSelesaiBaru,
                biayaBaru = cleanBiaya,
                catatanBaru = catatanBaru.trim().take(500)
            )
            if (saved) {
                val msg = if (cleanBiaya > 0.0) {
                    sharedDeps.appString(R.string.msg_perawatan_log_updated_with_cost, log.namaPerawatan, FormatUtils.formatRupiah(cleanBiaya))
                } else {
                    sharedDeps.appString(R.string.msg_perawatan_log_updated, log.namaPerawatan)
                }
                sharedDeps.showSnackbar(msg)
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_log_not_found))
            }
        }
    }

    fun deletePerawatanLog(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        log: PerawatanLog
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_perawatan_log_delete))
            return
        }
        sharedDeps.launchGuardedAction(scope, "Menghapus riwayat perawatan...") {
            sharedDeps.repository.deletePerawatanLog(log)
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_perawatan_log_deleted))
        }
    }

    fun saveRoMembraneCheckToHistory(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        roMembraneUiState: MutableStateFlow<RoMembraneUiState>,
        linkedCekTdsSchedule: PerawatanItem?,
        namaPerawatan: String,
        statusLabel: String,
        diagnosisText: String,
        linkToSchedule: Boolean
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_membrane_save))
            return
        }
        val currentState = roMembraneUiState.value
        val result = currentState.result ?: return
        if (currentState.isSavedToHistory) return

        val catatan = RoMembraneCalculator.buildHistoryNote(
            result = result,
            statusLabel = statusLabel,
            diagnosisText = diagnosisText
        )
        val targetSchedule = if (linkToSchedule) linkedCekTdsSchedule else null
        sharedDeps.launchGuardedAction(scope, "Menyimpan hasil cek membran...") {
            val saved = sharedDeps.repository.recordLinkedOrStandalonePerawatanLog(
                targetScheduleSyncId = targetSchedule?.syncId,
                namaPerawatan = namaPerawatan,
                tanggalSelesai = System.currentTimeMillis(),
                catatan = catatan
            )
            if (saved) {
                roMembraneUiState.update { it.copy(isSavedToHistory = true) }
                if (targetSchedule != null) {
                    sharedDeps.showSnackbar(
                        sharedDeps.appString(R.string.msg_membrane_saved_with_schedule, targetSchedule.nama)
                    )
                } else {
                    sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_membrane_saved))
                }
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_membrane_save_failed))
            }
        }
    }

    fun recordQuickTdsFromDashboard(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        roMembraneUiState: MutableStateFlow<RoMembraneUiState>,
        roCalcPrefs: SharedPreferences,
        linkedCekTdsSchedule: PerawatanItem?,
        tdsBakuRaw: String,
        tdsJadiRaw: String,
        onCalculateHealth: () -> Unit,
        onSuccess: () -> Unit
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_membrane_save))
            return
        }
        val cleanBaku = tdsBakuRaw.trim()
        val cleanJadi = tdsJadiRaw.trim()
        val parsedJadi = RoMembraneCalculator.parseDecimalInput(cleanJadi, allowThousandsDot = true)
        val parsedBaku = if (cleanBaku.isNotEmpty()) {
            RoMembraneCalculator.parseDecimalInput(cleanBaku, allowThousandsDot = true)
        } else {
            null
        }
        if (parsedJadi == null || parsedJadi < 0.0 || (parsedBaku != null && (parsedBaku <= 0.0 || parsedJadi > parsedBaku))) {
            return
        }

        roMembraneUiState.update { state ->
            val next = state.copy(
                tdsBakuInput = if (parsedBaku != null) cleanBaku else state.tdsBakuInput,
                tdsJadiInput = cleanJadi,
                tdsBakuError = null,
                tdsJadiError = null,
                isSavedToHistory = false
            )
            RoAndCipStateHelper.persistRoMembraneConfig(roCalcPrefs, next)
            next
        }
        if (parsedBaku != null) {
            onCalculateHealth()
        }

        val jadiText = RoMembraneCalculator.formatDecimalId(parsedJadi, 1)
        val note = if (parsedBaku != null && parsedBaku > 0.0) {
            val rej = (((parsedBaku - parsedJadi) / parsedBaku) * 100.0).coerceIn(0.0, 100.0)
            val bakuText = RoMembraneCalculator.formatDecimalId(parsedBaku, 1)
            val rejText = RoMembraneCalculator.formatDecimalId(rej, 1)
            sharedDeps.appString(R.string.ro_tds_rejection_note_fmt, rejText, bakuText, jadiText)
        } else {
            sharedDeps.appString(R.string.ro_tds_ro_only_note_fmt, jadiText)
        }
        sharedDeps.launchGuardedAction(scope, sharedDeps.appString(R.string.msg_saving_tds_note)) {
            val saved = sharedDeps.repository.recordLinkedOrStandalonePerawatanLog(
                targetScheduleSyncId = linkedCekTdsSchedule?.syncId,
                namaPerawatan = linkedCekTdsSchedule?.nama ?: sharedDeps.appString(R.string.ro_tds_default_schedule_name),
                tanggalSelesai = System.currentTimeMillis(),
                catatan = note
            )
            if (saved) {
                onSuccess()
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.dashboard_quick_tds_saved_snackbar, jadiText))
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_membrane_save_failed))
            }
        }
    }

    fun saveCipDosageToHistory(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        cipCalculatorUiState: MutableStateFlow<CipCalculatorUiState>,
        linkedMembranSchedule: PerawatanItem?,
        namaPerawatan: String,
        modeShortLabel: String,
        housingLabel: String,
        linkToSchedule: Boolean
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_cip_save))
            return
        }
        val currentState = cipCalculatorUiState.value
        val result = currentState.result ?: return
        if (currentState.isSavedToHistory) return

        val biayaNominal = currentState.biayaInput.toLongOrNull()?.toDouble()?.coerceAtLeast(0.0) ?: 0.0
        val catatan = CipDosageCalculator.buildHistoryNote(
            result = result,
            modeShortLabel = modeShortLabel,
            housingLabel = housingLabel,
            extraNote = currentState.extraNoteInput,
            membraneBrandModel = currentState.activeMembraneBrandModel
        )
        val targetSchedule = if (linkToSchedule) linkedMembranSchedule else null
        sharedDeps.launchGuardedAction(scope, "Menyimpan riwayat pencucian membran (CIP)...") {
            val saved = sharedDeps.repository.recordLinkedOrStandalonePerawatanLog(
                targetScheduleSyncId = targetSchedule?.syncId,
                namaPerawatan = namaPerawatan,
                tanggalSelesai = System.currentTimeMillis(),
                catatan = catatan,
                biaya = biayaNominal
            )
            if (saved) {
                cipCalculatorUiState.update { it.copy(isSavedToHistory = true) }
                val scheduleSuffix = if (targetSchedule != null) {
                    sharedDeps.appString(R.string.msg_cip_schedule_suffix, targetSchedule.nama)
                } else {
                    ""
                }
                val msg = if (biayaNominal > 0.0) {
                    sharedDeps.appString(R.string.msg_cip_saved_with_cost, FormatUtils.formatRupiah(biayaNominal), scheduleSuffix)
                } else {
                    sharedDeps.appString(R.string.msg_cip_saved, scheduleSuffix)
                }
                sharedDeps.showSnackbar(msg)
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_cip_save_failed))
            }
        }
    }
}
