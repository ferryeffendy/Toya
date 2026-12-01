package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.entity.Kurir
import com.example.data.entity.Pelanggan
import com.example.data.entity.Produk
import com.example.data.entity.TransaksiDetail
import com.example.ui.components.ContactDeveloperBottomSheet
import com.example.ui.components.DepotProfileEditSheet
import com.example.ui.components.ImportJsonDialog
import com.example.ui.components.SuperAdminSettingsEntryCard
import com.example.ui.screens.settings.SettingsAboutCard
import com.example.ui.screens.settings.SettingsAppearanceCard
import com.example.ui.screens.settings.SettingsBackupCard
import com.example.ui.screens.settings.SettingsConfirmationDialog
import com.example.ui.screens.settings.SettingsIdentityHeroCard
import com.example.ui.screens.settings.SettingsOperationsCard
import com.example.ui.screens.settings.SettingsPrivacyPolicyDialog
import com.example.ui.screens.settings.SettingsSectionTitle
import com.example.ui.screens.settings.SettingsSignOutButton
import com.example.ui.screens.settings.SettingsSignOutDialog
import com.example.ui.screens.settings.SettingsSupportCard
import com.example.ui.screens.settings.SettingsSyncCard
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaSpacing
import com.example.util.DeveloperSupportFormatter
import com.example.util.ExportHelper
import com.example.util.GoogleSignInHelper
import com.example.util.SuperAdminConfig
import com.example.util.SupportCategory
import com.example.viewmodel.PelangganViewModel
import com.example.viewmodel.PerawatanViewModel
import com.example.viewmodel.ToyaScreen
import com.example.viewmodel.ToyaViewModel
import com.example.viewmodel.TransaksiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun SettingsScreen(
    viewModel: ToyaViewModel,
    pelangganViewModel: PelangganViewModel,
    transaksiViewModel: TransaksiViewModel,
    perawatanViewModel: PerawatanViewModel,
    pelangganList: List<Pelanggan>? = null,
    transaksiList: List<TransaksiDetail>? = null,
    produkList: List<Produk>? = null,
    kurirList: List<Kurir>? = null,
    isOfflineMode: Boolean = false,
    onExitOfflineToAuth: () -> Unit = {},
    onGoogleLinked: () -> Unit = {},
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isKaryawan by viewModel.isKaryawan.collectAsStateWithLifecycle()
    if (isKaryawan) return

    val vmPelangganList by pelangganViewModel.allPelanggan.collectAsStateWithLifecycle()
    val vmTransaksiList by transaksiViewModel.allTransaksi.collectAsStateWithLifecycle()
    val vmProdukList by viewModel.allProduk.collectAsStateWithLifecycle()
    val vmKurirList by viewModel.allKurir.collectAsStateWithLifecycle()
    val effectivePelangganList = pelangganList ?: vmPelangganList
    val effectiveTransaksiList = transaksiList ?: vmTransaksiList
    val effectiveProdukList = produkList ?: vmProdukList
    val effectiveKurirList = kurirList ?: vmKurirList

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val credentialManager = remember { CredentialManager.create(context) }
    val coroutineScope = rememberCoroutineScope()

    var showImportDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showExitOfflineDialog by remember { mutableStateOf(false) }
    var showResetOfflineDialog by remember { mutableStateOf(false) }
    var isLinkingGoogle by remember { mutableStateOf(false) }
    var showRestoreCloudDialog by remember { mutableStateOf(false) }
    var showForcePushCloudDialog by remember { mutableStateOf(false) }
    var showRestoreAutoBackupDialog by remember { mutableStateOf(false) }
    var showDepotProfileSheet by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showContactDeveloperSheet by remember { mutableStateOf(false) }
    var selectedContactCategory by remember { mutableStateOf(SupportCategory.BUG) }

    val depotProfile by viewModel.depotProfile.collectAsStateWithLifecycle()
    val hasPendingProfileSync by viewModel.hasPendingProfileSync.collectAsStateWithLifecycle()
    val isBusyAction by viewModel.isBusyAction.collectAsStateWithLifecycle()
    val isSyncingCloud by viewModel.isSyncingCloud.collectAsStateWithLifecycle()
    val activeSyncPushMode by viewModel.activeSyncPushMode.collectAsStateWithLifecycle()
    val cloudSyncError by viewModel.cloudSyncError.collectAsStateWithLifecycle()
    val lastSyncSummary by viewModel.lastSyncSummary.collectAsStateWithLifecycle()
    val syncState by viewModel.realtimeSyncState.collectAsStateWithLifecycle()
    val appPreferences by viewModel.appPreferences.collectAsStateWithLifecycle()
    val perawatanEvaluations by perawatanViewModel.allPerawatanEvaluations.collectAsStateWithLifecycle()

    val currentUser = remember(isOfflineMode) { if (isOfflineMode) null else Firebase.auth.currentUser }
    val isSuperAdmin = remember(isOfflineMode, currentUser?.email, currentUser?.isEmailVerified) {
        !isOfflineMode && SuperAdminConfig.isSuperAdminUser(currentUser)
    }
    val isOwnerProfile = !isKaryawan && depotProfile.isOwnerRole()
    val perawatanDueCount = remember(perawatanEvaluations) {
        perawatanEvaluations.count { it.isReminderDue }
    }
    val autoBackupInfo = remember(effectiveTransaksiList.size, effectivePelangganList.size) {
        ExportHelper.getAutoBackupInfo(context)
    }

    val triggerSignOut: () -> Unit = {
        if (isOfflineMode) showExitOfflineDialog = true else showSignOutDialog = true
    }

    val identitySection: @Composable () -> Unit = {
        SettingsIdentityHeroCard(
            profile = depotProfile,
            accountName = currentUser?.displayName,
            accountEmail = currentUser?.email,
            isOfflineMode = isOfflineMode,
            hasPendingProfileSync = hasPendingProfileSync,
            pelangganCount = effectivePelangganList.size,
            produkCount = effectiveProdukList.size,
            transaksiCount = effectiveTransaksiList.size,
            onEditDepotProfile = { showDepotProfileSheet = true },
            onCopyProfile = { summaryText ->
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                if (clipboard != null) {
                    clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.settings_section_identity), summaryText))
                    viewModel.showSnackbar(context.getString(R.string.depot_profile_copied_snackbar))
                }
            },
            onSignOutClick = triggerSignOut
        )
    }

    val superAdminSection: @Composable () -> Unit = {
        Column {
            SettingsSectionTitle(stringResource(R.string.settings_section_super_admin))
            Spacer(modifier = Modifier.height(10.dp))
            SuperAdminSettingsEntryCard(
                onClick = { viewModel.navigateTo(ToyaScreen.SUPER_ADMIN) }
            )
        }
    }

    val operationsSection: @Composable () -> Unit = {
        Column {
            SettingsSectionTitle(stringResource(R.string.settings_section_depot))
            Spacer(modifier = Modifier.height(10.dp))
            SettingsOperationsCard(
                produkCount = effectiveProdukList.size,
                kurirCount = effectiveKurirList.size,
                perawatanTotalCount = perawatanEvaluations.size,
                perawatanDueCount = perawatanDueCount,
                onOpenProduk = { viewModel.navigateTo(ToyaScreen.PRODUK) },
                onOpenKurir = { viewModel.navigateTo(ToyaScreen.KURIR) },
                onOpenPerawatan = { viewModel.navigateTo(ToyaScreen.PERAWATAN) }
            )
        }
    }

    val appearanceSection: @Composable () -> Unit = {
        Column {
            SettingsSectionTitle(stringResource(R.string.settings_section_appearance))
            Spacer(modifier = Modifier.height(10.dp))
            SettingsAppearanceCard(
                selectedMode = appPreferences.themeMode,
                onSelectMode = { mode -> viewModel.setThemeMode(mode) }
            )
        }
    }

    val syncSection: @Composable () -> Unit = {
        Column {
            SettingsSectionTitle(stringResource(R.string.settings_section_sync))
            Spacer(modifier = Modifier.height(10.dp))
            SettingsSyncCard(
                syncState = syncState,
                isOfflineMode = isOfflineMode,
                isSyncingCloud = isSyncingCloud,
                activeSyncPushMode = activeSyncPushMode,
                cloudSyncError = cloudSyncError,
                lastSyncSummary = lastSyncSummary,
                isLinkingGoogle = isLinkingGoogle,
                hasActiveUser = currentUser != null,
                onRetryPendingQueue = { viewModel.retryPendingSyncNow() },
                onRetrySyncError = {
                    val uid = currentUser?.uid
                    if (!uid.isNullOrBlank()) {
                        viewModel.clearCloudSyncError()
                        viewModel.syncToCloud(context, uid)
                    }
                },
                onConnectGoogle = {
                    GoogleSignInHelper.signIn(
                        context = context,
                        credentialManager = credentialManager,
                        coroutineScope = coroutineScope,
                        onLoadingChange = { isLinkingGoogle = it },
                        onSuccess = onGoogleLinked,
                        onError = { msg -> viewModel.showSnackbar(msg) }
                    )
                },
                onExitOfflineClick = { showExitOfflineDialog = true },
                onResetOfflineClick = { showResetOfflineDialog = true },
                onBackupToCloud = {
                    val uid = currentUser?.uid
                    if (!uid.isNullOrBlank()) {
                        viewModel.syncToCloud(context, uid)
                    }
                },
                onRestoreFromCloudClick = { showRestoreCloudDialog = true },
                onForcePushAllClick = { showForcePushCloudDialog = true },
                onRetryFailedItems = if (!isOfflineMode && syncState.failedCount > 0) {
                    { viewModel.retryFailedSyncItems() }
                } else null,
                onDismissFailedItems = if (!isOfflineMode && syncState.failedCount > 0) {
                    { viewModel.dismissFailedSyncItems() }
                } else null
            )
        }
    }

    val backupSection: @Composable () -> Unit = {
        Column {
            SettingsSectionTitle(stringResource(R.string.settings_section_backup))
            Spacer(modifier = Modifier.height(10.dp))
            SettingsBackupCard(
                autoBackupInfo = autoBackupInfo,
                onExportJson = {
                    viewModel.exportFullBackupJson(
                        context = context,
                        pelangganOverride = pelangganList,
                        transaksiOverride = transaksiList,
                        produkOverride = produkList,
                        kurirOverride = kurirList
                    )
                },
                onExportCsv = {
                    viewModel.exportAllDataCsv(
                        context = context,
                        transaksiOverride = transaksiList,
                        pelangganOverride = pelangganList
                    )
                },
                onImportJsonClick = { showImportDialog = true },
                onRestoreAutoBackupClick = { showRestoreAutoBackupDialog = true }
            )
        }
    }

    val supportSection: @Composable () -> Unit = {
        Column {
            SettingsSectionTitle(stringResource(R.string.settings_section_support))
            Spacer(modifier = Modifier.height(10.dp))
            SettingsSupportCard(
                onOpenContactDeveloper = { category ->
                    selectedContactCategory = category
                    showContactDeveloperSheet = true
                },
                onCopyDeveloperEmail = { email ->
                    DeveloperSupportFormatter.copyToClipboard(
                        context = context,
                        label = context.getString(R.string.settings_contact_developer),
                        text = email
                    )
                    viewModel.showSnackbar(context.getString(R.string.contact_dev_email_copied))
                },
                onOpenHelpCenter = {
                    viewModel.navigateTo(ToyaScreen.HELP_CENTER)
                }
            )
        }
    }

    val aboutSection: @Composable () -> Unit = {
        Column {
            SettingsSectionTitle(stringResource(R.string.settings_section_about))
            Spacer(modifier = Modifier.height(10.dp))
            SettingsAboutCard(
                isOfflineMode = isOfflineMode,
                hasActiveUser = currentUser != null,
                onOpenPrivacyPolicy = { showPrivacyPolicyDialog = true },
                onDeleteAccountClick = { showDeleteAccountDialog = true }
            )
        }
    }

    val signOutSection: @Composable () -> Unit = {
        SettingsSignOutButton(
            onClick = triggerSignOut,
            modifier = Modifier.padding(top = 4.dp)
        )
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTwoColumnLayout = maxWidth >= ToyaBreakpoint.mediumMax
        if (isTwoColumnLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                    .padding(horizontal = ToyaSpacing.pageHorizontal)
                    .verticalScroll(rememberScrollState())
                    .padding(top = ToyaSpacing.pageTop, bottom = ToyaSpacing.listBottom),
                horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.lg),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    identitySection()
                    if (isSuperAdmin) {
                        superAdminSection()
                    }
                    operationsSection()
                    appearanceSection()
                    aboutSection()
                    signOutSection()
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    syncSection()
                    backupSection()
                    supportSection()
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = ToyaBreakpoint.mediumMax)
                    .padding(horizontal = ToyaSpacing.pageHorizontal)
                    .testTag("settings_list"),
                contentPadding = PaddingValues(top = ToyaSpacing.pageTop, bottom = ToyaSpacing.listBottom),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item(key = "settings_identity", contentType = "settings_section") { identitySection() }
                if (isSuperAdmin) {
                    item(key = "settings_super_admin", contentType = "settings_section") { superAdminSection() }
                }
                item(key = "settings_operations", contentType = "settings_section") { operationsSection() }
                item(key = "settings_sync", contentType = "settings_section") { syncSection() }
                item(key = "settings_backup", contentType = "settings_section") { backupSection() }
                item(key = "settings_appearance", contentType = "settings_section") { appearanceSection() }
                item(key = "settings_support", contentType = "settings_section") { supportSection() }
                item(key = "settings_about", contentType = "settings_section") { aboutSection() }
                item(key = "settings_sign_out", contentType = "settings_section") { signOutSection() }
            }
        }
    }

    if (showImportDialog) {
        ImportJsonDialog(
            onDismiss = { showImportDialog = false },
            onImportJson = { jsonStr -> viewModel.importJsonData(jsonStr) }
        )
    }

    if (showSignOutDialog) {
        SettingsSignOutDialog(
            syncState = syncState,
            onDismiss = { showSignOutDialog = false },
            onExportEmergencyBackup = { viewModel.exportEmergencyBackupJson(context) },
            onFlushPendingBeforeSignOut = { onDone -> viewModel.flushPendingBeforeSignOut(onDone) },
            onFlushFailedMessage = { remaining ->
                viewModel.showSnackbar(context.getString(R.string.sign_out_flush_failed_snackbar, remaining))
            },
            onConfirmSignOut = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showSignOutDialog = false
                onSignOut()
            }
        )
    }

    if (showExitOfflineDialog) {
        SettingsConfirmationDialog(
            title = stringResource(R.string.offline_exit_dialog_title),
            message = stringResource(R.string.offline_exit_dialog_msg),
            confirmText = stringResource(R.string.offline_exit_dialog_confirm),
            confirmTag = "btn_confirm_exit_offline",
            dismissTag = "btn_cancel_exit_offline",
            onConfirm = {
                showExitOfflineDialog = false
                onExitOfflineToAuth()
            },
            onDismiss = { showExitOfflineDialog = false }
        )
    }

    if (showResetOfflineDialog) {
        SettingsConfirmationDialog(
            title = stringResource(R.string.offline_reset_dialog_title),
            message = stringResource(R.string.offline_reset_dialog_msg),
            confirmText = stringResource(R.string.action_delete),
            confirmTag = "btn_confirm_reset_offline",
            dismissTag = "btn_cancel_reset_offline",
            isDestructive = true,
            onConfirm = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showResetOfflineDialog = false
                onSignOut()
            },
            onDismiss = { showResetOfflineDialog = false }
        )
    }

    if (showRestoreCloudDialog) {
        SettingsConfirmationDialog(
            title = stringResource(R.string.settings_sync_restore_dialog_title),
            message = stringResource(R.string.settings_sync_restore_dialog_msg),
            confirmText = stringResource(R.string.settings_sync_btn_restore),
            confirmTag = "btn_confirm_restore_cloud",
            dismissTag = "btn_cancel_restore_cloud",
            onConfirm = {
                showRestoreCloudDialog = false
                val uid = currentUser?.uid
                if (!uid.isNullOrBlank()) {
                    viewModel.restoreFromCloud(context, uid)
                }
            },
            onDismiss = { showRestoreCloudDialog = false }
        )
    }

    if (showForcePushCloudDialog) {
        SettingsConfirmationDialog(
            title = stringResource(R.string.sync_force_push_dialog_title),
            message = stringResource(R.string.sync_force_push_dialog_msg),
            confirmText = stringResource(R.string.sync_force_push_dialog_confirm),
            confirmTag = "btn_confirm_force_push_cloud",
            dismissTag = "btn_cancel_force_push_cloud",
            onConfirm = {
                showForcePushCloudDialog = false
                val uid = currentUser?.uid
                if (!uid.isNullOrBlank()) {
                    viewModel.forcePushAllLocalToCloud(context, uid)
                }
            },
            onDismiss = { showForcePushCloudDialog = false }
        )
    }

    if (showRestoreAutoBackupDialog) {
        SettingsConfirmationDialog(
            title = stringResource(R.string.settings_backup_dialog_auto_title),
            message = stringResource(R.string.settings_backup_dialog_auto_msg),
            confirmText = stringResource(R.string.settings_backup_dialog_auto_confirm),
            confirmTag = "btn_confirm_restore_auto_backup",
            dismissTag = "btn_cancel_restore_auto_backup",
            onConfirm = {
                showRestoreAutoBackupDialog = false
                val autoJson = ExportHelper.readAutoBackupJson(context)
                if (autoJson != null) {
                    viewModel.importJsonData(autoJson)
                } else {
                    viewModel.showSnackbar(context.getString(R.string.import_dialog_read_error))
                }
            },
            onDismiss = { showRestoreAutoBackupDialog = false }
        )
    }

    if (showDepotProfileSheet) {
        DepotProfileEditSheet(
            profile = depotProfile,
            isOwner = isOwnerProfile,
            isSaving = isBusyAction,
            onDismiss = { showDepotProfileSheet = false },
            onSave = { owner, depot, phone, addr, footer ->
                viewModel.saveDepotProfile(
                    ownerName = owner,
                    depotName = depot,
                    phoneNumber = phone,
                    address = addr,
                    receiptFooter = footer,
                    onComplete = { ok ->
                        if (ok) {
                            showDepotProfileSheet = false
                        }
                    }
                )
            }
        )
    }

    if (showPrivacyPolicyDialog) {
        SettingsPrivacyPolicyDialog(
            onDismiss = { showPrivacyPolicyDialog = false }
        )
    }

    if (showDeleteAccountDialog) {
        SettingsConfirmationDialog(
            title = stringResource(R.string.delete_account_dialog_title),
            message = stringResource(R.string.delete_account_dialog_msg),
            confirmText = stringResource(R.string.delete_account_confirm_btn),
            confirmTag = "btn_confirm_delete_account",
            dismissTag = "btn_cancel_delete_account",
            isDestructive = true,
            onConfirm = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showDeleteAccountDialog = false
                viewModel.deleteAccountAndData(
                    onComplete = { ok ->
                        if (ok) {
                            onSignOut()
                        }
                    },
                    onReauthRequired = {
                        GoogleSignInHelper.signIn(
                            context = context,
                            credentialManager = credentialManager,
                            coroutineScope = coroutineScope,
                            onLoadingChange = {},
                            onSuccess = {
                                coroutineScope.launch {
                                    runCatching {
                                        Firebase.auth.currentUser?.delete()?.await()
                                    }
                                    runCatching {
                                        Firebase.auth.signOut()
                                    }
                                    viewModel.showSnackbar(context.getString(R.string.delete_account_success_msg))
                                    onSignOut()
                                }
                            },
                            onError = {
                                onSignOut()
                            }
                        )
                    }
                )
            },
            onDismiss = { showDeleteAccountDialog = false }
        )
    }

    if (showContactDeveloperSheet) {
        ContactDeveloperBottomSheet(
            initialCategory = selectedContactCategory,
            depotProfile = depotProfile,
            isOfflineMode = isOfflineMode,
            syncState = syncState,
            onShowSnackbar = { msg -> viewModel.showSnackbar(msg) },
            onDismiss = { showContactDeveloperSheet = false }
        )
    }
}
