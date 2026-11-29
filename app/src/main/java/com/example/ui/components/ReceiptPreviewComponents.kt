package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.ui.icons.*
import com.example.ui.theme.ToyaBorder
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaElevation
import com.example.ui.theme.ToyaMonoFontFamily
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.toyaColors

@Composable
internal fun ReceiptPreviewCard(
    receipt: ParsedReceiptUi,
    depotProfile: DepotProfile
) {
    val isLunas = receipt.statusNota.contains("LUNAS", ignoreCase = true)
    val toyaColors = MaterialTheme.toyaColors

    val topPaperShape = RoundedCornerShape(
        topStart = ToyaRadius.lg,
        topEnd = ToyaRadius.lg,
        bottomStart = 0.dp,
        bottomEnd = 0.dp
    )
    val accentBrush = remember(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd, isLunas) {
        Brush.horizontalGradient(
            colors = listOf(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("receipt_preview_card")
    ) {
        Card(
            shape = topPaperShape,
            colors = CardDefaults.cardColors(containerColor = toyaColors.receiptSurface),
            border = BorderStroke(ToyaCardDefaults.borderWidth, toyaColors.receiptDivider),
            elevation = CardDefaults.cardElevation(defaultElevation = ToyaElevation.none),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(accentBrush)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val cleanDepotName = remember(depotProfile.depotName) { depotProfile.effectiveDepotName().uppercase() }
                val cleanAddress = remember(depotProfile.address) { depotProfile.address.trim() }
                val cleanPhone = remember(depotProfile.phoneNumber) { depotProfile.phoneNumber.trim() }

                Text(
                    text = cleanDepotName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = toyaColors.receiptOnSurface,
                    textAlign = TextAlign.Center
                )
            if (cleanAddress.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = cleanAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = toyaColors.receiptMuted,
                    textAlign = TextAlign.Center
                )
            }
            if (cleanPhone.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.depot_profile_preview_phone_prefix, cleanPhone),
                    style = MaterialTheme.typography.bodySmall,
                    color = toyaColors.receiptMuted,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = receipt.subtitle1,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = toyaColors.receiptMuted,
                textAlign = TextAlign.Center
            )
            Text(
                text = receipt.subtitle2,
                style = MaterialTheme.typography.bodySmall,
                color = toyaColors.receiptMuted,
                textAlign = TextAlign.Center
            )

            ReceiptDashedDivider(modifier = Modifier.padding(vertical = 14.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (!receipt.noNota.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.receipt_label_no_nota), value = receipt.noNota)
                }
                if (!receipt.tanggal.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.receipt_label_tgl), value = receipt.tanggal)
                }
                if (!receipt.pelanggan.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.receipt_label_pelanggan), value = receipt.pelanggan)
                }
                if (!receipt.alamat.isNullOrBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = stringResource(R.string.receipt_label_alamat),
                            style = MaterialTheme.typography.bodyMedium,
                            color = toyaColors.receiptMuted
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = receipt.alamat,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = toyaColors.receiptOnSurface,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (!receipt.kurir.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.receipt_label_kurir), value = receipt.kurir)
                }
            }

            if (receipt.items.isNotEmpty()) {
                ReceiptDashedDivider(modifier = Modifier.padding(vertical = 14.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    receipt.items.forEach { item ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = toyaColors.receiptOnSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.qtyPrice,
                                    style = ToyaNumericTypography.receiptValue.copy(
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = toyaColors.receiptMuted,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = item.subtotal,
                                    style = ToyaNumericTypography.receiptValue.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = toyaColors.receiptOnSurface,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            ReceiptPerforatedDivider(
                notchColor = toyaColors.sheetSurface,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            Surface(
                shape = RoundedCornerShape(ToyaRadius.sm),
                color = toyaColors.softInputSurface,
                border = BorderStroke(ToyaBorder.thin, toyaColors.receiptDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = receipt.totalLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = toyaColors.receiptOnSurface,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = receipt.totalValue,
                        style = ToyaNumericTypography.receiptTotal,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (!receipt.metodeBayar.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.receipt_label_metode), value = receipt.metodeBayar)
                }
                if (!receipt.uangMuka.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.receipt_label_uang_muka), value = receipt.uangMuka)
                }
                if (!receipt.sisaNota.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.receipt_label_sisa_nota), value = receipt.sisaNota)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.receipt_label_status),
                        style = MaterialTheme.typography.bodySmall,
                        color = toyaColors.receiptMuted
                    )
                    val stampContainer = if (isLunas) {
                        toyaColors.successContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                    val stampBorder = if (isLunas) {
                        toyaColors.success
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                    val stampContent = if (isLunas) {
                        toyaColors.onSuccessContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.xs),
                        color = stampContainer,
                        border = BorderStroke(1.5.dp, stampBorder.copy(alpha = 0.72f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isLunas) {
                                    IconixtoIcons.Linear.CheckCircle
                                } else {
                                    IconixtoIcons.Linear.WarningAmber
                                },
                                contentDescription = null,
                                tint = stampBorder,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = receipt.statusNota.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ToyaMonoFontFamily,
                                    letterSpacing = 1.1.sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = stampContent
                            )
                        }
                    }
                }

                if (!receipt.sisaKasbon.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.kasbon_remaining_label), value = receipt.sisaKasbon)
                }
            }

            ReceiptDashedDivider(modifier = Modifier.padding(top = 14.dp, bottom = 10.dp))

            Spacer(modifier = Modifier.height(2.dp))

            val footerDisplay = depotProfile.receiptFooter.trim().ifBlank {
                stringResource(R.string.receipt_footer_thanks)
            }
            Text(
                text = footerDisplay,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = toyaColors.receiptMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            if (!depotProfile.isProUser()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = DepotProfile.WATERMARK_TEXT,
                    style = MaterialTheme.typography.labelSmall,
                    color = toyaColors.receiptMuted.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            }
        }
        ReceiptSerratedBottomEdge(
            paperColor = toyaColors.receiptSurface,
            borderColor = toyaColors.receiptDivider
        )
    }
}

@Composable
internal fun ReceiptSerratedBottomEdge(
    paperColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(9.dp)
    ) {
        val toothWidth = 12.dp.toPx()
        val count = (size.width / toothWidth).toInt().coerceAtLeast(10)
        val step = size.width / count
        val h = size.height

        val fillPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            for (i in count - 1 downTo 0) {
                val xMid = (i + 0.5f) * step
                val xStart = i * step
                lineTo(xMid, h - 1.dp.toPx())
                lineTo(xStart, 0f)
            }
            close()
        }
        drawPath(path = fillPath, color = paperColor)

        val strokePath = Path().apply {
            moveTo(0f, 0f)
            for (i in 0 until count) {
                val xMid = (i + 0.5f) * step
                val xNext = (i + 1) * step
                lineTo(xMid, h - 1.dp.toPx())
                lineTo(xNext, 0f)
            }
        }
        drawPath(
            path = strokePath,
            color = borderColor,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
internal fun ReceiptPerforatedDivider(
    notchColor: Color,
    modifier: Modifier = Modifier
) {
    val dividerColor = MaterialTheme.toyaColors.receiptDivider
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val centerY = size.height / 2f
        val eyeletRadius = 3.dp.toPx()
        val leftCenterX = eyeletRadius + 0.5.dp.toPx()
        val rightCenterX = size.width - eyeletRadius - 0.5.dp.toPx()
        drawLine(
            color = dividerColor,
            start = Offset(leftCenterX + eyeletRadius + 4.dp.toPx(), centerY),
            end = Offset(rightCenterX - eyeletRadius - 4.dp.toPx(), centerY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
        )
        drawCircle(
            color = notchColor,
            radius = eyeletRadius,
            center = Offset(leftCenterX, centerY)
        )
        drawCircle(
            color = dividerColor,
            radius = eyeletRadius,
            center = Offset(leftCenterX, centerY),
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = notchColor,
            radius = eyeletRadius,
            center = Offset(rightCenterX, centerY)
        )
        drawCircle(
            color = dividerColor,
            radius = eyeletRadius,
            center = Offset(rightCenterX, centerY),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
internal fun ReceiptDashedDivider(modifier: Modifier = Modifier) {
    val dividerColor = MaterialTheme.toyaColors.receiptDivider
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
    ) {
        val y = size.height / 2f
        drawLine(
            color = dividerColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
        )
    }
}

@Composable
internal fun ReceiptInfoRow(
    label: String,
    value: String
) {
    val toyaColors = MaterialTheme.toyaColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = toyaColors.receiptMuted,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = TextStyleOrDefault(value),
            color = toyaColors.receiptOnSurface,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun TextStyleOrDefault(value: String) =
    if (value.any { it.isDigit() }) {
        ToyaNumericTypography.receiptValue
    } else {
        MaterialTheme.typography.bodySmall.copy(
            fontFamily = ToyaMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum"
        )
    }
