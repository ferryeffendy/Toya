package com.example.ui.screens.pelanggan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.entity.Pelanggan
import com.example.ui.components.ToyaAdaptiveCurrencyText
import com.example.ui.components.ToyaIconBadge
import com.example.ui.components.pureAzureHeroWaves
import com.example.ui.icons.EmojiEvents
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.WorkspacePremium
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.CrmRankingSort
import com.example.util.RankingPelangganEntry

/**
 * Pure Azure & Leaf Top-3 Loyalty Podium Showcase Hero Card untuk Tab Ranking Pelanggan.
 * Menampilkan peringkat #2 (kiri), #1 (tengah tertinggi dengan ikon mahkota), dan #3 (kanan),
 * masing-masing dapat diketuk untuk membuka Detail Pelanggan.
 */
@Composable
internal fun PelangganRankingPodiumHeroCard(
    topThree: List<RankingPelangganEntry>,
    selectedSort: CrmRankingSort,
    vipCount: Int,
    onOpenDetail: (Pelanggan) -> Unit,
    modifier: Modifier = Modifier
) {
    if (topThree.size < 3) return
    val toyaColors = MaterialTheme.toyaColors
    val first = topThree[0]
    val second = topThree[1]
    val third = topThree[2]

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.heroCardSurface,
        border = BorderStroke(
            ToyaCardDefaults.borderWidth,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        ),
        shadowElevation = ToyaCardDefaults.heroElevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("ranking_podium_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pureAzureHeroWaves(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = toyaColors.rankGoldContainer,
                        borderColor = toyaColors.rankGold.copy(alpha = 0.45f),
                        size = 34.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.EmojiEvents,
                            contentDescription = null,
                            tint = toyaColors.onRankGold,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.crm_ranking_podium_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (vipCount > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    HeroStatusChip(
                        label = stringResource(R.string.crm_ranking_podium_vip_badge, vipCount),
                        containerColor = toyaColors.warningContainer,
                        contentColor = toyaColors.onWarningContainer,
                        icon = IconixtoIcons.Linear.WorkspacePremium
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                PodiumSpotCard(
                    entry = second,
                    rank = 2,
                    selectedSort = selectedSort,
                    medalContainer = toyaColors.rankSilverContainer,
                    medalText = toyaColors.onRankSilver,
                    accentBorder = toyaColors.rankSilver.copy(alpha = 0.55f),
                    isWinner = false,
                    onClick = { onOpenDetail(second.pelanggan) },
                    modifier = Modifier.weight(1f)
                )
                PodiumSpotCard(
                    entry = first,
                    rank = 1,
                    selectedSort = selectedSort,
                    medalContainer = toyaColors.rankGoldContainer,
                    medalText = toyaColors.onRankGold,
                    accentBorder = toyaColors.rankGold.copy(alpha = 0.65f),
                    isWinner = true,
                    onClick = { onOpenDetail(first.pelanggan) },
                    modifier = Modifier.weight(1.12f)
                )
                PodiumSpotCard(
                    entry = third,
                    rank = 3,
                    selectedSort = selectedSort,
                    medalContainer = toyaColors.rankBronzeContainer,
                    medalText = toyaColors.onRankBronze,
                    accentBorder = toyaColors.rankBronze.copy(alpha = 0.55f),
                    isWinner = false,
                    onClick = { onOpenDetail(third.pelanggan) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PodiumSpotCard(
    entry: RankingPelangganEntry,
    rank: Int,
    selectedSort: CrmRankingSort,
    medalContainer: Color,
    medalText: Color,
    accentBorder: Color,
    isWinner: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val initials = remember(entry.pelanggan.nama) { customerInitials(entry.pelanggan.nama) }
    val cardShape = RoundedCornerShape(ToyaRadius.lg)

    Surface(
        shape = cardShape,
        color = if (isWinner) {
            toyaColors.surfaceContainerLowest
        } else {
            toyaColors.surfaceContainerLow
        },
        border = BorderStroke(if (isWinner) 1.5.dp else 1.dp, accentBorder),
        shadowElevation = if (isWinner) ToyaCardDefaults.elevation else 0.dp,
        modifier = modifier
            .clip(cardShape)
            .pressClickEffect(onClick = onClick)
            .testTag("ranking_podium_spot_$rank")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 8.dp,
                    vertical = if (isWinner) 12.dp else 9.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = medalContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (isWinner) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.WorkspacePremium,
                            contentDescription = null,
                            tint = medalText,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ToyaNumericFontFamily,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = medalText,
                        maxLines = 1
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = medalContainer.copy(alpha = if (isWinner) 0.9f else 0.65f),
                border = BorderStroke(1.5.dp, accentBorder),
                modifier = Modifier.size(if (isWinner) 44.dp else 36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = initials,
                        style = if (isWinner) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = medalText
                    )
                }
            }

            Text(
                text = entry.pelanggan.nama,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            if (selectedSort == CrmRankingSort.OMZET) {
                ToyaAdaptiveCurrencyText(
                    amount = entry.totalOmzet,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    minFontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = stringResource(R.string.crm_ranking_podium_galon_short, entry.totalGalon),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }

            if (isWinner) {
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}
