package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.icons.*
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaElevation
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaOperationalTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.CrmJadwalDailySummary
import com.example.util.FormatUtils

/**
 * Kartu Bento 1: Ringkasan Hari Ini (Laba Bersih / Komisi & Omzet Masuk / Setoran berdampingan)
 * dilengkapi pil volume galon, margin laba (%), dan indikator arah tren 7 hari.
 */
@Composable
fun BentoTodayFinancialHeroCard(
    isKaryawan: Boolean,
    netProfitAmount: Double,
    revenueAmount: Double,
    todayGallons: Int,
    todayOrderCount: Int,
    marginPercentText: String,
    isProfitNegative: Boolean,
    trendDeltaPercent: Int?,
    hasTrendHistory: Boolean,
    isCompact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    val cardPadH = if (isCompact) ToyaCardDefaults.compactPaddingHorizontal else ToyaCardDefaults.contentPaddingHorizontal
    val cardPadV = if (isCompact) ToyaCardDefaults.compactPaddingVertical else ToyaCardDefaults.contentPaddingVertical

    val summaryPillText = when {
        !isKaryawan && marginPercentText.isNotBlank() -> stringResource(
            R.string.dashboard_bento_galon_margin_pill,
            todayGallons,
            marginPercentText
        )
        else -> stringResource(
            R.string.dashboard_bento_galon_orders_pill,
            todayGallons,
            todayOrderCount
        )
    }

    val cardCd = stringResource(
        if (isKaryawan) R.string.dashboard_summary_staff_cd else R.string.dashboard_summary_owner_cd
    )

    val errorColor = MaterialTheme.colorScheme.error
    val secondaryAqua = MaterialTheme.colorScheme.secondary
    val heroAccentBrush = androidx.compose.runtime.remember(
        toyaColors.oceanHeroStart,
        secondaryAqua,
        isProfitNegative,
        errorColor
    ) {
        if (isProfitNegative) {
            androidx.compose.ui.graphics.Brush.horizontalGradient(
                colors = listOf(
                    errorColor,
                    errorColor.copy(alpha = 0.72f)
                )
            )
        } else {
            androidx.compose.ui.graphics.Brush.horizontalGradient(
                colors = listOf(toyaColors.oceanHeroStart, secondaryAqua)
            )
        }
    }

    Surface(
        shape = cardShape,
        color = toyaColors.heroCardSurface,
        border = BorderStroke(
            ToyaCardDefaults.borderWidth,
            if (isProfitNegative) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.42f)
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
            }
        ),
        shadowElevation = ToyaCardDefaults.heroElevation,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .pressClickEffect(onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = cardCd
            }
            .testTag("dashboard_summary_today_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(heroAccentBrush)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = cardPadH, vertical = cardPadV),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) ToyaCardDefaults.compactGap else ToyaCardDefaults.itemGap)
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
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(ToyaRadius.xs))
                            .background(
                                if (isProfitNegative) MaterialTheme.colorScheme.errorContainer
                                else toyaColors.successContainer
                            )
                    ) {
                        Icon(
                            imageVector = if (isProfitNegative) {
                                IconixtoIcons.Linear.TrendingDown
                            } else {
                                IconixtoIcons.Linear.TrendingUp
                            },
                            contentDescription = null,
                            tint = if (isProfitNegative) MaterialTheme.colorScheme.error else toyaColors.success,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (isKaryawan) {
                            stringResource(R.string.dashboard_staff_summary_title)
                        } else {
                            stringResource(R.string.dashboard_bento_summary_title)
                        },
                        style = ToyaOperationalTypography.sectionHeading,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (!isKaryawan && hasTrendHistory && trendDeltaPercent != null) {
                        val isTrendUp = trendDeltaPercent > 0
                        val isTrendDown = trendDeltaPercent < 0
                        val trendText = when {
                            isTrendUp -> stringResource(R.string.dashboard_bento_trend_up_pill, trendDeltaPercent)
                            isTrendDown -> stringResource(R.string.dashboard_bento_trend_down_pill, kotlin.math.abs(trendDeltaPercent))
                            else -> stringResource(R.string.dashboard_bento_trend_flat_pill)
                        }
                        val trendBg = when {
                            isTrendUp -> toyaColors.successContainer
                            isTrendDown -> toyaColors.warningContainer
                            else -> toyaColors.surfaceContainer
                        }
                        val trendFg = when {
                            isTrendUp -> toyaColors.onSuccessContainer
                            isTrendDown -> toyaColors.onWarningContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = trendBg
                        ) {
                            Text(
                                text = trendText,
                                style = ToyaOperationalTypography.statusLabel,
                                color = trendFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = if (isProfitNegative) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            toyaColors.successContainer
                        }
                    ) {
                        Text(
                            text = summaryPillText,
                            style = ToyaOperationalTypography.statusLabel,
                            color = if (isProfitNegative) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                toyaColors.onSuccessContainer
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = ToyaCardDefaults.borderWidth,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Kolom Utama: Laba Bersih / Komisi Hari Ini
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isKaryawan) {
                            stringResource(R.string.dashboard_staff_commission_today)
                        } else {
                            stringResource(R.string.dashboard_net_profit_label)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    ToyaAdaptiveCurrencyText(
                        amount = netProfitAmount,
                        style = ToyaNumericTypography.kpiCard.copy(
                            fontSize = if (isCompact) 21.sp else 24.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isProfitNegative) {
                            MaterialTheme.colorScheme.error
                        } else {
                            toyaColors.success
                        },
                        minFontSize = 15.sp,
                        opticalPrefixSplit = true
                    )
                }

                VerticalDivider(
                    thickness = ToyaCardDefaults.borderWidth,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = 10.dp)
                )

                // Kolom Pendamping: Kas Masuk / Setoran Tunai
                Column(
                    modifier = Modifier.weight(0.88f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isKaryawan) {
                            stringResource(R.string.dashboard_hero_staff_deposit)
                        } else {
                            stringResource(R.string.dashboard_hero_owner_revenue)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    ToyaAdaptiveCurrencyText(
                        amount = revenueAmount,
                        style = ToyaNumericTypography.kpiCard.copy(
                            fontSize = if (isCompact) 17.sp else 19.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        minFontSize = 13.sp,
                        opticalPrefixSplit = true
                    )
                }
            }
        }
        }
    }
}

/**
 * Kartu Bento 2: Kartu Aksi Utama Kasir Penjualan (menampilkan jumlah transaksi hari ini,
 * estimasi galon bulanan, serta tombol dominan "Catat Nota Baru").
 */
@Composable
fun BentoKasirActionCard(
    todayOrderCount: Int,
    monthlyGallonEstimate: Int,
    isCompact: Boolean,
    onRecordSaleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    val padH = if (isCompact) ToyaCardDefaults.compactPaddingHorizontal else ToyaCardDefaults.contentPaddingHorizontal
    val padV = if (isCompact) ToyaCardDefaults.compactPaddingVertical else ToyaCardDefaults.contentPaddingVertical

    Surface(
        shape = cardShape,
        color = toyaColors.surfaceContainerLowest,
        border = BorderStroke(
            ToyaCardDefaults.borderWidth,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
        ),
        shadowElevation = ToyaCardDefaults.heroElevation,
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_bento_kasir_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = padH, vertical = padV),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) ToyaCardDefaults.compactGap else ToyaCardDefaults.itemGap)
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
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(if (isCompact) 36.dp else 40.dp)
                            .clip(RoundedCornerShape(ToyaRadius.sm))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.PointOfSale,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = stringResource(R.string.dashboard_bento_kasir_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.dashboard_bento_kasir_subtitle_today,
                                todayOrderCount
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(ToyaRadius.xs),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = stringResource(
                            R.string.dashboard_bento_kasir_month_proj_badge,
                            FormatUtils.formatNumber(monthlyGallonEstimate)
                        ),
                        style = ToyaNumericTypography.badgeCounter,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            BentoRecordSaleCtaButton(
                isCompact = isCompact,
                onClick = onRecordSaleClick
            )
        }
    }
}

/**
 * Tombol aksi utama "Catat Nota Baru" pada Beranda (menggunakan gradien merek biru air tanpa bayangan berlapis).
 */
@Composable
fun BentoRecordSaleCtaButton(
    isCompact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val ctaCd = stringResource(R.string.dashboard_hero_cta_cd)
    val ctaShape = RoundedCornerShape(ToyaRadius.md)
    val ctaBrush = androidx.compose.runtime.remember(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd) {
        androidx.compose.ui.graphics.Brush.horizontalGradient(
            colors = listOf(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd)
        )
    }

    Button(
        onClick = onClick,
        shape = ctaShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentColor = toyaColors.onHero
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = ToyaElevation.none,
            pressedElevation = ToyaElevation.none
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ToyaSize.touchTarget)
            .clip(ctaShape)
            .background(ctaBrush)
            .testTag("btn_pos_catat_nota_baru")
            .semantics { contentDescription = ctaCd }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = IconixtoIcons.Linear.AddShoppingCart,
                contentDescription = null,
                modifier = Modifier.size(ToyaIconSize.md)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.dashboard_bento_kasir_cta_new_receipt),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = if (isCompact) 14.sp else 15.sp),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = IconixtoIcons.Linear.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(ToyaIconSize.md)
            )
        }
    }
}

/**
 * Kartu Bento 3: Pasangan Kartu Metrik Sekunder 2 Kolom Seimbang:
 * - Kiri: Piutang Aktif (dengan jumlah pelanggan kasbon / status lunas)
 * - Kanan: Jadwal Isi Ulang Hari Ini (Follow-Up CRM beserta jumlah pelanggan belum dihubungi & potensi galon)
 */
@Composable
fun BentoPiutangAndJadwalRow(
    totalPiutangAktif: Double,
    kasbonCustomerCount: Int,
    jadwalSummary: CrmJadwalDailySummary,
    isCompact: Boolean,
    onPiutangCardClick: () -> Unit,
    onJadwalCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    val cardColor = toyaColors.surfaceContainerLow
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val cardPadH = if (isCompact) ToyaCardDefaults.compactPaddingHorizontal else ToyaCardDefaults.contentPaddingHorizontal
    val cardPadV = if (isCompact) ToyaCardDefaults.compactPaddingVertical else ToyaCardDefaults.contentPaddingVertical

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(ToyaCardDefaults.sectionGap)
    ) {
        // Kartu Kiri: Piutang Aktif
        val hasReceivables = kasbonCustomerCount > 0 || totalPiutangAktif > 0.0
        Surface(
            shape = cardShape,
            color = if (hasReceivables) toyaColors.surfaceContainerLowest else cardColor,
            border = BorderStroke(
                ToyaCardDefaults.borderWidth,
                if (hasReceivables) toyaColors.warning.copy(alpha = 0.55f) else borderColor
            ),
            shadowElevation = ToyaCardDefaults.elevation,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(cardShape)
                .pressClickEffect(onClick = onPiutangCardClick)
                .semantics { role = Role.Button }
                .testTag("dashboard_piutang_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = cardPadH, vertical = cardPadV),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_bento_piutang_title),
                        style = ToyaOperationalTypography.metaLabel,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(ToyaRadius.xs))
                            .background(
                                if (hasReceivables) toyaColors.warningContainer
                                else toyaColors.successContainer
                            )
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.AccountBalanceWallet,
                            contentDescription = null,
                            tint = if (hasReceivables) toyaColors.warning else toyaColors.success,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                ToyaAdaptiveCurrencyText(
                    amount = totalPiutangAktif,
                    style = ToyaNumericTypography.kasbonBalance.copy(
                        fontSize = if (isCompact) 16.sp else 18.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = if (hasReceivables) toyaColors.warning else toyaColors.success,
                    minFontSize = 13.sp,
                    opticalPrefixSplit = true
                )

                Text(
                    text = if (hasReceivables) {
                        stringResource(R.string.dashboard_bento_piutang_customers_sub, kasbonCustomerCount)
                    } else {
                        stringResource(R.string.dashboard_bento_piutang_clear_sub)
                    },
                    style = ToyaOperationalTypography.metaLabel,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Kartu Kanan: Jadwal Isi Ulang Hari Ini (Follow-Up CRM)
        val hasUncontactedJadwal = jadwalSummary.uncontactedCount > 0
        val hasAnyJadwal = jadwalSummary.totalJadwalCount > 0
        val jadwalCd = stringResource(R.string.dashboard_bento_jadwal_cd)

        Surface(
            shape = cardShape,
            color = if (hasUncontactedJadwal) toyaColors.surfaceContainerLowest else cardColor,
            border = BorderStroke(
                ToyaCardDefaults.borderWidth,
                if (hasUncontactedJadwal) toyaColors.warning.copy(alpha = 0.55f) else borderColor
            ),
            shadowElevation = ToyaCardDefaults.elevation,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(cardShape)
                .pressClickEffect(onClick = onJadwalCardClick)
                .testTag("dashboard_bento_crm_jadwal_card")
                .semantics {
                    role = Role.Button
                    contentDescription = jadwalCd
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = cardPadH, vertical = cardPadV),
                verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_bento_jadwal_title),
                        style = ToyaOperationalTypography.metaLabel,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(ToyaRadius.xs))
                            .background(
                                when {
                                    hasUncontactedJadwal -> toyaColors.warningContainer
                                    hasAnyJadwal -> toyaColors.successContainer
                                    else -> MaterialTheme.colorScheme.primaryContainer
                                }
                            )
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Event,
                            contentDescription = null,
                            tint = when {
                                hasUncontactedJadwal -> toyaColors.warning
                                hasAnyJadwal -> toyaColors.success
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            R.string.dashboard_bento_jadwal_count_value,
                            jadwalSummary.totalJadwalCount
                        ),
                        style = ToyaNumericTypography.kpiCompact.copy(
                            fontSize = if (isCompact) 16.sp else 18.sp
                        ),
                        color = if (hasUncontactedJadwal) {
                            toyaColors.warning
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = IconixtoIcons.Linear.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(ToyaIconSize.md)
                    )
                }

                Text(
                    text = when {
                        hasUncontactedJadwal -> stringResource(
                            R.string.dashboard_bento_jadwal_uncontacted_sub,
                            jadwalSummary.uncontactedCount,
                            jadwalSummary.estimatedPotentialGallons
                        )
                        hasAnyJadwal -> stringResource(R.string.dashboard_bento_jadwal_all_contacted_sub)
                        else -> stringResource(R.string.dashboard_bento_jadwal_empty_sub)
                    },
                    style = ToyaOperationalTypography.metaLabel,
                    fontWeight = FontWeight.Normal,
                    color = if (hasUncontactedJadwal) {
                        toyaColors.onWarningContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
