package com.example.ui.screens.pelanggan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ToyaAdaptiveCurrencyText
import com.example.ui.components.ToyaAdaptiveTabPillRow
import com.example.ui.components.ToyaTabPillItem
import com.example.ui.components.ToyaTopBarIconButton
import com.example.ui.components.pureAzureHeroWaves
import com.example.ui.icons.AddShoppingCart
import com.example.ui.icons.ArrowBack
import com.example.ui.icons.ArrowForward
import com.example.ui.icons.Close
import com.example.ui.icons.Edit
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Payments
import com.example.ui.icons.People
import com.example.ui.icons.ReceiptLong
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericFontFamily
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.CrmOrderStatus
import com.example.util.CustomerSpendStats
import com.example.viewmodel.PelangganUiModel

/**
 * TopAppBar layar penuh Detail Pelanggan dengan tombol kembali yang jelas dan tombol edit profil.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PelangganDetailTopBar(
    customerName: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    isEmbeddedPane: Boolean = false,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Column(modifier = modifier.fillMaxWidth()) {
        TopAppBar(
            windowInsets = if (isEmbeddedPane) WindowInsets(0, 0, 0, 0) else WindowInsets.statusBars,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = toyaColors.sheetSurface,
                titleContentColor = MaterialTheme.colorScheme.onSurface
            ),
            navigationIcon = {
                ToyaTopBarIconButton(
                    icon = if (isEmbeddedPane) IconixtoIcons.Linear.Close else IconixtoIcons.Linear.ArrowBack,
                    contentDescription = stringResource(
                        if (isEmbeddedPane) R.string.pelanggan_detail_close_pane_cd else R.string.pelanggan_detail_back_cd
                    ),
                    onClick = onBack,
                    modifier = Modifier.testTag("btn_detail_back")
                )
            },
            title = {
                Column {
                    Text(
                        text = customerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.pelanggan_detail_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            actions = {
                ToyaTopBarIconButton(
                    icon = IconixtoIcons.Linear.Edit,
                    contentDescription = stringResource(R.string.pelanggan_detail_btn_edit),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onEdit,
                    modifier = Modifier.testTag("btn_detail_edit_pelanggan")
                )
            }
        )
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

/**
 * Header ringkas profil pelanggan (status CRM, alamat, 2 metrik inti) + bilah 3 tab:
 * Ringkasan, Kasbon, dan Riwayat.
 */
@Composable
fun PelangganDetailProfileHeader(
    pelangganUiModel: PelangganUiModel,
    cleanAlamat: String,
    stats: CustomerSpendStats?,
    unpaidNotesCount: Int,
    transactionCount: Int,
    selectedTabIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pelanggan = pelangganUiModel.pelanggan
    val hasDebt = pelanggan.sisa_kasbon > 0.0
    val toyaColors = MaterialTheme.toyaColors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val initials = remember(pelanggan.nama) { customerInitials(pelanggan.nama) }
            val heroAccent = if (hasDebt) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            Surface(
                shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
                color = toyaColors.heroCardSurface,
                border = BorderStroke(
                    ToyaCardDefaults.borderWidth,
                    heroAccent.copy(alpha = 0.2f)
                ),
                shadowElevation = ToyaCardDefaults.heroElevation,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ToyaSpacing.pageHorizontal)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pureAzureHeroWaves(heroAccent)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (hasDebt) MaterialTheme.colorScheme.errorContainer else toyaColors.pastelBlueCard,
                            border = BorderStroke(1.25.dp, heroAccent.copy(alpha = 0.28f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (hasDebt) MaterialTheme.colorScheme.onErrorContainer else toyaColors.onPastelCard
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cleanAlamat.ifBlank {
                                    stringResource(R.string.pelanggan_detail_no_address)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(
                                    R.string.pelanggan_detail_galon_order,
                                    stats?.totalGalon ?: 0,
                                    stats?.totalOrder ?: 0
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ToyaNumericFontFamily,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val dotColor = when {
                            hasDebt -> MaterialTheme.colorScheme.error
                            pelangganUiModel.crmPrediction.status == CrmOrderStatus.OVERDUE -> toyaColors.warning
                            else -> toyaColors.success
                        }
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.pill),
                            color = toyaColors.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Text(
                                    text = pelangganUiModel.crmPrediction.badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.md),
                            color = toyaColors.pastelBlueCard,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.pelanggan_detail_total_belanja),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = toyaColors.onPastelCardMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                ToyaAdaptiveCurrencyText(
                                    amount = stats?.totalOmzet ?: 0.0,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = ToyaNumericFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = toyaColors.onPastelCard,
                                    minFontSize = 12.sp
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.md),
                            color = if (hasDebt) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                toyaColors.pastelGreenCard
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.kasbon_remaining_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hasDebt) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        toyaColors.onPastelCardMuted
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                ToyaAdaptiveCurrencyText(
                                    amount = pelanggan.sisa_kasbon.coerceAtLeast(0.0),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = ToyaNumericFontFamily,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (hasDebt) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        toyaColors.onPastelCard
                                    },
                                    minFontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            val detailTabs = listOf(
                ToyaTabPillItem(
                    label = stringResource(R.string.pelanggan_detail_tab_ringkasan),
                    testTag = "detail_tab_ringkasan",
                    icon = IconixtoIcons.Linear.People,
                    selectedIcon = IconixtoIcons.Bulk.People
                ),
                ToyaTabPillItem(
                    label = stringResource(R.string.pelanggan_detail_tab_kasbon),
                    badgeCount = if (hasDebt && unpaidNotesCount > 0) unpaidNotesCount else null,
                    isUrgentBadge = hasDebt,
                    testTag = "detail_tab_kasbon",
                    icon = IconixtoIcons.Linear.Payments,
                    selectedIcon = IconixtoIcons.Bulk.Payments
                ),
                ToyaTabPillItem(
                    label = stringResource(R.string.pelanggan_detail_tab_riwayat),
                    badgeCount = if (transactionCount > 0) transactionCount else null,
                    testTag = "detail_tab_riwayat",
                    icon = IconixtoIcons.Linear.ReceiptLong,
                    selectedIcon = IconixtoIcons.Bulk.ReceiptLong
                )
            )
            ToyaAdaptiveTabPillRow(
                items = detailTabs,
                selectedIndex = selectedTabIndex,
                onSelect = onSelectTab,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Bilah aksi bawah lengket (sticky bottom bar) untuk aksi utama 1-ketuk:
 * Pesan Galon dan Bayar Kasbon (bila memiliki piutang aktif).
 */
@Composable
fun PelangganDetailBottomActionBar(
    hasDebt: Boolean,
    onPesanGalon: () -> Unit,
    onBayarKasbon: () -> Unit,
    isEmbeddedPane: Boolean = false,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    Surface(
        color = toyaColors.sheetSurface,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isEmbeddedPane) Modifier else Modifier.navigationBarsPadding()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Row(
                modifier = Modifier
                    .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = ToyaSpacing.pageHorizontal, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val primaryCtaShape = RoundedCornerShape(ToyaRadius.pill)
                val primaryCtaBrush = remember(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd) {
                    Brush.horizontalGradient(
                        colors = listOf(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd)
                    )
                }
                Button(
                    onClick = onPesanGalon,
                    shape = primaryCtaShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = toyaColors.onHero
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(primaryCtaShape)
                        .background(brush = primaryCtaBrush, shape = primaryCtaShape)
                        .testTag("btn_detail_pesan_galon")
                ) {
                    Icon(
                        imageVector = IconixtoIcons.Linear.AddShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(ToyaIconSize.md)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.pelanggan_card_btn_order),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!hasDebt) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = IconixtoIcons.Linear.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                    }
                }

                if (hasDebt) {
                    Button(
                        onClick = onBayarKasbon,
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp
                        ),
                        modifier = Modifier
                            .weight(1.05f)
                            .heightIn(min = ToyaSize.touchTarget)
                            .testTag("btn_detail_bayar_kasbon")
                    ) {
                        Text(
                            text = stringResource(R.string.pelanggan_kasbon_pay_btn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = IconixtoIcons.Linear.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                    }
                }
            }
        }
    }
}
