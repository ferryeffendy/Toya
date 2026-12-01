package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.repository.FirestoreQuotaCalculator
import com.example.data.repository.SuperAdminActivityStatus
import com.example.data.repository.SuperAdminDepotItem
import com.example.data.repository.SuperAdminDepotQuotaSummary
import com.example.data.repository.SuperAdminQuotaLevel
import com.example.data.repository.SuperAdminUserItem
import com.example.ui.icons.ArrowForwardIos
import com.example.ui.icons.CloudSync
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.LocationOn
import com.example.ui.icons.Phone
import com.example.ui.icons.Schedule
import com.example.ui.icons.Shield
import com.example.ui.icons.Storefront
import com.example.ui.screens.settings.SettingsIconSquircle
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaOperationalTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val idLocale = Locale.forLanguageTag("id-ID")

internal fun formatSuperAdminNumber(value: Number): String {
    return NumberFormat.getNumberInstance(idLocale).format(value)
}

internal fun formatSuperAdminDateTime(millis: Long?): String {
    if (millis == null || millis <= 0L) return "-"
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", idLocale)
    return sdf.format(Date(millis))
}

internal fun formatSuperAdminRelativeTime(context: Context, millis: Long?): String {
    if (millis == null || millis <= 0L) {
        return context.getString(R.string.super_admin_status_unknown)
    }
    val delta = (System.currentTimeMillis() - millis).coerceAtLeast(0L)
    val minutes = delta / 60_000L
    val hours = delta / 3_600_000L
    val days = delta / 86_400_000L
    return when {
        minutes < 2L -> context.getString(R.string.super_admin_time_just_now)
        minutes < 60L -> context.getString(R.string.super_admin_time_minutes_ago, minutes)
        hours < 24L -> context.getString(R.string.super_admin_time_hours_ago, hours)
        days <= 30L -> context.getString(R.string.super_admin_time_days_ago, days)
        else -> formatSuperAdminDateTime(millis)
    }
}

@Composable
internal fun quotaLevelColorPair(level: SuperAdminQuotaLevel): Pair<Color, Color> {
    val extendedColors = MaterialTheme.toyaColors
    return when (level) {
        SuperAdminQuotaLevel.SAFE -> extendedColors.successContainer to extendedColors.onSuccessContainer
        SuperAdminQuotaLevel.MODERATE -> extendedColors.infoContainer to extendedColors.onInfoContainer
        SuperAdminQuotaLevel.HEAVY -> extendedColors.warningContainer to extendedColors.onWarningContainer
        SuperAdminQuotaLevel.CRITICAL -> extendedColors.dangerContainer to extendedColors.onDangerContainer
    }
}

@Composable
internal fun quotaLevelAccentColor(level: SuperAdminQuotaLevel): Color {
    val extendedColors = MaterialTheme.toyaColors
    return when (level) {
        SuperAdminQuotaLevel.SAFE -> extendedColors.success
        SuperAdminQuotaLevel.MODERATE -> MaterialTheme.colorScheme.primary
        SuperAdminQuotaLevel.HEAVY -> extendedColors.warning
        SuperAdminQuotaLevel.CRITICAL -> extendedColors.danger
    }
}

@Composable
fun SuperAdminQuotaLevelBadge(
    level: SuperAdminQuotaLevel,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = quotaLevelColorPair(level)
    val accent = quotaLevelAccentColor(level)
    val labelRes = when (level) {
        SuperAdminQuotaLevel.SAFE -> R.string.super_admin_quota_level_safe
        SuperAdminQuotaLevel.MODERATE -> R.string.super_admin_quota_level_moderate
        SuperAdminQuotaLevel.HEAVY -> R.string.super_admin_quota_level_heavy
        SuperAdminQuotaLevel.CRITICAL -> R.string.super_admin_quota_level_critical
    }
    Surface(
        shape = RoundedCornerShape(ToyaRadius.pill),
        color = bg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Text(
            text = stringResource(labelRes),
            style = ToyaOperationalTypography.statusLabel.copy(
                fontSize = 11.sp,
                letterSpacing = 0.4.sp
            ),
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

/**
 * Kartu masuk Panel Super Admin pada halaman Pengaturan, selaras dengan tema Pure Azure & Leaf.
 */
@Composable
fun SuperAdminSettingsEntryCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.toyaColors
    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    Surface(
        shape = cardShape,
        color = extendedColors.heroCardSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .testTag("card_settings_super_admin")
            .pressClickEffect(
                role = Role.Button,
                onClickLabel = stringResource(R.string.settings_super_admin_title),
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pureAzureHeroWaves(MaterialTheme.colorScheme.primary)
                .heightIn(min = ToyaSize.touchTarget)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsIconSquircle(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_super_admin_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = extendedColors.pastelBlueCard,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
                    ) {
                        Text(
                            text = stringResource(R.string.settings_super_admin_badge),
                            style = ToyaOperationalTypography.statusLabel.copy(
                                fontSize = 10.5.sp,
                                letterSpacing = 0.5.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.settings_super_admin_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = IconixtoIcons.Linear.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
fun SuperAdminActivityBadge(
    status: SuperAdminActivityStatus,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.toyaColors
    val (bg, fg, border, labelRes) = when (status) {
        SuperAdminActivityStatus.ACTIVE_24H -> ActivityBadgeStyle(
            bg = extendedColors.successContainer,
            fg = extendedColors.onSuccessContainer,
            border = extendedColors.success.copy(alpha = 0.28f),
            labelRes = R.string.super_admin_status_active_24h
        )
        SuperAdminActivityStatus.ACTIVE_7D -> ActivityBadgeStyle(
            bg = extendedColors.infoContainer,
            fg = extendedColors.onInfoContainer,
            border = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
            labelRes = R.string.super_admin_status_active_7d
        )
        SuperAdminActivityStatus.INACTIVE -> ActivityBadgeStyle(
            bg = extendedColors.warningContainer,
            fg = extendedColors.onWarningContainer,
            border = extendedColors.warning.copy(alpha = 0.30f),
            labelRes = R.string.super_admin_status_inactive
        )
        SuperAdminActivityStatus.UNKNOWN -> ActivityBadgeStyle(
            bg = extendedColors.surfaceContainer,
            fg = MaterialTheme.colorScheme.onSurfaceVariant,
            border = MaterialTheme.colorScheme.outlineVariant,
            labelRes = R.string.super_admin_status_unknown
        )
    }
    Surface(
        shape = RoundedCornerShape(ToyaRadius.pill),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(fg, CircleShape)
            )
            Text(
                text = stringResource(labelRes),
                style = ToyaOperationalTypography.statusLabel.copy(fontSize = 11.5.sp),
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1
            )
        }
    }
}

private data class ActivityBadgeStyle(
    val bg: Color,
    val fg: Color,
    val border: Color,
    val labelRes: Int
)

/**
 * Kartu Depot Super Admin bergaya Pure Azure & Leaf, selaras dengan PelangganItemCard.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuperAdminDepotCard(
    item: SuperAdminDepotItem,
    quotaSummary: SuperAdminDepotQuotaSummary?,
    isLoadingQuota: Boolean,
    searchQuery: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extendedColors = MaterialTheme.toyaColors
    val displayName = item.depotName.ifBlank { stringResource(R.string.super_admin_unnamed_depot) }
    val monogram = remember(displayName) {
        val parts = displayName.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].take(1)}${parts[1].take(1)}".uppercase(Locale.ROOT)
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.ROOT)
            else -> "DP"
        }
    }
    val relativeActive = formatSuperAdminRelativeTime(context, item.lastActiveAtMillis)
    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    val isActive24h = item.activityStatus == SuperAdminActivityStatus.ACTIVE_24H

    Surface(
        shape = cardShape,
        color = extendedColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .testTag("super_admin_depot_card_${item.depotId}")
            .pressClickEffect(
                role = Role.Button,
                onClickLabel = displayName,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Baris 1: Avatar Monogram + Nama Depot + Owner + Badge Aktivitas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isActive24h) extendedColors.pastelBlueCard else extendedColors.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isActive24h) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = monogram,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isActive24h) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        HighlightedSearchText(
                            text = displayName,
                            query = searchQuery,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val ownerSubtitle = buildString {
                            if (item.ownerName.isNotBlank()) append(item.ownerName)
                            if (item.ownerEmail.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append(item.ownerEmail)
                            }
                        }.ifBlank { item.depotId }
                        HighlightedSearchText(
                            text = ownerSubtitle,
                            query = searchQuery,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                SuperAdminActivityBadge(status = item.activityStatus)
            }

            // Panel Recessed Kuota Firestore Per Depot
            Surface(
                shape = RoundedCornerShape(ToyaRadius.DEFAULT),
                color = extendedColors.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    when {
                        quotaSummary != null -> {
                            val levelAccent = quotaLevelAccentColor(quotaSummary.quotaLevel)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.CloudSync,
                                        contentDescription = null,
                                        tint = levelAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.super_admin_depot_quota_inline,
                                            formatSuperAdminNumber(quotaSummary.totalDocuments),
                                            FirestoreQuotaCalculator.formatBytes(quotaSummary.estimatedStorageBytes),
                                            formatSuperAdminNumber(quotaSummary.estimatedDailyReads)
                                        ),
                                        style = ToyaNumericTypography.chartAxis,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                SuperAdminQuotaLevelBadge(level = quotaSummary.quotaLevel)
                            }
                            val fillFraction = (quotaSummary.totalDocuments.toFloat() / 10_000f).coerceIn(0.04f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(ToyaRadius.pill))
                                    .background(extendedColors.waterTrack)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fillFraction)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(ToyaRadius.pill))
                                        .background(
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(levelAccent, levelAccent.copy(alpha = 0.72f))
                                            )
                                        )
                                )
                            }
                        }
                        isLoadingQuota -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.super_admin_depot_quota_loading),
                                    style = ToyaOperationalTypography.metaLabel,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        else -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.CloudSync,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.super_admin_depot_quota_tap),
                                        style = ToyaOperationalTypography.metaLabel,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = IconixtoIcons.Linear.ArrowForwardIos,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (item.address.isNotBlank() || item.phoneNumber.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.phoneNumber.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = item.phoneNumber,
                                style = ToyaOperationalTypography.metaLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    if (item.address.isNotBlank()) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            HighlightedSearchText(
                                text = item.address,
                                query = searchQuery,
                                style = ToyaOperationalTypography.metaLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SmallTagChip(
                    text = if (item.activeStaffCount > 0) {
                        stringResource(R.string.super_admin_staff_count_badge, item.activeStaffCount)
                    } else {
                        stringResource(R.string.super_admin_no_staff_badge)
                    },
                    highlight = item.activeStaffCount > 0
                )
                val isPro = item.subscriptionTier.equals("PRO", ignoreCase = true)
                SmallTagChip(
                    text = item.subscriptionTier,
                    containerColor = if (isPro) extendedColors.warningContainer else null,
                    contentColor = if (isPro) extendedColors.onWarningContainer else null,
                    borderColor = if (isPro) extendedColors.warning.copy(alpha = 0.30f) else null
                )
                if (item.appVersion.isNotBlank()) {
                    SmallTagChip(text = "v${item.appVersion}")
                }
                SmallTagChip(
                    text = stringResource(R.string.super_admin_last_active_label, relativeActive)
                )
            }
        }
    }
}

/**
 * Kartu Akun Pengguna Super Admin (Owner & Staff) bergaya Pure Azure & Leaf.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuperAdminUserCard(
    item: SuperAdminUserItem,
    latestDetectedVersion: String,
    searchQuery: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extendedColors = MaterialTheme.toyaColors
    val displayName = item.displayName.ifBlank { stringResource(R.string.super_admin_unnamed_user) }
    val monogram = remember(displayName) {
        val parts = displayName.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].take(1)}${parts[1].take(1)}".uppercase(Locale.ROOT)
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.ROOT)
            else -> "US"
        }
    }
    val isStaff = item.role.equals("STAFF", ignoreCase = true)
    val relativeActive = formatSuperAdminRelativeTime(context, item.lastActiveAtMillis)
    val isOutdated = latestDetectedVersion.isNotBlank() &&
        item.appVersion.isNotBlank() &&
        FirestoreQuotaCalculator.compareAppVersions(item.appVersion, latestDetectedVersion) < 0

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = extendedColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("super_admin_user_card_${item.uid}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isStaff) extendedColors.pastelGreenCard else extendedColors.pastelBlueCard,
                        border = BorderStroke(
                            1.dp,
                            if (isStaff) {
                                extendedColors.success.copy(alpha = 0.28f)
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                            }
                        ),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = monogram,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isStaff) {
                                    extendedColors.onSuccessContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        HighlightedSearchText(
                            text = displayName,
                            query = searchQuery,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        HighlightedSearchText(
                            text = item.email.ifBlank { item.uid },
                            query = searchQuery,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                SuperAdminActivityBadge(status = item.activityStatus)
            }

            if (item.depotName.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.sm),
                    color = extendedColors.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        HighlightedSearchText(
                            text = item.depotName,
                            query = searchQuery,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SmallTagChip(
                    text = stringResource(
                        if (isStaff) R.string.super_admin_role_staff else R.string.super_admin_role_owner
                    ),
                    containerColor = if (isStaff) extendedColors.pastelGreenCard else extendedColors.pastelBlueCard,
                    contentColor = if (isStaff) extendedColors.onSuccessContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                    borderColor = if (isStaff) {
                        extendedColors.success.copy(alpha = 0.25f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    }
                )
                SmallTagChip(text = item.subscriptionTier)
                if (item.appVersion.isNotBlank()) {
                    SmallTagChip(text = "v${item.appVersion}")
                }
                if (isOutdated) {
                    SmallTagChip(
                        text = stringResource(R.string.super_admin_outdated_badge),
                        containerColor = extendedColors.warningContainer,
                        contentColor = extendedColors.onWarningContainer,
                        borderColor = extendedColors.warning.copy(alpha = 0.32f)
                    )
                }
                SmallTagChip(
                    text = stringResource(R.string.super_admin_last_active_label, relativeActive)
                )
            }
        }
    }
}

@Composable
private fun SmallTagChip(
    text: String,
    highlight: Boolean = false,
    containerColor: Color? = null,
    contentColor: Color? = null,
    borderColor: Color? = null
) {
    val extendedColors = MaterialTheme.toyaColors
    val resolvedBg = containerColor ?: if (highlight) {
        extendedColors.pastelBlueCard
    } else {
        extendedColors.surfaceContainerLow
    }
    val resolvedFg = contentColor ?: if (highlight) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val resolvedBorder = borderColor ?: if (highlight) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    }

    Surface(
        shape = RoundedCornerShape(ToyaRadius.pill),
        color = resolvedBg,
        border = BorderStroke(1.dp, resolvedBorder)
    ) {
        Text(
            text = text,
            style = ToyaOperationalTypography.chipLabel,
            fontWeight = if (highlight || containerColor != null) FontWeight.Bold else FontWeight.Medium,
            color = resolvedFg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SuperAdminStatusStateCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = extendedColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ToyaIconBadge(
                containerColor = iconTint.copy(alpha = if (extendedColors.isDark) 0.18f else 0.11f),
                borderColor = iconTint,
                size = 52.dp
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 11.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_super_admin_retry")
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
internal fun SuperAdminLimitNoticeBanner(
    depotLimit: Int,
    userLimit: Int,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.DEFAULT),
        color = extendedColors.pastelBlueCard,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = IconixtoIcons.Linear.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.super_admin_limit_notice, depotLimit, userLimit),
                style = ToyaOperationalTypography.metaLabel,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
