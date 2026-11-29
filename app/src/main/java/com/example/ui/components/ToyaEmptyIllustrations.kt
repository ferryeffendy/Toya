package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.toyaColors

/**
 * Lima kategori ilustrasi empty-state TOYA bergaya Hydro-Instrument RO:
 * kisi kalibrasi presisi, goresan StrokeCap.Square/StrokeJoin.Miter, dan aksen instrumen.
 */
enum class ToyaEmptyType {
    LAPORAN,
    TRANSAKSI,
    DEPOT,
    KASBON,
    PELANGGAN
}

/**
 * Ilustrasi teknis Hydro-Instrument RO untuk kondisi kosong di seluruh layar TOYA.
 */
@Composable
fun ToyaEmptyIllustration(
    type: ToyaEmptyType,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    compact: Boolean = false,
    description: String? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val toya = MaterialTheme.toyaColors

    val primaryColor = accentColor
    val secondaryColor = toya.success
    val inkColor = colorScheme.onSurface
    val surfaceFill = toya.sheetSurface
    val haloFill = toya.pastelBlueCard
    val gridColor = colorScheme.outlineVariant.copy(alpha = if (toya.isDark) 0.55f else 0.75f)
    val mutedLine = colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val blueprintFill = primaryColor.copy(alpha = if (toya.isDark) 0.20f else 0.14f)

    val semanticModifier = if (!description.isNullOrBlank()) {
        modifier.semantics { contentDescription = description }
    } else {
        modifier
    }

    Canvas(
        modifier = semanticModifier.size(
            width = if (compact) 136.dp else 172.dp,
            height = if (compact) 88.dp else 112.dp
        )
    ) {
        val strokeWidth = 1.75.dp.toPx()
        drawHydroCalibrationBackdrop(
            panelHalo = haloFill,
            gridColor = gridColor,
            accentColor = primaryColor,
            toskaAccent = colorScheme.secondary
        )
        when (type) {
            ToyaEmptyType.LAPORAN -> drawLaporanInstrument(
                strokeWidth = strokeWidth,
                primary = primaryColor,
                secondary = secondaryColor,
                ink = inkColor,
                surfaceFill = surfaceFill,
                panelFill = blueprintFill
            )

            ToyaEmptyType.TRANSAKSI -> drawTransaksiInstrument(
                strokeWidth = strokeWidth,
                primary = primaryColor,
                secondary = secondaryColor,
                ink = inkColor,
                surfaceFill = surfaceFill,
                panelFill = blueprintFill,
                mutedLine = mutedLine
            )

            ToyaEmptyType.DEPOT -> drawDepotInstrument(
                strokeWidth = strokeWidth,
                primary = primaryColor,
                secondary = secondaryColor,
                ink = inkColor,
                surfaceFill = surfaceFill,
                panelFill = blueprintFill
            )

            ToyaEmptyType.KASBON -> drawKasbonInstrument(
                strokeWidth = strokeWidth,
                primary = primaryColor,
                success = toya.success,
                successFill = toya.successContainer,
                ink = inkColor,
                surfaceFill = surfaceFill,
                panelFill = blueprintFill,
                mutedLine = mutedLine
            )

            ToyaEmptyType.PELANGGAN -> drawPelangganInstrument(
                strokeWidth = strokeWidth,
                primary = primaryColor,
                secondary = secondaryColor,
                ink = inkColor,
                surfaceFill = surfaceFill,
                panelFill = blueprintFill,
                mutedLine = mutedLine
            )
        }
    }
}

private fun DrawScope.drawHydroCalibrationBackdrop(
    panelHalo: Color,
    gridColor: Color,
    accentColor: Color,
    toskaAccent: Color
) {
    val w = size.width
    val h = size.height
    val hairline = 1.dp.toPx()

    // Soft Organic Air backdrop plate with subtle azure-to-toska water wave shimmer
    val plateTl = Offset(w * 0.12f, h * 0.08f)
    val plateSz = Size(w * 0.76f, h * 0.84f)
    val plateCorner = 16.dp.toPx()
    val plateCr = CornerRadius(plateCorner, plateCorner)
    val platePath = Path().apply {
        addRoundRect(
            RoundRect(
                left = plateTl.x,
                top = plateTl.y,
                right = plateTl.x + plateSz.width,
                bottom = plateTl.y + plateSz.height,
                cornerRadius = plateCr
            )
        )
    }

    drawRoundRect(color = panelHalo, topLeft = plateTl, size = plateSz, cornerRadius = plateCr)
    clipPath(platePath) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    toskaAccent.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(w * 0.76f, h * 0.24f),
                radius = w * 0.42f
            ),
            radius = w * 0.42f,
            center = Offset(w * 0.76f, h * 0.24f)
        )
        val softWave = Path().apply {
            moveTo(plateTl.x, plateTl.y + plateSz.height * 0.76f)
            cubicTo(
                w * 0.34f, plateTl.y + plateSz.height * 0.66f,
                w * 0.62f, plateTl.y + plateSz.height * 0.86f,
                plateTl.x + plateSz.width, plateTl.y + plateSz.height * 0.72f
            )
            lineTo(plateTl.x + plateSz.width, plateTl.y + plateSz.height)
            lineTo(plateTl.x, plateTl.y + plateSz.height)
            close()
        }
        drawPath(
            path = softWave,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.10f),
                    toskaAccent.copy(alpha = 0.16f)
                )
            )
        )
    }
    drawRoundRect(
        color = gridColor,
        topLeft = plateTl,
        size = plateSz,
        cornerRadius = plateCr,
        style = Stroke(width = hairline, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Subtle soft circular status dots
    drawCircle(
        color = accentColor.copy(alpha = 0.45f),
        radius = 2.2.dp.toPx(),
        center = Offset(w * 0.19f, h * 0.18f)
    )
    drawCircle(
        color = toskaAccent.copy(alpha = 0.38f),
        radius = 2.0.dp.toPx(),
        center = Offset(w * 0.81f, h * 0.18f)
    )
}

private fun DrawScope.drawLaporanInstrument(
    strokeWidth: Float,
    primary: Color,
    secondary: Color,
    ink: Color,
    surfaceFill: Color,
    panelFill: Color
) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val barW = w * 0.095f
    val cr = CornerRadius(5.dp.toPx(), 5.dp.toPx())
    val bars = listOf(
        Pair(0.25f, 0.58f),
        Pair(0.38f, 0.44f),
        Pair(0.51f, 0.34f),
        Pair(0.64f, 0.22f)
    )
    bars.forEachIndexed { idx, (xFrac, topFrac) ->
        val tl = Offset(w * xFrac, h * topFrac)
        val sz = Size(barW, h * 0.80f - tl.y)
        drawRoundRect(surfaceFill, tl, sz, cr)
        drawRoundRect(if (idx == 3) primary.copy(alpha = 0.26f) else panelFill, tl, sz, cr)
        drawRoundRect(if (idx == 3) primary else ink.copy(alpha = 0.85f), tl, sz, cr, style = stroke)
    }

    val trend = Path().apply {
        moveTo(w * 0.29f, h * 0.52f)
        lineTo(w * 0.43f, h * 0.38f)
        lineTo(w * 0.56f, h * 0.30f)
        lineTo(w * 0.74f, h * 0.18f)
    }
    drawPath(trend, color = secondary, style = stroke)
    drawCircle(
        color = secondary,
        radius = 3.2.dp.toPx(),
        center = Offset(w * 0.74f, h * 0.18f)
    )
}

private fun DrawScope.drawTransaksiInstrument(
    strokeWidth: Float,
    primary: Color,
    secondary: Color,
    ink: Color,
    surfaceFill: Color,
    panelFill: Color,
    mutedLine: Color
) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val tl = Offset(w * 0.29f, h * 0.16f)
    val sz = Size(w * 0.40f, h * 0.68f)
    val cr = CornerRadius(7.dp.toPx(), 7.dp.toPx())
    drawRoundRect(surfaceFill, tl, sz, cr)
    drawRoundRect(ink.copy(alpha = 0.85f), tl, sz, cr, style = stroke)

    drawRoundRect(
        color = panelFill,
        topLeft = Offset(w * 0.35f, h * 0.24f),
        size = Size(w * 0.28f, h * 0.11f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    drawLine(mutedLine, Offset(w * 0.35f, h * 0.46f), Offset(w * 0.63f, h * 0.46f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
    drawLine(mutedLine, Offset(w * 0.35f, h * 0.57f), Offset(w * 0.57f, h * 0.57f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
    drawLine(primary, Offset(w * 0.35f, h * 0.68f), Offset(w * 0.63f, h * 0.68f), strokeWidth = strokeWidth * 1.1f, cap = StrokeCap.Round)

    val badgeCenter = Offset(w * 0.70f, h * 0.28f)
    val badgeR = 9.dp.toPx()
    drawCircle(surfaceFill, radius = badgeR, center = badgeCenter)
    drawCircle(secondary.copy(alpha = 0.18f), radius = badgeR, center = badgeCenter)
    drawCircle(secondary, radius = badgeR, center = badgeCenter, style = stroke)
    drawCircle(color = secondary, radius = 2.6.dp.toPx(), center = badgeCenter)
}

private fun DrawScope.drawDepotInstrument(
    strokeWidth: Float,
    primary: Color,
    secondary: Color,
    ink: Color,
    surfaceFill: Color,
    panelFill: Color
) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

    drawLine(ink.copy(alpha = 0.35f), Offset(w * 0.18f, h * 0.82f), Offset(w * 0.82f, h * 0.82f), strokeWidth = strokeWidth, cap = StrokeCap.Round)

    val capCr = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
    drawRoundRect(surfaceFill, Offset(w * 0.29f, h * 0.19f), Size(w * 0.10f, h * 0.07f), capCr)
    drawRoundRect(primary, Offset(w * 0.29f, h * 0.19f), Size(w * 0.10f, h * 0.07f), capCr, style = stroke)
    val galon = Path().apply {
        moveTo(w * 0.29f, h * 0.26f)
        lineTo(w * 0.22f, h * 0.38f)
        lineTo(w * 0.22f, h * 0.82f)
        lineTo(w * 0.46f, h * 0.82f)
        lineTo(w * 0.46f, h * 0.38f)
        lineTo(w * 0.39f, h * 0.26f)
        close()
    }
    drawPath(galon, color = surfaceFill)
    drawPath(galon, color = panelFill)
    drawPath(galon, color = primary, style = stroke)
    drawLine(primary, Offset(w * 0.24f, h * 0.55f), Offset(w * 0.44f, h * 0.55f), strokeWidth = strokeWidth, cap = StrokeCap.Round)

    val cargoTl = Offset(w * 0.52f, h * 0.42f)
    val cargoSz = Size(w * 0.18f, h * 0.30f)
    val cargoCr = CornerRadius(5.dp.toPx(), 5.dp.toPx())
    drawRoundRect(surfaceFill, cargoTl, cargoSz, cargoCr)
    drawRoundRect(ink.copy(alpha = 0.85f), cargoTl, cargoSz, cargoCr, style = stroke)

    val cab = Path().apply {
        moveTo(w * 0.70f, h * 0.50f)
        lineTo(w * 0.77f, h * 0.50f)
        lineTo(w * 0.81f, h * 0.60f)
        lineTo(w * 0.81f, h * 0.72f)
        lineTo(w * 0.70f, h * 0.72f)
        close()
    }
    drawPath(cab, color = surfaceFill)
    drawPath(cab, color = secondary.copy(alpha = 0.16f))
    drawPath(cab, color = ink.copy(alpha = 0.85f), style = stroke)

    val wheelR = h * 0.072f
    listOf(w * 0.58f, w * 0.75f).forEach { cx ->
        drawCircle(surfaceFill, radius = wheelR, center = Offset(cx, h * 0.74f))
        drawCircle(ink.copy(alpha = 0.85f), radius = wheelR, center = Offset(cx, h * 0.74f), style = stroke)
    }
}

private fun DrawScope.drawKasbonInstrument(
    strokeWidth: Float,
    primary: Color,
    success: Color,
    successFill: Color,
    ink: Color,
    surfaceFill: Color,
    panelFill: Color,
    mutedLine: Color
) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val bookTl = Offset(w * 0.24f, h * 0.22f)
    val bookSz = Size(w * 0.46f, h * 0.56f)
    val bookCr = CornerRadius(7.dp.toPx(), 7.dp.toPx())
    drawRoundRect(surfaceFill, bookTl, bookSz, bookCr)
    drawRoundRect(panelFill, bookTl, Size(bookSz.width, h * 0.16f), bookCr)
    drawRoundRect(ink.copy(alpha = 0.85f), bookTl, bookSz, bookCr, style = stroke)

    drawLine(mutedLine, Offset(w * 0.31f, h * 0.50f), Offset(w * 0.55f, h * 0.50f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
    drawLine(mutedLine, Offset(w * 0.31f, h * 0.62f), Offset(w * 0.49f, h * 0.62f), strokeWidth = strokeWidth, cap = StrokeCap.Round)

    val badgeCenter = Offset(w * 0.69f, h * 0.66f)
    val badgeR = h * 0.16f
    drawCircle(surfaceFill, radius = badgeR, center = badgeCenter)
    drawCircle(successFill, radius = badgeR, center = badgeCenter)
    drawCircle(success, radius = badgeR, center = badgeCenter, style = stroke)

    val check = Path().apply {
        moveTo(badgeCenter.x - w * 0.045f, badgeCenter.y)
        lineTo(badgeCenter.x - w * 0.01f, badgeCenter.y + h * 0.055f)
        lineTo(badgeCenter.x + w * 0.055f, badgeCenter.y - h * 0.055f)
    }
    drawPath(check, color = success, style = stroke)
}

private fun DrawScope.drawPelangganInstrument(
    strokeWidth: Float,
    primary: Color,
    secondary: Color,
    ink: Color,
    surfaceFill: Color,
    panelFill: Color,
    mutedLine: Color
) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val cardTl = Offset(w * 0.21f, h * 0.20f)
    val cardSz = Size(w * 0.58f, h * 0.60f)
    val cardCr = CornerRadius(8.dp.toPx(), 8.dp.toPx())
    drawRoundRect(surfaceFill, cardTl, cardSz, cardCr)
    drawRoundRect(ink.copy(alpha = 0.85f), cardTl, cardSz, cardCr, style = stroke)

    val avatarCenter = Offset(w * 0.37f, h * 0.50f)
    val avatarR = h * 0.15f
    drawCircle(panelFill, radius = avatarR, center = avatarCenter)
    drawCircle(primary, radius = avatarR, center = avatarCenter, style = Stroke(strokeWidth * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(primary, radius = h * 0.052f, center = Offset(avatarCenter.x, avatarCenter.y - h * 0.025f))

    drawLine(ink.copy(alpha = 0.85f), Offset(w * 0.51f, h * 0.38f), Offset(w * 0.71f, h * 0.38f), strokeWidth = strokeWidth * 1.1f, cap = StrokeCap.Round)
    drawLine(mutedLine, Offset(w * 0.51f, h * 0.51f), Offset(w * 0.69f, h * 0.51f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
    drawLine(secondary, Offset(w * 0.51f, h * 0.64f), Offset(w * 0.64f, h * 0.64f), strokeWidth = strokeWidth, cap = StrokeCap.Round)
}
