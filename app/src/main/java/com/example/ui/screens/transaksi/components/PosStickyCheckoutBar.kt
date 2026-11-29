package com.example.ui.screens.transaksi.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ToyaAdaptiveCurrencyText
import com.example.ui.icons.*
import com.example.ui.theme.ToyaBorder
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaElevation
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.PaymentMethodHelper

/**
 * Sticky Bottom Bar POS (Stateless) yang selalu berada di area jangkauan ibu jari
 * tanpa perlu menggulir formulir jauh.
 *
 * Menampilkan total nominal dengan angka tabular ([ToyaNumericFontFamily]),
 * pil konfirmasi metode & status pembayaran (Lunas / Kasbon / DP),
 * serta tombol utama Simpan dengan tinggi sentuh minimal 48.dp ([ToyaSize.touchTarget]).
 * Membaca jumlah & total lewat lambda agar hanya bar ini yang ikut rekomposisi saat angka berubah.
 */
@Composable
fun PosStickyCheckoutBar(
    jumlahProvider: () -> Int,
    totalHargaProvider: () -> Double,
    isBusyAction: Boolean,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier,
    metodeBayar: String = "Cash",
    status: String = "Lunas",
    uangMuka: Long = 0L
) {
    val toyaColors = MaterialTheme.toyaColors
    val borderColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        color = toyaColors.sheetSurface,
        shadowElevation = ToyaElevation.floating,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalDivider(
                thickness = ToyaBorder.thin,
                color = borderColor.copy(alpha = 0.72f)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = ToyaBreakpoint.contentMaxWidth)
                    .padding(horizontal = ToyaSpacing.pageHorizontal, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Scope angka total, jumlah galon & pil konfirmasi status bayar terisolasi
                PosCheckoutTotalSummary(
                    jumlahProvider = jumlahProvider,
                    totalHargaProvider = totalHargaProvider,
                    metodeBayar = metodeBayar,
                    status = status,
                    uangMuka = uangMuka,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Tombol Aksi Utama Simpan Transaksi (gradien merek biru air + tinggi sentuh >= 48.dp)
                val ctaShape = RoundedCornerShape(ToyaRadius.pill)
                val ctaBrush = remember(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd, isBusyAction) {
                    if (!isBusyAction) {
                        Brush.horizontalGradient(
                            colors = listOf(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd)
                        )
                    } else {
                        Brush.horizontalGradient(
                            colors = listOf(
                                toyaColors.oceanHeroStart.copy(alpha = 0.65f),
                                toyaColors.oceanHeroEnd.copy(alpha = 0.65f)
                            )
                        )
                    }
                }
                Button(
                    onClick = onSaveClick,
                    enabled = !isBusyAction,
                    shape = ctaShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        contentColor = toyaColors.onHero,
                        disabledContentColor = toyaColors.onHero
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = ToyaElevation.none,
                        pressedElevation = ToyaElevation.none
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .heightIn(min = ToyaSize.touchTarget)
                        .clip(ctaShape)
                        .background(ctaBrush)
                        .testTag("btn_simpan_transaksi")
                ) {
                    if (isBusyAction) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(ToyaIconSize.md),
                            strokeWidth = 2.dp,
                            color = toyaColors.onHero
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.pos_action_saving),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Check,
                            contentDescription = null,
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tx_btn_simpan_transaksi),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PosCheckoutTotalSummary(
    jumlahProvider: () -> Int,
    totalHargaProvider: () -> Double,
    metodeBayar: String,
    status: String,
    uangMuka: Long,
    modifier: Modifier = Modifier
) {
    val toyaColors = MaterialTheme.toyaColors
    val jumlah = jumlahProvider()
    val totalHarga = totalHargaProvider()
    val isKasbon = status.equals("Kasbon", ignoreCase = true) ||
        PaymentMethodHelper.isPartialPayment(metodeBayar)
    val hasValidDp = isKasbon && uangMuka > 0L && uangMuka.toDouble() < totalHarga
    val sisaKasbon = (totalHarga - uangMuka.toDouble()).coerceAtLeast(0.0)

    val methodShortLabel = when {
        metodeBayar.equals("QRIS", ignoreCase = true) -> stringResource(R.string.tx_method_qris)
        metodeBayar.equals("Transfer", ignoreCase = true) -> stringResource(R.string.tx_method_transfer)
        else -> stringResource(R.string.payment_method_tunai)
    }
    val statusPillText = when {
        hasValidDp -> stringResource(
            R.string.pos_checkout_pill_kasbon_dp_fmt,
            FormatUtils.formatRupiah(sisaKasbon)
        )
        isKasbon -> stringResource(R.string.pos_checkout_pill_kasbon)
        else -> stringResource(R.string.pos_checkout_pill_lunas_fmt, methodShortLabel)
    }

    val pillBg by animateColorAsState(
        targetValue = if (isKasbon) toyaColors.warningContainer else toyaColors.successContainer,
        animationSpec = tween(180),
        label = "pos_checkout_pill_bg"
    )
    val pillFg by animateColorAsState(
        targetValue = if (isKasbon) toyaColors.onWarningContainer else toyaColors.onSuccessContainer,
        animationSpec = tween(180),
        label = "pos_checkout_pill_fg"
    )
    val pillBorder by animateColorAsState(
        targetValue = if (isKasbon) toyaColors.warning.copy(alpha = 0.36f) else toyaColors.success.copy(alpha = 0.28f),
        animationSpec = tween(180),
        label = "pos_checkout_pill_border"
    )

    Column(
        modifier = modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag("pos_checkout_summary"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.tx_total_summary_galon, jumlah),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(ToyaRadius.pill),
                color = pillBg,
                border = BorderStroke(1.dp, pillBorder),
                modifier = Modifier
                    .semantics(mergeDescendants = true) {}
                    .testTag("pos_checkout_status_pill")
            ) {
                Text(
                    text = statusPillText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = pillFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        AnimatedContent(
            targetState = totalHarga,
            transitionSpec = {
                (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(180, easing = FastOutSlowInEasing)) { it / 4 }) togetherWith
                    (fadeOut(tween(120, easing = FastOutSlowInEasing)) +
                        slideOutVertically(tween(120, easing = FastOutSlowInEasing)) { -it / 4 })
            },
            label = "pos_checkout_total_ticker"
        ) { animatedTotal ->
            ToyaAdaptiveCurrencyText(
                amount = animatedTotal,
                style = ToyaNumericTypography.transactionTotal.copy(
                    fontWeight = FontWeight.Bold
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                minFontSize = 14.sp,
                opticalPrefixSplit = true
            )
        }
    }
}
