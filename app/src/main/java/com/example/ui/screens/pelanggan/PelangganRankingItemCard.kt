package com.example.ui.screens.pelanggan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.entity.Pelanggan
import com.example.ui.components.HighlightedSearchText
import com.example.ui.components.HydroGalonIcon
import com.example.ui.components.ToyaAdaptiveCurrencyText
import com.example.ui.components.ToyaIconBadge
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.TrendingDown
import com.example.ui.icons.TrendingUp
import com.example.ui.icons.WorkspacePremium
import com.example.ui.theme.OnRankBronze
import com.example.ui.theme.OnRankGold
import com.example.ui.theme.OnRankSilver
import com.example.ui.theme.RankBronzeContainer
import com.example.ui.theme.RankGoldContainer
import com.example.ui.theme.RankSilverContainer
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.toyaColors
import com.example.util.CrmLoyaltyTier
import com.example.util.CrmOrderTrend
import com.example.util.CrmRankingSort
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.RankingPelangganEntry

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PelangganRankingItemCard(
    entry: RankingPelangganEntry,
    selectedSort: CrmRankingSort,
    searchQuery: String,
    kurirById: Map<Int, String>,
    fallbackAddress: String,
    onOpenDetail: (Pelanggan) -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    val rank = entry.rank
    val cust = entry.pelanggan
    val galonCount = entry.totalGalon
    val kurirName = cust.id_kurir_langganan?.let { kurirById[it] }
    val cleanAddr = remember(cust.alamat) {
        KaryawanScopeHelper.cleanPelangganAlamat(cust.alamat)
    }
    val subtitleLine = remember(cleanAddr, kurirName, fallbackAddress) {
        val baseAddr = cleanAddr.ifBlank { fallbackAddress }
        if (!kurirName.isNullOrBlank()) "$baseAddr • $kurirName" else baseAddr
    }

    val rankColor = when (rank) {
        1 -> toyaColors.rankGold
        2 -> toyaColors.rankSilver
        3 -> toyaColors.rankBronze
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = RoundedCornerShape(ToyaRadius.lg),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .clip(RoundedCornerShape(ToyaRadius.lg))
            .clickable(role = Role.Button) { onOpenDetail(cust) }
            .testTag("ranking_card_${cust.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (rank <= 3) {
                    val medalContainerColor = if (toyaColors.isDark) {
                        rankColor
                    } else {
                        when (rank) {
                            1 -> RankGoldContainer
                            2 -> RankSilverContainer
                            else -> RankBronzeContainer
                        }
                    }
                    val medalTextColor = when (rank) {
                        1 -> OnRankGold
                        2 -> OnRankSilver
                        else -> OnRankBronze
                    }
                    ToyaIconBadge(
                        containerColor = medalContainerColor,
                        borderColor = rankColor.copy(alpha = 0.55f),
                        size = 36.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        Text(
                            text = "#$rank",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = medalTextColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else {
                    ToyaIconBadge(
                        containerColor = toyaColors.surfaceContainerLow,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        size = 36.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        Text(
                            text = "#$rank",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    HighlightedSearchText(
                        text = cust.nama,
                        query = searchQuery,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    HighlightedSearchText(
                        text = subtitleLine,
                        query = searchQuery,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (selectedSort == CrmRankingSort.OMZET) {
                                stringResource(
                                    R.string.crm_ranking_order_galon_meta,
                                    entry.totalOrder,
                                    galonCount
                                )
                            } else {
                                stringResource(
                                    R.string.crm_ranking_order_omzet,
                                    entry.totalOrder,
                                    FormatUtils.formatRupiah(entry.totalOmzet)
                                )
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.loyaltyTier == CrmLoyaltyTier.VIP) {
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                color = toyaColors.warningContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.WorkspacePremium,
                                        contentDescription = null,
                                        tint = toyaColors.onWarningContainer,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.crm_loyalty_tier_vip),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = toyaColors.onWarningContainer,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        } else if (entry.loyaltyTier == CrmLoyaltyTier.RUTIN) {
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.xs),
                                color = toyaColors.successContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.crm_loyalty_tier_rutin),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = toyaColors.onSuccessContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        entry.averageIntervalDays?.let { avgDays ->
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.xs),
                                color = toyaColors.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = stringResource(R.string.crm_ranking_cycle_badge, avgDays),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (entry.orderTrend != CrmOrderTrend.STABLE) {
                            val isUp = entry.orderTrend == CrmOrderTrend.UP
                            Surface(
                                shape = RoundedCornerShape(ToyaRadius.xs),
                                color = if (isUp) {
                                    toyaColors.successContainer
                                } else {
                                    MaterialTheme.colorScheme.errorContainer
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isUp) {
                                            IconixtoIcons.Linear.TrendingUp
                                        } else {
                                            IconixtoIcons.Linear.TrendingDown
                                        },
                                        contentDescription = null,
                                        tint = if (isUp) {
                                            toyaColors.onSuccessContainer
                                        } else {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        },
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = if (isUp) {
                                            stringResource(R.string.crm_trend_up)
                                        } else {
                                            stringResource(R.string.crm_trend_down)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isUp) {
                                            toyaColors.onSuccessContainer
                                        } else {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        },
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(ToyaRadius.sm),
                color = toyaColors.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.wrapContentWidth()
            ) {
                if (selectedSort == CrmRankingSort.OMZET) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        ToyaAdaptiveCurrencyText(
                            amount = entry.totalOmzet,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            minFontSize = 12.sp
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        HydroGalonIcon(
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.crm_ranking_galon_badge, galonCount),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ToyaNumericFontFamily,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
