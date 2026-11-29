package com.example.viewmodel

import android.app.Application
import android.content.Context
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.Kurir
import com.example.data.entity.Produk
import com.example.util.AppLogger
import com.example.util.SyncSummary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Delegasi operasi akun, profil depot, master data Produk & Kurir, serta sinkronisasi cloud manual
 * untuk [ToyaViewModel] agar ViewModel utama tetap ringkas dan modular.
 */
internal object ToyaViewModelOperationsDelegate {

    fun deleteAccountAndData(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        onComplete: (Boolean) -> Unit = {},
        onReauthRequired: (() -> Unit)? = null
    ) {
        val currentUser = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        }
        val uid = currentUser?.uid ?: sharedDeps._activeAuthUid.value.orEmpty()
        sharedDeps.launchGuardedAction(
            scope,
            sharedDeps.appString(R.string.delete_account_progress_msg)
        ) {
            val res = sharedDeps.syncEngine.deleteCloudAccountAndLocalData(uid)
            if (res.isFailure) {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.delete_account_error_msg))
                onComplete(false)
                return@launchGuardedAction
            }
            sharedDeps._activeAuthUid.value = null
            sharedDeps._currentUserEmail.value = null
            sharedDeps.resetToDashboard()
            var authDeleted = true
            try {
                currentUser?.delete()?.await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                authDeleted = false
                AppLogger.w("ToyaViewModel", "FirebaseAuth user.delete membutuhkan re-auth: ${e.message}")
            }
            try {
                Firebase.auth.signOut()
            } catch (_: Exception) {
            }
            if (authDeleted) {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.delete_account_success_msg))
                onComplete(true)
            } else {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.delete_account_reauth_required_msg))
                if (onReauthRequired != null) {
                    onReauthRequired.invoke()
                } else {
                    onComplete(true)
                }
            }
        }
    }

    fun saveDepotProfile(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        ownerName: String,
        depotName: String,
        phoneNumber: String,
        address: String,
        receiptFooter: String,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.depot_profile_owner_only_error))
            onComplete?.invoke(false)
            return
        }
        val cleanOwner = ownerName.trim()
        if (cleanOwner.isEmpty()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.depot_profile_owner_required))
            onComplete?.invoke(false)
            return
        }
        sharedDeps.launchGuardedAction(scope, sharedDeps.appString(R.string.depot_profile_saving)) {
            val res = sharedDeps.syncEngine.saveDepotProfile(
                ownerName = cleanOwner,
                depotName = depotName.trim(),
                phoneNumber = phoneNumber.trim(),
                address = address.trim(),
                receiptFooter = receiptFooter.trim()
            )
            res.onSuccess { updated ->
                sharedDeps.refreshReceiptDialogForProfile(updated)
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.depot_profile_save_success))
                onComplete?.invoke(true)
            }.onFailure {
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.depot_profile_save_error))
                onComplete?.invoke(false)
            }
        }
    }

    fun quickSaveDepotProfile(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        depotName: String,
        address: String,
        phoneNumber: String,
        onComplete: (DepotProfile) -> Unit
    ) {
        val current = sharedDeps.depotProfile.value
        val cleanDepotName = depotName.trim()
        val cleanAddress = address.trim()
        val cleanPhone = DepotProfile.normalizePhoneInput(phoneNumber).ifBlank { current.phoneNumber }
        if (sharedDeps.isUserKaryawan()) {
            onComplete(current)
            return
        }
        val uid = try {
            Firebase.auth.currentUser?.uid
        } catch (_: Exception) {
            null
        } ?: current.uid

        val immediateUpdated = sharedDeps.syncEngine.profileStore.saveOwnerEdit(
            uid = uid,
            ownerName = current.effectiveOwnerName(),
            depotName = cleanDepotName,
            phoneNumber = cleanPhone,
            address = cleanAddress,
            receiptFooter = current.receiptFooter
        )
        sharedDeps.refreshReceiptDialogForProfile(immediateUpdated)
        onComplete(immediateUpdated)

        scope.launch {
            sharedDeps.syncEngine.saveDepotProfile(
                ownerName = immediateUpdated.effectiveOwnerName(),
                depotName = cleanDepotName,
                phoneNumber = cleanPhone,
                address = cleanAddress,
                receiptFooter = immediateUpdated.receiptFooter
            )
        }
        sharedDeps.showSnackbar(sharedDeps.appString(R.string.depot_profile_save_success))
    }

    fun addProduk(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        nama: String,
        harga: Double
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_produk))
            return
        }
        if (nama.isBlank() || harga <= 0) return
        sharedDeps.launchGuardedAction(scope, sharedDeps.appString(R.string.msg_adding_produk)) {
            sharedDeps.repository.insertProduk(
                Produk(
                    nama_produk = nama.trim().take(120),
                    harga = harga
                )
            )
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_produk_added, nama.trim()))
        }
    }

    fun updateProduk(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        produk: Produk
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_produk))
            return
        }
        sharedDeps.launchGuardedAction(scope, sharedDeps.appString(R.string.msg_updating_produk)) {
            sharedDeps.repository.updateProduk(produk.copy(nama_produk = produk.nama_produk.trim().take(120)))
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_produk_updated, produk.nama_produk))
        }
    }

    fun deleteProduk(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        produk: Produk
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_produk))
            return
        }
        sharedDeps.launchGuardedAction(scope, sharedDeps.appString(R.string.msg_deleting_produk)) {
            try {
                sharedDeps.notifyProdukDeleted(produk.id)
                sharedDeps.repository.deleteProduk(produk)
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_produk_deleted, produk.nama_produk))
            } catch (e: Exception) {
                AppLogger.w("ToyaViewModel", "Failed to delete produk", e)
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.error_delete_local))
            }
        }
    }

    fun addKurir(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        nama: String,
        komisi: Double,
        email: String = "",
        aksesAktif: Boolean = true
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_kurir))
            return
        }
        val trimmedNama = nama.trim().take(120)
        if (trimmedNama.isBlank()) return
        val normalizedEmail = email.trim().lowercase()
        if (sharedDeps.isOwnerEmail(normalizedEmail)) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_email_cannot_be_staff))
            return
        }
        sharedDeps.launchGuardedAction(scope, sharedDeps.appString(R.string.msg_adding_kurir)) {
            if (normalizedEmail.isNotBlank()) {
                val duplicateExists = sharedDeps.db.kurirDao().getAllOnce().any { existing ->
                    !existing.isDeleted && existing.email.trim().lowercase() == normalizedEmail
                }
                if (duplicateExists) {
                    sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_kurir_email_duplicate))
                    return@launchGuardedAction
                }
            }
            sharedDeps.repository.insertKurir(
                Kurir(
                    nama = trimmedNama,
                    komisi_per_galon = komisi,
                    email = normalizedEmail,
                    akses_aktif = aksesAktif,
                    skema_komisi = "TETAP",
                    aturan_komisi = ""
                )
            )
            sharedDeps.syncEngine.syncStaffLinksNow()
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_kurir_added, trimmedNama))
        }
    }

    fun updateKurir(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        kurir: Kurir
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_kurir))
            return
        }
        val normalizedEmail = kurir.email.trim().lowercase()
        if (sharedDeps.isOwnerEmail(normalizedEmail)) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_email_cannot_be_staff))
            return
        }
        sharedDeps.launchGuardedAction(scope, sharedDeps.appString(R.string.msg_updating_kurir)) {
            if (normalizedEmail.isNotBlank()) {
                val duplicateExists = sharedDeps.db.kurirDao().getAllOnce().any { existing ->
                    !existing.isDeleted && existing.id != kurir.id && existing.email.trim().lowercase() == normalizedEmail
                }
                if (duplicateExists) {
                    sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_kurir_email_duplicate))
                    return@launchGuardedAction
                }
            }
            sharedDeps.repository.updateKurir(
                kurir.copy(
                    nama = kurir.nama.trim().take(120),
                    email = normalizedEmail
                )
            )
            sharedDeps.syncEngine.syncStaffLinksNow()
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_customer_updated, kurir.nama))
        }
    }

    fun deleteKurir(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        kurir: Kurir
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_kurir))
            return
        }
        sharedDeps.launchGuardedAction(scope, sharedDeps.appString(R.string.msg_deleting_kurir)) {
            sharedDeps.repository.deleteKurir(kurir)
            sharedDeps.syncEngine.syncStaffLinksNow()
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_kurir_deleted, kurir.nama))
        }
    }

    fun runCloudSync(
        app: Application,
        context: Context,
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope,
        isSyncingCloud: MutableStateFlow<Boolean>,
        activeSyncPushMode: MutableStateFlow<Boolean?>,
        cloudSyncError: MutableStateFlow<String?>,
        lastSyncSummary: MutableStateFlow<SyncSummary?>,
        pushLocalFirst: Boolean,
        forceReenqueueAll: Boolean = false
    ) {
        if (isSyncingCloud.value) return
        isSyncingCloud.value = true
        activeSyncPushMode.value = pushLocalFirst
        cloudSyncError.value = null
        sharedDeps.setBusyOverlay(
            isBusy = true,
            message = when {
                forceReenqueueAll -> context.getString(R.string.sync_force_push_progress)
                pushLocalFirst -> context.getString(R.string.sync_push_progress)
                else -> context.getString(R.string.sync_pull_progress)
            }
        )
        scope.launch {
            try {
                val res = sharedDeps.syncEngine.forceSyncNow(
                    pushLocalFirst = pushLocalFirst,
                    forceReenqueueAll = forceReenqueueAll
                )
                res.onSuccess { summary ->
                    lastSyncSummary.value = summary
                    cloudSyncError.value = null
                    val message = when {
                        forceReenqueueAll -> context.getString(
                            R.string.sync_force_push_success_snackbar,
                            summary.pelangganCount,
                            summary.transaksiCount
                        )
                        pushLocalFirst -> context.getString(
                            R.string.sync_push_success_snackbar,
                            summary.pelangganCount,
                            summary.transaksiCount
                        )
                        else -> context.getString(
                            R.string.sync_pull_success_snackbar,
                            summary.pelangganCount,
                            summary.transaksiCount
                        )
                    }
                    sharedDeps.showSnackbar(message)
                }.onFailure { err ->
                    val errText = ToyaViewModelSupport.mapOnlineError(app, err)
                    cloudSyncError.value = errText
                    sharedDeps.showSnackbar(errText)
                }
            } catch (e: Exception) {
                AppLogger.w("ToyaViewModel", "Manual cloud sync failed", e)
                val errText = ToyaViewModelSupport.mapOnlineError(app, e)
                cloudSyncError.value = errText
                sharedDeps.showSnackbar(errText)
            } finally {
                sharedDeps.setBusyOverlay(false, null)
                activeSyncPushMode.value = null
                isSyncingCloud.value = false
            }
        }
    }

    fun deleteAllData(
        sharedDeps: ToyaSharedDependencies,
        scope: CoroutineScope
    ) {
        if (sharedDeps.isUserKaryawan()) {
            sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_owner_only_wipe_all))
            return
        }
        sharedDeps.launchGuardedAction(scope, sharedDeps.appString(R.string.msg_wiping_local)) {
            try {
                sharedDeps.repository.deleteAllLocalData()
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.msg_all_local_wiped))
            } catch (e: Exception) {
                AppLogger.w("ToyaViewModel", "Failed to delete all local data", e)
                sharedDeps.showSnackbar(sharedDeps.appString(R.string.error_delete_local))
            }
        }
    }
}
