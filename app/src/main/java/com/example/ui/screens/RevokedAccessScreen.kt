package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.example.ui.icons.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.components.ToyaConfirmDialog
import com.example.ui.components.ToyaIconBadge
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors

/** Menahan UI selama data pemilik lama dihapus dari perangkat. */
@Composable
fun SessionPreparingDialog() {
    val toyaColors = MaterialTheme.toyaColors
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.xl),
                    color = toyaColors.sheetSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = stringResource(R.string.session_preparing_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.session_preparing_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Layar penuh yang tidak bisa ditutup ketika pemilik menonaktifkan akun karyawan.
 */
@Composable
fun RevokedAccessDialog(
    ownerEmail: String = "",
    onSignOut: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val toyaColors = MaterialTheme.toyaColors
    var showConfirmSignOutDialog by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.xl),
                    color = toyaColors.sheetSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ToyaIconBadge(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                            size = 60.dp,
                            cornerRadius = ToyaRadius.md
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Block,
                                contentDescription = null,
                                modifier = Modifier.size(ToyaIconSize.xl),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = stringResource(R.string.revoked_access_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.revoked_access_message),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (ownerEmail.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.depot_profile_owner_prefix, ownerEmail),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.md),
                            color = toyaColors.pastelBlueCard,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(ToyaIconSize.md)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.revoked_access_local_notice),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        Button(
                            onClick = { showConfirmSignOutDialog = true },
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_revoked_sign_out")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(ToyaIconSize.md)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.revoked_access_sign_out_button),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (showConfirmSignOutDialog) {
            ToyaConfirmDialog(
                title = stringResource(R.string.revoked_access_confirm_title),
                message = stringResource(R.string.revoked_access_confirm_message),
                confirmLabel = stringResource(R.string.revoked_access_confirm_button),
                isDestructive = true,
                icon = IconixtoIcons.Linear.Logout,
                confirmTestTag = "btn_confirm_revoked_sign_out",
                dismissTestTag = "btn_cancel_revoked_sign_out",
                onDismiss = { showConfirmSignOutDialog = false },
                onConfirm = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showConfirmSignOutDialog = false
                    onSignOut()
                }
            )
        }
    }
}

/**
 * Layar konfirmasi peran ketika akun Google baru login dan belum terdaftar di `staff_links` maupun `depots`.
 */
@Composable
fun RoleConfirmationDialog(
    userEmail: String,
    onRecheckStaffLink: ((Boolean) -> Unit) -> Unit,
    onConfirmAsOwner: () -> Unit,
    onSignOut: () -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    var isChecking by remember { mutableStateOf(false) }
    var showOwnerConfirmDialog by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.xl),
                    color = toyaColors.sheetSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ToyaIconBadge(
                            containerColor = toyaColors.pastelBlueCard,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                            size = 60.dp,
                            cornerRadius = ToyaRadius.md
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Info,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.role_confirm_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.role_confirm_subtitle, userEmail.ifBlank { "-" }),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(20.dp))

                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.lg),
                            color = toyaColors.pastelBlueCard,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.role_confirm_staff_card_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.role_confirm_staff_card_desc, userEmail.ifBlank { "-" }),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        if (!isChecking) {
                                            isChecking = true
                                            onRecheckStaffLink {
                                                isChecking = false
                                            }
                                        }
                                    },
                                    enabled = !isChecking,
                                    shape = RoundedCornerShape(ToyaRadius.pill),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = ToyaSize.touchTarget)
                                        .testTag("btn_role_recheck_staff")
                                ) {
                                    if (isChecking) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.role_confirm_btn_checking),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(R.string.role_confirm_btn_recheck),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        TextButton(
                            onClick = { showOwnerConfirmDialog = true },
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_role_choose_owner")
                        ) {
                            Text(
                                text = stringResource(R.string.role_confirm_owner_btn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        TextButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_role_sign_out")
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(ToyaIconSize.md),
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.role_confirm_sign_out_btn),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        if (showOwnerConfirmDialog) {
            ToyaConfirmDialog(
                title = stringResource(R.string.role_confirm_owner_dialog_title),
                message = stringResource(R.string.role_confirm_owner_dialog_msg, userEmail.ifBlank { "-" }),
                confirmLabel = stringResource(R.string.role_confirm_owner_dialog_confirm),
                icon = IconixtoIcons.Linear.Verified,
                confirmTestTag = "btn_confirm_role_owner",
                dismissTestTag = "btn_cancel_role_owner",
                onDismiss = { showOwnerConfirmDialog = false },
                onConfirm = {
                    showOwnerConfirmDialog = false
                    onConfirmAsOwner()
                }
            )
        }
    }
}
