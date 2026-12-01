package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.ui.icons.ArrowForwardIos
import com.example.ui.icons.EmojiEvents
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Inventory2
import com.example.ui.icons.LocationOn
import com.example.ui.icons.PictureAsPdf
import com.example.ui.icons.Share
import com.example.ui.icons.TableView
import com.example.ui.icons.WorkspacePremium
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.ProductSalesSummary
import com.example.util.RankingEntryUi
import com.example.util.RankingSortMode

/**
 * Kartu Volume & Omzet per Produk bergaya Pure Azure & Toska dengan lencana peringkat,
 * harga rata-rata per galon, bar kontribusi gradien Azure → Toska, serta tap-to-filter ke Tab Transaksi.
 */
@Composable
fun LaporanProductBreakdownCard(
    products: List<ProductSalesSummary>,
    onProductClick: (ProductSalesSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    if (products.isEmpty()) return
    val toyaColors = MaterialTheme.toyaColors
    var showAllProducts by remember(products) { mutableStateOf(false) }
    val displayedProducts = if (showAllProducts) products else products.take(5)
    val maxGalon = remember(products) { products.maxOfOrNull { it.totalGalon }?.coerceAtLeast(1) ?: 1 }

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("card_laporan_product_breakdown")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ToyaIconBadge(
                    containerColor = toyaColors.successContainer,
                    borderColor = toyaColors.success.copy(alpha = 0.24f),
                    size = 40.dp,
                    cornerRadius = ToyaRadius.sm
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.Inventory2,
                        contentDescription = null,
                        tint = toyaColors.success,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.laporan_product_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                displayedProducts.forEachIndexed { idx, prod ->
                    val progress = (prod.totalGalon.toFloat() / maxGalon.toFloat()).coerceIn(0.04f, 1f)
                    val avgPrice = if (prod.totalGalon > 0) prod.totalOmzet / prod.totalGalon.toDouble() else 0.0
                    val itemShape = RoundedCornerShape(ToyaRadius.lg)
                    Surface(
                        shape = itemShape,
                        color = toyaColors.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (idx == 0) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(itemShape)
                            .pressClickEffect(pressedScale = 0.985f) { onProductClick(prod) }
                            .testTag("item_laporan_product_$idx")
                    ) {
                        Column(modifier = Modifier.padding(13.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    ToyaIconBadge(
                                        containerColor = if (idx == 0) toyaColors.pastelBlueCard else toyaColors.surfaceContainerLowest,
                                        borderColor = if (idx == 0) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        size = 38.dp,
                                        cornerRadius = ToyaRadius.sm
                                    ) {
                                        ProdukCategoryIcon(
                                            namaProduk = prod.namaProduk,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = prod.namaProduk,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (avgPrice > 0.0) {
                                                Text(
                                                    text = stringResource(
                                                        R.string.laporan_product_avg_price_fmt,
                                                        FormatUtils.formatRupiah(avgPrice)
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = ToyaNumericFontFamily,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Text(
                                            text = stringResource(
                                                R.string.laporan_product_item_meta,
                                                FormatUtils.formatNumber(prod.totalGalon),
                                                FormatUtils.formatNumber(prod.totalTransaksi)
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        modifier = Modifier.widthIn(max = 132.dp)
                                    ) {
                                        ToyaAdaptiveCurrencyText(
                                            amount = prod.totalOmzet,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = ToyaNumericFontFamily,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            minFontSize = 12.sp,
                                            textAlign = TextAlign.End
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(ToyaRadius.pill),
                                            color = toyaColors.pastelBlueCard
                                        ) {
                                            Text(
                                                text = FormatUtils.formatPercent(prod.sharePercent),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = ToyaNumericFontFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = IconixtoIcons.Linear.ArrowForwardIos,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            LaporanGradientProgressBar(
                                progress = progress,
                                startColor = MaterialTheme.colorScheme.primary,
                                endColor = toyaColors.waterCyan,
                                trackColor = toyaColors.waterTrack,
                                height = 6.dp
                            )
                        }
                    }
                }
            }

            if (products.size > 5) {
                Spacer(modifier = Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = { showAllProducts = !showAllProducts },
                    shape = RoundedCornerShape(ToyaRadius.pill),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.pastelBlueCard,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ToyaSize.touchTarget)
                        .testTag("btn_toggle_all_products")
                ) {
                    Text(
                        text = if (showAllProducts) {
                            stringResource(R.string.laporan_show_top_5)
                        } else {
                            stringResource(R.string.laporan_show_all_count, products.size)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Kartu Peringkat Penjualan per Wilayah & Kurir bergaya Pure Azure & Toska
 * dengan Top-3 Podium Showcase saat >= 3 entri, sortir Galon/Omzet,
 * dan aksi ketuk untuk menyaring Tab Transaksi.
 */
@Composable
fun LaporanSalesRankingCard(
    rankingTabIndex: Int,
    onSelectRankingTab: (Int) -> Unit,
    rankingSortMode: RankingSortMode,
    onSelectSortMode: (RankingSortMode) -> Unit,
    showAllRanking: Boolean,
    onToggleShowAll: () -> Unit,
    rankedDesaEntries: List<RankingEntryUi>,
    rankedKurirEntries: List<RankingEntryUi>,
    onEntryClick: (RankingEntryUi) -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val isKurirTab = rankingTabIndex == 1
    val activeEntries = if (!isKurirTab) rankedDesaEntries else rankedKurirEntries
    val activityUnit = stringResource(
        if (!isKurirTab) R.string.laporan_ranking_unit_tx else R.string.laporan_ranking_unit_kirim
    )
    val unitCategoryLabel = stringResource(
        if (!isKurirTab) R.string.laporan_ranking_cat_wilayah else R.string.laporan_ranking_cat_kurir
    )

    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ToyaIconBadge(
                    containerColor = toyaColors.rankGoldContainer,
                    borderColor = toyaColors.rankGold.copy(alpha = 0.42f),
                    size = 40.dp,
                    cornerRadius = ToyaRadius.sm
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.EmojiEvents,
                        contentDescription = null,
                        tint = toyaColors.onRankGold,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.laporan_ranking_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToyaFilterPill(
                    label = stringResource(R.string.laporan_ranking_tab_wilayah, rankedDesaEntries.size),
                    selected = rankingTabIndex == 0,
                    onClick = { onSelectRankingTab(0) },
                    leadingIcon = IconixtoIcons.Linear.LocationOn,
                    centerContent = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chip_ranking_wilayah")
                )
                ToyaFilterPill(
                    label = stringResource(R.string.laporan_ranking_tab_kurir, rankedKurirEntries.size),
                    selected = rankingTabIndex == 1,
                    onClick = { onSelectRankingTab(1) },
                    centerContent = true,
                    leadingIconContent = {
                        HydroCourierWaveIcon(
                            tint = if (rankingTabIndex == 1) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chip_ranking_kurir")
                )
            }

            if (activeEntries.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.laporan_sort_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isGalonSort = rankingSortMode == RankingSortMode.GALON
                        ToyaFilterPill(
                            label = stringResource(R.string.laporan_sort_galon),
                            selected = isGalonSort,
                            onClick = { onSelectSortMode(RankingSortMode.GALON) },
                            centerContent = true,
                            leadingIconContent = {
                                HydroGalonIcon(
                                    tint = if (isGalonSort) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chip_sort_ranking_galon")
                        )
                        val isOmzetSort = rankingSortMode == RankingSortMode.OMZET
                        ToyaFilterPill(
                            label = stringResource(R.string.laporan_sort_omzet),
                            selected = isOmzetSort,
                            onClick = { onSelectSortMode(RankingSortMode.OMZET) },
                            centerContent = true,
                            leadingIconContent = {
                                HydroReportChartIcon(
                                    tint = if (isOmzetSort) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chip_sort_ranking_omzet")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            if (activeEntries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.laporan_empty_title),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            } else {
                val showPodium = activeEntries.size >= 3
                val displayedEntries = if (showAllRanking) activeEntries else activeEntries.take(5)
                val listEntries = if (showPodium) displayedEntries.drop(3) else displayedEntries
                val startRank = if (showPodium) 4 else 1

                Column(
                    modifier = Modifier.animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showPodium) {
                        LaporanRankingPodiumRow(
                            first = activeEntries[0],
                            second = activeEntries[1],
                            third = activeEntries[2],
                            sortMode = rankingSortMode,
                            onEntryClick = onEntryClick
                        )
                    }

                    listEntries.forEachIndexed { index, entry ->
                        LaporanSalesRankingItemCard(
                            rank = startRank + index,
                            entry = entry,
                            activityUnit = activityUnit,
                            sortMode = rankingSortMode,
                            showCommission = isKurirTab,
                            onClick = { onEntryClick(entry) }
                        )
                    }

                    if (showAllRanking && activeEntries.size > 5) {
                        val totalGalonTab = activeEntries.sumOf { it.totalGalon }
                        val totalOmzetTab = activeEntries.sumOf { it.totalPendapatan }
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.lg),
                            color = toyaColors.pastelBlueCard,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.laporan_ranking_total_footer,
                                        activeEntries.size,
                                        unitCategoryLabel,
                                        FormatUtils.formatNumber(totalGalonTab)
                                    ),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = ToyaNumericFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                ToyaAdaptiveCurrencyText(
                                    amount = totalOmzetTab,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = ToyaNumericFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    minFontSize = 12.sp,
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                    }

                    if (activeEntries.size > 5) {
                        FilledTonalButton(
                            onClick = onToggleShowAll,
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = toyaColors.pastelBlueCard,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = ToyaSize.touchTarget)
                                .testTag("btn_toggle_all_ranking")
                        ) {
                            Text(
                                text = if (showAllRanking) {
                                    stringResource(R.string.laporan_show_top_5)
                                } else {
                                    stringResource(R.string.laporan_show_all_count, activeEntries.size)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LaporanRankingPodiumRow(
    first: RankingEntryUi,
    second: RankingEntryUi,
    third: RankingEntryUi,
    sortMode: RankingSortMode,
    onEntryClick: (RankingEntryUi) -> Unit
) {
    val toyaColors = MaterialTheme.toyaColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        LaporanPodiumSpot(
            entry = second,
            rank = 2,
            sortMode = sortMode,
            medalBg = toyaColors.rankSilverContainer,
            medalText = toyaColors.onRankSilver,
            accentBorder = toyaColors.rankSilver.copy(alpha = 0.55f),
            isWinner = false,
            onClick = { onEntryClick(second) },
            modifier = Modifier.weight(1f)
        )
        LaporanPodiumSpot(
            entry = first,
            rank = 1,
            sortMode = sortMode,
            medalBg = toyaColors.rankGoldContainer,
            medalText = toyaColors.onRankGold,
            accentBorder = toyaColors.rankGold.copy(alpha = 0.70f),
            isWinner = true,
            onClick = { onEntryClick(first) },
            modifier = Modifier.weight(1.12f)
        )
        LaporanPodiumSpot(
            entry = third,
            rank = 3,
            sortMode = sortMode,
            medalBg = toyaColors.rankBronzeContainer,
            medalText = toyaColors.onRankBronze,
            accentBorder = toyaColors.rankBronze.copy(alpha = 0.55f),
            isWinner = false,
            onClick = { onEntryClick(third) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun LaporanPodiumSpot(
    entry: RankingEntryUi,
    rank: Int,
    sortMode: RankingSortMode,
    medalBg: Color,
    medalText: Color,
    accentBorder: Color,
    isWinner: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val shape = RoundedCornerShape(ToyaRadius.lg)
    Surface(
        shape = shape,
        color = if (isWinner) toyaColors.heroCardSurface else toyaColors.surfaceContainerLow,
        border = BorderStroke(if (isWinner) 1.5.dp else 1.dp, accentBorder),
        shadowElevation = if (isWinner) ToyaCardDefaults.elevation else 0.dp,
        modifier = modifier
            .clip(shape)
            .pressClickEffect(pressedScale = 0.97f, onClick = onClick)
            .testTag("item_laporan_ranking_$rank")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = if (isWinner) 12.dp else 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = medalBg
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

            Text(
                text = entry.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            if (sortMode == RankingSortMode.OMZET) {
                ToyaAdaptiveCurrencyText(
                    amount = entry.totalPendapatan,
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
                Text(
                    text = stringResource(R.string.laporan_gallon_short_fmt, FormatUtils.formatNumber(entry.totalGalon)),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = stringResource(R.string.laporan_gallon_short_fmt, FormatUtils.formatNumber(entry.totalGalon)),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
                ToyaAdaptiveCurrencyText(
                    amount = entry.totalPendapatan,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ToyaNumericFontFamily,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    minFontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * Panel Pusat Ekspor & Bagikan Laporan bergaya Pure Azure & Toska
 * (PDF, Excel/CSV, dan Bagikan Ringkasan Teks untuk WhatsApp).
 */
@Composable
fun LaporanExportCard(
    isSummaryMode: Boolean,
    onSummaryModeChange: (Boolean) -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onShareSummaryText: () -> Unit,
    modifier: Modifier = Modifier,
    periodRangeLabel: String? = null
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = ToyaCardDefaults.elevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ToyaIconBadge(
                        containerColor = toyaColors.pastelBlueCard,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                        size = 40.dp,
                        cornerRadius = ToyaRadius.sm
                    ) {
                        HydroReceiptNoteIcon(
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.laporan_export_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!periodRangeLabel.isNullOrBlank()) {
                            Text(
                                text = periodRangeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(ToyaRadius.lg),
                color = toyaColors.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.laporan_export_summary_title),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = isSummaryMode,
                        onCheckedChange = onSummaryModeChange,
                        modifier = Modifier.testTag("switch_pdf_summary_mode")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onExportPdf,
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.pastelBlueCard,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 58.dp)
                        .testTag("btn_export_pdf")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ToyaIconBadge(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                            size = 34.dp,
                            cornerRadius = ToyaRadius.sm
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.PictureAsPdf,
                                contentDescription = stringResource(R.string.laporan_export_pdf),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.laporan_export_pdf),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.laporan_export_pdf_meta),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                FilledTonalButton(
                    onClick = onExportCsv,
                    shape = RoundedCornerShape(ToyaRadius.lg),
                    border = BorderStroke(1.dp, toyaColors.success.copy(alpha = 0.30f)),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = toyaColors.successContainer,
                        contentColor = toyaColors.onSuccessContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 58.dp)
                        .testTag("btn_export_csv")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ToyaIconBadge(
                            containerColor = toyaColors.success.copy(alpha = 0.14f),
                            borderColor = toyaColors.success.copy(alpha = 0.24f),
                            size = 34.dp,
                            cornerRadius = ToyaRadius.sm
                        ) {
                            Icon(
                                imageVector = IconixtoIcons.Linear.TableView,
                                contentDescription = stringResource(R.string.laporan_export_csv),
                                tint = toyaColors.success,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.laporan_export_csv),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = toyaColors.onSuccessContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.laporan_export_excel_meta),
                                style = MaterialTheme.typography.labelSmall,
                                color = toyaColors.success,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onShareSummaryText,
                shape = RoundedCornerShape(ToyaRadius.pill),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ToyaSize.touchTarget)
                    .testTag("btn_export_share_text")
            ) {
                Icon(
                    imageVector = IconixtoIcons.Linear.Share,
                    contentDescription = stringResource(R.string.laporan_export_share_text),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.laporan_export_share_text),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
