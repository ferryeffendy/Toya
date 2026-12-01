package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Logout
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.RealtimeSyncState

/**
 * Header Beranda TOYA bergaya Kartu Kapsul Mengambang Bersih (Clean Pure Azure Frame):
 * - Kartu melayang putih bersih (adaptif Mode Gelap) dengan bingkai tipis biru azure dan bayangan lembut.
 * - Kiri: Lencana logo Santoya dengan titik indikator perawatan RO opsional, Nama Depot tebal di atas,
 *   dan tanggal/peran ringkas di bawahnya.
 * - Ketuk area identitas (khusus Pemilik) untuk membuka dialog pengeditan profil & kop struk depot.
 * - Kanan: Pil status sinkronisasi ringkas, tombol Pusat Bantuan (?), dan tombol Pengaturan / Keluar.
 */
@Composable
fun WaveHeader(
    title: String,
    subtitle: String,
    syncState: RealtimeSyncState,
    isKaryawan: Boolean,
    onSyncClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSignOutClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    maxContentWidth: Dp = ToyaBreakpoint.sheetMaxWidth,
    dateText: String = "",
    hasMaintenanceReminder: Boolean = false,
    onIdentityClick: (() -> Unit)? = null,
    onHelpClick: (() -> Unit)? = null,
    showHelpBadge: Boolean = false
) {
    val toyaColors = MaterialTheme.toyaColors
    val cardBorderColor = if (toyaColors.isDark) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.48f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)
    }
    val capsuleShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)

    val effectiveSubtitle = when {
        subtitle.isNotBlank() && dateText.isNotBlank() ->
            stringResource(R.string.dashboard_header_greeting_date_fmt, subtitle, dateText)
        dateText.isNotBlank() -> dateText
        else -> subtitle
    }
    val editProfileCd = stringResource(R.string.dashboard_header_edit_profile_cd)
    val maintenanceDueCd = stringResource(R.string.dashboard_header_maintenance_due_cd)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                horizontal = ToyaSpacing.pageHorizontal,
                vertical = if (isCompact) 3.dp else 4.dp
            )
    ) {
        Surface(
            shape = capsuleShape,
            color = toyaColors.heroCardSurface,
            border = BorderStroke(1.25.dp, cardBorderColor),
            shadowElevation = ToyaCardDefaults.heroElevation,
            modifier = Modifier
                .widthIn(max = maxContentWidth)
                .fillMaxWidth()
                .testTag("dashboard_wave_header")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (isCompact) 10.dp else 12.dp,
                        end = if (isCompact) 6.dp else 8.dp,
                        top = 3.dp,
                        bottom = 3.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val identityModifier = Modifier
                    .weight(1f)
                    .heightIn(min = ToyaSize.touchTarget)
                    .clip(RoundedCornerShape(ToyaRadius.md))
                    .then(
                        if (onIdentityClick != null) {
                            Modifier
                                .pressClickEffect(onClick = onIdentityClick)
                                .semantics(mergeDescendants = true) {
                                    this.contentDescription = if (effectiveSubtitle.isNotBlank()) {
                                        "$title, $effectiveSubtitle. $editProfileCd"
                                    } else {
                                        "$title. $editProfileCd"
                                    }
                                    this.role = Role.Button
                                }
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 2.dp, vertical = 2.dp)
                    .testTag("dashboard_header_identity_area")

                Row(
                    modifier = identityModifier,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val badgeSize = if (isCompact) 38.dp else 42.dp
                    val badgeShape = RoundedCornerShape(if (isCompact) 11.dp else 13.dp)

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(badgeSize)
                            .testTag("dashboard_header_hydro_badge")
                    ) {
                        Surface(
                            shape = badgeShape,
                            color = if (toyaColors.isDark) {
                                toyaColors.surfaceContainer
                            } else {
                                toyaColors.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = ToyaCardDefaults.borderWidth,
                                color = MaterialTheme.colorScheme.outlineVariant
                            ),
                            shadowElevation = 0.dp,
                            modifier = Modifier.size(badgeSize)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(if (isCompact) 5.dp else 6.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.logo_santoya),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        if (hasMaintenanceReminder) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.error,
                                border = BorderStroke(1.5.dp, toyaColors.heroCardSurface),
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-2).dp)
                                    .size(10.dp)
                                    .semantics {
                                        this.contentDescription = maintenanceDueCd
                                    }
                                    .testTag("dashboard_header_maintenance_dot")
                            ) {}
                        }
                    }

                    Spacer(modifier = Modifier.width(if (isCompact) 8.dp else 10.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        ToyaAdaptiveSingleLineText(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = if (isCompact) 17.sp else 19.sp,
                                lineHeight = if (isCompact) 21.sp else 23.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            minFontSize = 13.5.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { heading() }
                        )
                        if (effectiveSubtitle.isNotBlank()) {
                            Text(
                                text = effectiveSubtitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (isCompact) 11.5.sp else 12.sp,
                                    lineHeight = 15.sp
                                ),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("dashboard_header_date_subtitle")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    RealtimeSyncStatusPill(
                        syncState = syncState,
                        compact = true,
                        onClick = onSyncClick,
                        modifier = Modifier.testTag("dashboard_sync_pill")
                    )

                    if (onHelpClick != null) {
                        ToyaHelpCapsuleButton(
                            contentDescription = stringResource(R.string.help_button_cd),
                            onClick = onHelpClick,
                            onHeroSurface = true,
                            showBadgeDot = showHelpBadge,
                            badgeDescription = stringResource(R.string.help_badge_new_cd),
                            modifier = Modifier.testTag("dashboard_help_button")
                        )
                    }

                    val actionPillShape = RoundedCornerShape(ToyaRadius.pill)
                    if (!isKaryawan) {
                        val settingsCd = stringResource(R.string.dashboard_settings_cd)
                        ToyaSettingsCapsuleButton(
                            contentDescription = settingsCd,
                            onClick = onSettingsClick,
                            onHeroSurface = true,
                            modifier = Modifier.testTag("dashboard_settings_button")
                        )
                    } else if (onSignOutClick != null) {
                        val signOutCd = stringResource(R.string.dashboard_sign_out_cd)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .sizeIn(minWidth = ToyaSize.touchTarget, minHeight = ToyaSize.touchTarget)
                                .clip(actionPillShape)
                                .pressClickEffect(pressedScale = 0.92f, onClick = onSignOutClick)
                                .semantics(mergeDescendants = true) {
                                    this.contentDescription = signOutCd
                                    this.role = Role.Button
                                }
                                .testTag("dashboard_karyawan_sign_out_button")
                        ) {
                            Surface(
                                shape = actionPillShape,
                                color = MaterialTheme.colorScheme.errorContainer,
                                border = BorderStroke(
                                    ToyaCardDefaults.borderWidth,
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.42f)
                                ),
                                shadowElevation = 0.dp,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.Logout,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(ToyaIconSize.md)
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
