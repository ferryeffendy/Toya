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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.icons.AccountBalanceWallet
import com.example.ui.icons.AddShoppingCart
import com.example.ui.icons.ArrowForward
import com.example.ui.icons.Event
import com.example.ui.icons.IconixtoIcons
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaElevation
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaOperationalTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.pressClickEffect
import com.example.ui.theme.toyaColors
import com.example.util.CrmJadwalDailySummary
import com.example.util.FormatUtils

/**
 * Kartu Bento 2: Dock Aksi Utama "Catat Nota Baru" lebar penuh bergaya Ocean Azure
 * (tanpa label "Kasir Penjualan" yang redundan), menampilkan ikon keranjang kaca buram,
 * judul aksi utama, telemetri nota hari ini & proyeksi galon bulanan, serta indikator panah interaktif.
 */
@Composable
fun BentoKasirActionCard(
    todayOrderCount: Int,
    monthlyGallonEstimate: Int,
    isCompact: Boolean,
    onRecordSaleClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSpaciousVertical: Boolean = false
) {
    val toyaColors = MaterialTheme.toyaColors
    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    val ctaCd = stringResource(R.string.dashboard_hero_cta_cd)
    val slimMetaText = stringResource(
        R.string.dashboard_bento_kasir_slim_meta_fmt,
        todayOrderCount,
        FormatUtils.formatNumber(monthlyGallonEstimate)
    )

    val padH = if (isCompact) 12.dp else 14.dp
    val padV = when {
        isCompact -> 7.dp
        isSpaciousVertical -> 9.dp
        else -> 8.dp
    }
    val badgeSize = if (isCompact) 38.dp else 42.dp
    val arrowBadgeSize = if (isCompact) 32.dp else 36.dp

    val oceanStart = toyaColors.oceanHeroStart
    val oceanEnd = toyaColors.oceanHeroEnd
    val onHero = toyaColors.onHero
    val onHeroMuted = toyaColors.onHeroMuted
    val waveFront = toyaColors.oceanWaveFront
    val waveBack = toyaColors.oceanWaveBack
    val isDark = toyaColors.isDark

    val cardBorderColor = if (isDark) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
    } else {
        oceanEnd.copy(alpha = 0.24f)
    }
    val statusDotColor = if (todayOrderCount > 0) {
        toyaColors.heroEmeraldDot
    } else {
        onHeroMuted.copy(alpha = 0.65f)
    }

    Surface(
        shape = cardShape,
        color = oceanStart,
        border = BorderStroke(ToyaCardDefaults.borderWidth, cardBorderColor),
        shadowElevation = ToyaCardDefaults.heroElevation,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .testTag("dashboard_bento_kasir_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ToyaSize.touchTarget)
                .drawWithCache {
                    val gradientBrush = Brush.linearGradient(
                        colors = listOf(oceanStart, oceanEnd),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                    val glowCenter = Offset(size.width * 0.14f, size.height * 0.12f)
                    val glowRadius = (size.width * 0.48f).coerceAtLeast(1f)
                    val highlightBrush = Brush.radialGradient(
                        colors = listOf(
                            onHero.copy(alpha = if (isDark) 0.10f else 0.16f),
                            Color.Transparent
                        ),
                        center = glowCenter,
                        radius = glowRadius
                    )
                    val specularBrush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            onHero.copy(alpha = if (isDark) 0.24f else 0.40f),
                            Color.Transparent
                        )
                    )
                    val rippleCenter = Offset(size.width * 0.94f, size.height * 0.56f)
                    val outerRippleRadius = size.height * 1.15f
                    val innerRippleRadius = size.height * 0.72f
                    val rippleStroke = Stroke(width = 1.15.dp.toPx())
                    val specularY = 1.dp.toPx()
                    val specularStroke = 1.2.dp.toPx()

                    onDrawBehind {
                        drawRect(brush = gradientBrush)
                        drawCircle(
                            brush = highlightBrush,
                            radius = glowRadius,
                            center = glowCenter
                        )
                        drawCircle(
                            color = waveFront,
                            radius = outerRippleRadius,
                            center = rippleCenter,
                            style = rippleStroke
                        )
                        drawCircle(
                            color = waveBack.copy(alpha = if (isDark) 0.14f else 0.18f),
                            radius = innerRippleRadius,
                            center = rippleCenter,
                            style = rippleStroke
                        )
                        drawLine(
                            brush = specularBrush,
                            start = Offset(size.width * 0.08f, specularY),
                            end = Offset(size.width * 0.92f, specularY),
                            strokeWidth = specularStroke
                        )
                    }
                }
                .pressClickEffect(onClick = onRecordSaleClick)
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = ctaCd
                }
                .testTag("btn_pos_catat_nota_baru")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = padH, vertical = padV),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Lencana ikon keranjang kaca buram
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = onHero.copy(alpha = if (isDark) 0.14f else 0.18f),
                    border = BorderStroke(
                        width = ToyaCardDefaults.borderWidth,
                        color = onHero.copy(alpha = if (isDark) 0.22f else 0.30f)
                    ),
                    modifier = Modifier.size(badgeSize)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.AddShoppingCart,
                            contentDescription = null,
                            tint = onHero,
                            modifier = Modifier.size(if (isCompact) 20.dp else 22.dp)
                        )
                    }
                }

                // Judul aksi utama + telemetri langsung nota & proyeksi bulanan
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    ToyaAdaptiveSingleLineText(
                        text = stringResource(R.string.dashboard_bento_kasir_cta_new_receipt),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (isCompact) 14.5.sp else 15.5.sp,
                            lineHeight = 20.sp,
                            letterSpacing = (-0.2).sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = onHero,
                        minFontSize = 12.5.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                        ToyaAdaptiveSingleLineText(
                            text = slimMetaText,
                            style = ToyaOperationalTypography.metaLabel.copy(
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = onHeroMuted,
                            minFontSize = 10.5.sp
                        )
                    }
                }

                // Indikator panah melingkar kaca buram
                Surface(
                    shape = CircleShape,
                    color = onHero.copy(alpha = if (isDark) 0.16f else 0.22f),
                    border = BorderStroke(
                        width = ToyaCardDefaults.borderWidth,
                        color = onHero.copy(alpha = if (isDark) 0.22f else 0.30f)
                    ),
                    modifier = Modifier.size(arrowBadgeSize)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.ArrowForward,
                            contentDescription = null,
                            tint = onHero,
                            modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tombol aksi utama "Catat Nota Baru" pada Beranda (menggunakan gradien merek biru air + kilau tepi atas halus).
 */
@Composable
fun BentoRecordSaleCtaButton(
    isCompact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = true
) {
    val toyaColors = MaterialTheme.toyaColors
    val ctaCd = stringResource(R.string.dashboard_hero_cta_cd)
    val ctaShape = RoundedCornerShape(ToyaRadius.md)
    val ctaBrush = remember(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd) {
        Brush.horizontalGradient(
            colors = listOf(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd)
        )
    }

    Button(
        onClick = onClick,
        shape = ctaShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = toyaColors.onHero
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = ToyaElevation.none,
            pressedElevation = ToyaElevation.none
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = ToyaSize.touchTarget)
            .clip(ctaShape)
            .background(ctaBrush)
            .drawWithCache {
                val specularBrush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        toyaColors.onHero.copy(alpha = if (toyaColors.isDark) 0.24f else 0.38f),
                        Color.Transparent
                    )
                )
                val y = 1.dp.toPx()
                val stroke = 1.2.dp.toPx()
                onDrawBehind {
                    drawLine(
                        brush = specularBrush,
                        start = Offset(size.width * 0.10f, y),
                        end = Offset(size.width * 0.90f, y),
                        strokeWidth = stroke
                    )
                }
            }
            .testTag("btn_pos_catat_nota_baru")
            .semantics { contentDescription = ctaCd }
    ) {
        Row(
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .padding(
                    horizontal = if (fillWidth) 16.dp else 12.dp,
                    vertical = if (fillWidth) 10.dp else 8.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = IconixtoIcons.Linear.AddShoppingCart,
                contentDescription = null,
                modifier = Modifier.size(if (fillWidth) ToyaIconSize.md else ToyaIconSize.sm)
            )
            Spacer(modifier = Modifier.width(if (fillWidth) 8.dp else 6.dp))
            Text(
                text = stringResource(R.string.dashboard_bento_kasir_cta_new_receipt),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = when {
                        !fillWidth -> 13.5.sp
                        isCompact -> 14.sp
                        else -> 15.sp
                    }
                ),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(if (fillWidth) 8.dp else 4.dp))
            Icon(
                imageVector = IconixtoIcons.Linear.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(if (fillWidth) ToyaIconSize.md else ToyaIconSize.xs)
            )
        }
    }
}

/**
 * Bagian "Perlu Perhatian": Pasangan 2 Kartu Metrik Seimbang Tanpa Duplikasi:
 * - Kiri: Kasbon Aktif (ikon bulat hangat + titik status + nominal Rupiah + jumlah pelanggan)
 * - Kanan: Isi Ulang (ikon bulat hangat + titik status + jumlah pelanggan + rincian belum dihubungi & potensi galon)
 */
@Composable
fun BentoPiutangAndJadwalRow(
    totalPiutangAktif: Double,
    kasbonCustomerCount: Int,
    jadwalSummary: CrmJadwalDailySummary,
    isCompact: Boolean,
    onPiutangCardClick: () -> Unit,
    onJadwalCardClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSpaciousVertical: Boolean = false
) {
    val toyaColors = MaterialTheme.toyaColors
    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    val cardColor = toyaColors.surfaceContainerLowest
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val cardPadH = if (isCompact) 11.dp else 13.dp
    val cardPadV = when {
        isCompact -> 7.5.dp
        isSpaciousVertical -> 12.dp
        else -> 8.dp
    }
    val horizontalGap = if (isCompact) 8.dp else 10.dp
    val badgeSize = if (isCompact) 26.dp else if (isSpaciousVertical) 32.dp else 28.dp
    val badgeIconSize = if (isCompact) 14.dp else if (isSpaciousVertical) 17.dp else 15.dp
    val innerVerticalGap = if (isSpaciousVertical) 8.dp else 4.5.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (isSpaciousVertical) 8.dp else 5.dp)
    ) {
        Text(
            text = stringResource(R.string.dashboard_attention_section_title),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = if (isCompact) 14.5.sp else 15.5.sp,
                lineHeight = 20.sp
            ),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(horizontalGap)
        ) {
            // Kartu Kiri: Kasbon Aktif
            val hasReceivables = kasbonCustomerCount > 0 || totalPiutangAktif > 0.0
            val piutangAccent = if (hasReceivables) toyaColors.warning else toyaColors.success
            val piutangBadgeBg = if (hasReceivables) toyaColors.warningContainer else toyaColors.successContainer
            val piutangCd = stringResource(R.string.dashboard_bento_piutang_cd)

            Surface(
                shape = cardShape,
                color = cardColor,
                border = BorderStroke(ToyaCardDefaults.borderWidth, borderColor),
                shadowElevation = ToyaCardDefaults.elevation,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(cardShape)
                    .pressClickEffect(onClick = onPiutangCardClick)
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        contentDescription = piutangCd
                    }
                    .testTag("dashboard_piutang_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = cardPadH, vertical = cardPadV),
                    verticalArrangement = Arrangement.spacedBy(innerVerticalGap)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = piutangBadgeBg,
                            border = BorderStroke(1.dp, piutangAccent.copy(alpha = 0.25f)),
                            modifier = Modifier.size(badgeSize)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = piutangAccent,
                                    modifier = Modifier.size(badgeIconSize)
                                )
                            }
                        }

                        ToyaAdaptiveSingleLineText(
                            text = stringResource(R.string.dashboard_bento_piutang_title),
                            style = ToyaOperationalTypography.metaLabel.copy(
                                fontSize = if (isCompact) 12.sp else 12.5.sp
                            ),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            minFontSize = 10.sp,
                            modifier = Modifier.weight(1f)
                        )

                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(piutangAccent)
                        )
                    }

                    ToyaAdaptiveCurrencyText(
                        amount = totalPiutangAktif,
                        style = ToyaNumericTypography.kasbonBalance.copy(
                            fontSize = if (isCompact) 17.sp else 19.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        minFontSize = 13.5.sp,
                        opticalPrefixSplit = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = if (hasReceivables) {
                            stringResource(R.string.dashboard_bento_piutang_customers_sub, kasbonCustomerCount)
                        } else {
                            stringResource(R.string.dashboard_bento_piutang_clear_sub)
                        },
                        style = ToyaOperationalTypography.metaLabel.copy(
                            fontSize = 11.5.sp,
                            letterSpacing = (-0.15).sp
                        ),
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Kartu Kanan: Isi Ulang (Follow-Up CRM)
            val hasUncontactedJadwal = jadwalSummary.uncontactedCount > 0
            val hasAnyJadwal = jadwalSummary.totalJadwalCount > 0
            val jadwalCd = stringResource(R.string.dashboard_bento_jadwal_cd)
            val jadwalAccent = when {
                hasUncontactedJadwal -> toyaColors.warning
                hasAnyJadwal -> toyaColors.success
                else -> MaterialTheme.colorScheme.primary
            }
            val jadwalBadgeBg = when {
                hasUncontactedJadwal -> toyaColors.warningContainer
                hasAnyJadwal -> toyaColors.successContainer
                else -> toyaColors.pastelBlueCard
            }

            Surface(
                shape = cardShape,
                color = cardColor,
                border = BorderStroke(ToyaCardDefaults.borderWidth, borderColor),
                shadowElevation = ToyaCardDefaults.elevation,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(cardShape)
                    .pressClickEffect(onClick = onJadwalCardClick)
                    .testTag("dashboard_bento_crm_jadwal_card")
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        contentDescription = jadwalCd
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = cardPadH, vertical = cardPadV),
                    verticalArrangement = Arrangement.spacedBy(innerVerticalGap)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = jadwalBadgeBg,
                            border = BorderStroke(1.dp, jadwalAccent.copy(alpha = 0.25f)),
                            modifier = Modifier.size(badgeSize)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Event,
                                    contentDescription = null,
                                    tint = jadwalAccent,
                                    modifier = Modifier.size(badgeIconSize)
                                )
                            }
                        }

                        ToyaAdaptiveSingleLineText(
                            text = stringResource(R.string.dashboard_bento_jadwal_short_title),
                            style = ToyaOperationalTypography.metaLabel.copy(
                                fontSize = if (isCompact) 12.sp else 12.5.sp
                            ),
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            minFontSize = 10.sp,
                            modifier = Modifier.weight(1f)
                        )

                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(jadwalAccent)
                        )
                    }

                    val pelangganUnit = stringResource(R.string.dashboard_bento_pelanggan_unit)
                    val countNumberText = FormatUtils.formatNumber(jadwalSummary.totalJadwalCount)
                    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
                    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
                    val jadwalAnnotatedText = remember(
                        countNumberText,
                        pelangganUnit,
                        isCompact,
                        onSurfaceColor,
                        onSurfaceVariantColor
                    ) {
                        buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    fontSize = if (isCompact) 18.sp else 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = onSurfaceColor
                                )
                            ) {
                                append(countNumberText)
                            }
                            append(" ")
                            withStyle(
                                SpanStyle(
                                    fontSize = if (isCompact) 12.5.sp else 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = onSurfaceVariantColor
                                )
                            ) {
                                append(pelangganUnit)
                            }
                        }
                    }

                    Text(
                        text = jadwalAnnotatedText,
                        style = ToyaNumericTypography.kpiCompact.copy(
                            fontSize = if (isCompact) 18.sp else 20.sp,
                            lineHeight = 22.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )

                    ToyaAdaptiveSingleLineText(
                        text = when {
                            hasUncontactedJadwal -> stringResource(
                                R.string.dashboard_bento_jadwal_uncontacted_sub,
                                jadwalSummary.uncontactedCount,
                                FormatUtils.formatNumber(jadwalSummary.estimatedPotentialGallons)
                            )
                            hasAnyJadwal -> stringResource(R.string.dashboard_bento_jadwal_all_contacted_sub)
                            else -> stringResource(R.string.dashboard_bento_jadwal_empty_sub)
                        },
                        style = ToyaOperationalTypography.metaLabel.copy(
                            fontSize = 11.5.sp,
                            letterSpacing = (-0.15).sp
                        ),
                        fontWeight = if (hasUncontactedJadwal) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (hasUncontactedJadwal) {
                            toyaColors.warning
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        minFontSize = 9.5.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_jadwal_footer_text")
                    )
                }
            }
        }
    }
}

