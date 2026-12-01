package com.example.ui.screens.pelanggan

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.HydroExpenseFlowIcon
import com.example.ui.components.ToyaAdaptiveCurrencyText
import com.example.ui.components.ToyaIconBadge
import com.example.ui.components.pureAzureHeroWaves
import com.example.ui.icons.HourglassEmpty
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.People
import com.example.ui.icons.Schedule
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.CrmJadwalDailySummary

internal fun customerInitials(name: String): String {
    val parts = name.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].take(1)}${parts[1].take(1)}".uppercase()
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "P"
    }
}

/**
 * Pure Azure & Leaf Overview Hero Card untuk Tab Semua Pelanggan:
 * menyajikan ringkasan aktif, total piutang kasbon (pintasan 1-ketuk ke tab Kasbon),
 * dan jadwal perlu follow-up (pintasan 1-ketuk ke tab Jadwal).
 */
@Composable
internal fun PelangganOverviewHeroCard(
    activeCount: Int,
    kasbonCustomerCount: Int,
    totalPiutang: Double,
    pendingJadwalCount: Int,
    specialPriceCount: Int,
    noPhoneCount: Int,
    onJumpToKasbon: () -> Unit,
    onJumpToJadwal: () -> Unit,
    onFilterNoPhone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)

    Surface(
        shape = cardShape,
        color = toyaColors.heroCardSurface,
        border = BorderStroke(
            ToyaCardDefaults.borderWidth,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        ),
        shadowElevation = ToyaCardDefaults.heroElevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pelanggan_overview_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pureAzureHeroWaves(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        size = 38.dp,
                        cornerRadius = ToyaRadius.md
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Bulk.People,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.pelanggan_overview_title),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        AnimatedContent(
                            targetState = activeCount,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "pelanggan_active_count"
                        ) { count ->
                            Text(
                                text = stringResource(R.string.pelanggan_kasbon_customer_count, count),
                                style = MaterialTheme.typography.titleMedium.copy(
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

                Spacer(modifier = Modifier.width(8.dp))

                when {
                    noPhoneCount > 0 -> {
                        HeroStatusChip(
                            label = stringResource(R.string.pelanggan_overview_no_phone_pill, noPhoneCount),
                            containerColor = toyaColors.warningContainer,
                            contentColor = toyaColors.onWarningContainer,
                            onClick = onFilterNoPhone,
                            testTag = "btn_overview_filter_no_phone"
                        )
                    }
                    specialPriceCount > 0 -> {
                        HeroStatusChip(
                            label = stringResource(R.string.pelanggan_overview_special_price_pill, specialPriceCount),
                            containerColor = toyaColors.infoContainer,
                            contentColor = toyaColors.onInfoContainer
                        )
                    }
                    else -> {
                        HeroStatusChip(
                            label = stringResource(R.string.pelanggan_overview_all_complete),
                            containerColor = toyaColors.successContainer,
                            contentColor = toyaColors.onSuccessContainer
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Tile 1: Total Piutang Kasbon (tappable -> tab Kasbon)
                val hasDebt = totalPiutang > 0.0
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.md),
                    color = if (hasDebt) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    } else {
                        toyaColors.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (hasDebt) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.22f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .weight(1.15f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(RoundedCornerShape(ToyaRadius.md))
                        .pressClickEffect(onClick = onJumpToKasbon)
                        .testTag("overview_tile_kasbon")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.pelanggan_overview_piutang_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasDebt) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (kasbonCustomerCount > 0) {
                                Text(
                                    text = stringResource(R.string.pelanggan_overview_count_suffix, kasbonCustomerCount),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ToyaNumericFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        ToyaAdaptiveCurrencyText(
                            amount = totalPiutang.coerceAtLeast(0.0),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (hasDebt) MaterialTheme.colorScheme.error else toyaColors.success,
                            minFontSize = 12.sp
                        )
                    }
                }

                // Tile 2: Jadwal Follow-Up (tappable -> tab Jadwal)
                val hasPending = pendingJadwalCount > 0
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.md),
                    color = if (hasPending) {
                        toyaColors.warningContainer.copy(alpha = 0.55f)
                    } else {
                        toyaColors.successContainer.copy(alpha = 0.5f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (hasPending) {
                            toyaColors.warning.copy(alpha = 0.25f)
                        } else {
                            toyaColors.success.copy(alpha = 0.22f)
                        }
                    ),
                    modifier = Modifier
                        .weight(0.85f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(RoundedCornerShape(ToyaRadius.md))
                        .pressClickEffect(onClick = onJumpToJadwal)
                        .testTag("overview_tile_jadwal")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.pelanggan_overview_jadwal_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasPending) {
                                toyaColors.onWarningContainer
                            } else {
                                toyaColors.onSuccessContainer
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (hasPending) {
                                stringResource(R.string.pelanggan_overview_jadwal_pending, pendingJadwalCount)
                            } else {
                                stringResource(R.string.pelanggan_overview_jadwal_done)
                            },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (hasPending) {
                                toyaColors.onWarningContainer
                            } else {
                                toyaColors.onSuccessContainer
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pure Azure Wave Hero Card untuk Tab Kasbon Pelanggan:
 * menampilkan Total Piutang Aktif (AnimatedContent), jumlah pelanggan berpiutang,
 * total nota belum lunas, dan rata-rata piutang per pelanggan.
 */
@Composable
internal fun PelangganKasbonHeroCard(
    totalPiutang: Double,
    customerCount: Int,
    totalUnpaidNotes: Int,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val avgPerCustomer = if (customerCount > 0) totalPiutang / customerCount else 0.0

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.heroCardSurface,
        border = BorderStroke(
            ToyaCardDefaults.borderWidth,
            MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
        ),
        shadowElevation = ToyaCardDefaults.heroElevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("kasbon_summary_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pureAzureHeroWaves(MaterialTheme.colorScheme.error)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.25f),
                        size = 38.dp,
                        cornerRadius = ToyaRadius.md
                    ) {
                        HydroExpenseFlowIcon(
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.pelanggan_kasbon_total_piutang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                HeroStatusChip(
                    label = stringResource(R.string.pelanggan_kasbon_customer_count, customerCount),
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            }

            AnimatedContent(
                targetState = totalPiutang,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
                label = "kasbon_total_piutang"
            ) { amount ->
                ToyaAdaptiveCurrencyText(
                    amount = amount,
                    style = ToyaNumericTypography.kpiLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.error,
                    minFontSize = 18.sp,
                    opticalPrefixSplit = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecessedMetricMiniTile(
                    label = stringResource(R.string.pelanggan_kasbon_total_notes_label),
                    value = stringResource(R.string.pelanggan_kasbon_total_notes_value, totalUnpaidNotes),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.md),
                    color = toyaColors.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.pelanggan_kasbon_avg_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        ToyaAdaptiveCurrencyText(
                            amount = avgPerCustomer,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            minFontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pure Azure & Leaf Progress Hero Card untuk Tab Jadwal CRM:
 * menampilkan progres harian follow-up, estimasi potensi galon, dan tombol filter cepat
 * untuk segmen Terlambat vs Hari Ini / Besok.
 */
@Composable
internal fun PelangganJadwalHeroCard(
    summary: CrmJadwalDailySummary,
    onSelectOverdue: () -> Unit,
    onSelectDueSoon: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val total = summary.totalJadwalCount.coerceAtLeast(1)
    val rawProgress = (summary.contactedCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "jadwal_progress"
    )
    val progressPct = (rawProgress * 100f).toInt().coerceIn(0, 100)
    val isAllDone = summary.uncontactedCount == 0 && summary.totalJadwalCount > 0
    val accentTint = if (isAllDone) toyaColors.success else MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.heroCardSurface,
        border = BorderStroke(
            ToyaCardDefaults.borderWidth,
            accentTint.copy(alpha = 0.22f)
        ),
        shadowElevation = ToyaCardDefaults.heroElevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("jadwal_progress_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pureAzureHeroWaves(accentTint)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = if (isAllDone) toyaColors.successContainer else MaterialTheme.colorScheme.primaryContainer,
                        borderColor = accentTint.copy(alpha = 0.25f),
                        size = 38.dp,
                        cornerRadius = ToyaRadius.md
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Bulk.Schedule,
                            contentDescription = null,
                            tint = accentTint,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.crm_jadwal_hero_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.crm_jadwal_hero_progress_ratio,
                                summary.contactedCount,
                                summary.totalJadwalCount
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (summary.estimatedPotentialGallons > 0) {
                    HeroStatusChip(
                        label = stringResource(
                            R.string.crm_jadwal_potential_galon,
                            summary.estimatedPotentialGallons
                        ),
                        containerColor = toyaColors.pastelBlueCard,
                        contentColor = toyaColors.onPastelCard,
                        testTag = "jadwal_potential_galon_badge"
                    )
                }
            }

            // Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (summary.uncontactedCount > 0) {
                            stringResource(
                                R.string.crm_jadwal_summary_pending,
                                summary.uncontactedCount,
                                summary.totalJadwalCount
                            )
                        } else {
                            stringResource(R.string.crm_jadwal_summary_done, summary.totalJadwalCount)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isAllDone) toyaColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.crm_jadwal_hero_progress_pct, progressPct),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = accentTint,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(ToyaRadius.pill))
                        .background(toyaColors.surfaceContainerLow)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress.coerceAtLeast(if (summary.contactedCount > 0) 0.04f else 0f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(ToyaRadius.pill))
                            .background(accentTint)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroFilterMetricPill(
                    label = stringResource(R.string.crm_jadwal_hero_overdue_pill, summary.overdueCount),
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.24f),
                    onClick = onSelectOverdue,
                    modifier = Modifier.weight(1f)
                )
                HeroFilterMetricPill(
                    label = stringResource(R.string.crm_jadwal_hero_duesoon_pill, summary.dueSoonCount),
                    containerColor = toyaColors.warningContainer.copy(alpha = 0.72f),
                    contentColor = toyaColors.onWarningContainer,
                    borderColor = toyaColors.warning.copy(alpha = 0.25f),
                    onClick = onSelectDueSoon,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Pure Azure Win-Back Summary Hero Card untuk Tab Pelanggan Pasif.
 */
@Composable
internal fun PelangganPasifHeroCard(
    daysThreshold: Long,
    totalPasif: Int,
    churnRiskCount: Int,
    contactedCount: Int,
    onSelectChurnRisk: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val accentTint = if (churnRiskCount > 0) toyaColors.warning else MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.heroCardSurface,
        border = BorderStroke(
            ToyaCardDefaults.borderWidth,
            accentTint.copy(alpha = 0.22f)
        ),
        shadowElevation = ToyaCardDefaults.heroElevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("pasif_summary_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pureAzureHeroWaves(accentTint)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = toyaColors.warningContainer,
                        borderColor = toyaColors.warning.copy(alpha = 0.28f),
                        size = 38.dp,
                        cornerRadius = ToyaRadius.md
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Bulk.HourglassEmpty,
                            contentDescription = null,
                            tint = toyaColors.onWarningContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.crm_pasif_hero_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                HeroStatusChip(
                    label = stringResource(R.string.crm_pasif_hero_threshold_pill, daysThreshold),
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecessedMetricMiniTile(
                    label = stringResource(R.string.crm_pasif_hero_total_label),
                    value = "$totalPasif",
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.md),
                    color = if (churnRiskCount > 0) {
                        toyaColors.warningContainer.copy(alpha = 0.65f)
                    } else {
                        toyaColors.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (churnRiskCount > 0) toyaColors.warning.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(ToyaRadius.md))
                        .pressClickEffect(onClick = onSelectChurnRisk)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.crm_pasif_hero_churn_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (churnRiskCount > 0) toyaColors.onWarningContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$churnRiskCount",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (churnRiskCount > 0) toyaColors.onWarningContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(ToyaRadius.md),
                    color = if (contactedCount > 0) {
                        toyaColors.successContainer.copy(alpha = 0.55f)
                    } else {
                        toyaColors.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (contactedCount > 0) toyaColors.success.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.crm_pasif_hero_contacted_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (contactedCount > 0) toyaColors.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$contactedCount",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (contactedCount > 0) toyaColors.onSuccessContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HeroStatusChip(
    label: String,
    containerColor: Color,
    contentColor: Color,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    testTag: String? = null
) {
    val shape = RoundedCornerShape(ToyaRadius.pill)
    val baseMod = Modifier
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        .clip(shape)
        .then(
            if (onClick != null) {
                Modifier.clickable(role = Role.Button, onClick = onClick)
            } else {
                Modifier
            }
        )
    Surface(
        shape = shape,
        color = containerColor,
        modifier = baseMod
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ToyaNumericFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun HeroFilterMetricPill(
    label: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(ToyaRadius.pill)
    Surface(
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 36.dp)
            .clip(shape)
            .pressClickEffect(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ToyaNumericFontFamily,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecessedMetricMiniTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaRadius.md),
        color = toyaColors.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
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
