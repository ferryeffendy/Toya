package com.example.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Pusat definisi sistem ikon UI TOYA POS bergaya Iconixto Icons v2.4.1:
 * - Grid standar 24×24dp dengan skala optik 1.10x agar ikon penuh dan tegas di layar POS
 * - [Linear]: garis membulat halus 1.75dp (StrokeCap.Round, StrokeJoin.Round) untuk kondisi default
 * - [Bulk]: lapisan dasar lembut (opasitas 40%) + detail utama solid (opasitas 100%) untuk status aktif
 *
 * Seluruh warna otomatis mengikuti `tint` dari `MaterialTheme.colorScheme` / `toyaColors` (Light & Dark Mode).
 */
object IconixtoIcons {
    const val VIEWPORT_SIZE = 24f
    const val LINEAR_STROKE_WIDTH = 1.75f
    const val BULK_BASE_ALPHA = 0.40f
    const val BULK_ACCENT_ALPHA = 1.0f
    const val OPTICAL_SCALE = 1.10f

    /** Varian garis membulat halus 1.75dp khas Iconixto Linear untuk kondisi default/non-aktif. */
    object Linear

    /** Varian siluet dua opasitas / solid khas Iconixto Bulk untuk status aktif, tab terpilih, dan lencana status. */
    object Bulk
}

internal fun iconixtoVector(
    name: String,
    autoMirror: Boolean = false,
    block: ImageVector.Builder.() -> Unit
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = IconixtoIcons.VIEWPORT_SIZE,
    viewportHeight = IconixtoIcons.VIEWPORT_SIZE,
    autoMirror = autoMirror
).apply {
    group(
        pivotX = IconixtoIcons.VIEWPORT_SIZE / 2f,
        pivotY = IconixtoIcons.VIEWPORT_SIZE / 2f,
        scaleX = IconixtoIcons.OPTICAL_SCALE,
        scaleY = IconixtoIcons.OPTICAL_SCALE,
        block = block
    )
}.build()

internal fun ImageVector.Builder.linearStroke(
    strokeWidth: Float = IconixtoIcons.LINEAR_STROKE_WIDTH,
    alpha: Float = 1f,
    pathBuilder: PathBuilder.() -> Unit
) {
    path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeAlpha = alpha,
        strokeLineWidth = strokeWidth,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = pathBuilder
    )
}

internal fun ImageVector.Builder.bulkFill(
    alpha: Float = IconixtoIcons.BULK_BASE_ALPHA,
    fillType: PathFillType = PathFillType.NonZero,
    pathBuilder: PathBuilder.() -> Unit
) {
    path(
        fill = SolidColor(Color.Black),
        fillAlpha = alpha,
        pathFillType = fillType,
        pathBuilder = pathBuilder
    )
}

internal fun ImageVector.Builder.solidFill(
    alpha: Float = IconixtoIcons.BULK_ACCENT_ALPHA,
    fillType: PathFillType = PathFillType.NonZero,
    pathBuilder: PathBuilder.() -> Unit
) {
    path(
        fill = SolidColor(Color.Black),
        fillAlpha = alpha,
        pathFillType = fillType,
        pathBuilder = pathBuilder
    )
}

/**
 * Menggambar persegi panjang membulat halus bergaya squircle Iconixto pada [PathBuilder].
 */
internal fun PathBuilder.roundedRect(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    radius: Float
) {
    val r = radius.coerceAtMost(minOf((right - left) / 2f, (bottom - top) / 2f))
    moveTo(left + r, top)
    lineTo(right - r, top)
    quadTo(right, top, right, top + r)
    lineTo(right, bottom - r)
    quadTo(right, bottom, right - r, bottom)
    lineTo(left + r, bottom)
    quadTo(left, bottom, left, bottom - r)
    lineTo(left, top + r)
    quadTo(left, top, left + r, top)
    close()
}

/**
 * Menggambar lingkaran mulus pada [PathBuilder] menggunakan 2 busur 180 derajat.
 */
internal fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx + r, cy)
    arcTo(
        horizontalEllipseRadius = r,
        verticalEllipseRadius = r,
        theta = 0f,
        isMoreThanHalf = false,
        isPositiveArc = true,
        x1 = cx - r,
        y1 = cy
    )
    arcTo(
        horizontalEllipseRadius = r,
        verticalEllipseRadius = r,
        theta = 0f,
        isMoreThanHalf = false,
        isPositiveArc = true,
        x1 = cx + r,
        y1 = cy
    )
    close()
}
