package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.example.R
import com.example.ui.icons.AccountBalanceWallet
import com.example.ui.icons.Assessment
import com.example.ui.icons.Home
import com.example.ui.icons.IconixtoIcons
import com.example.ui.icons.Inventory2
import com.example.ui.icons.LocalShipping
import com.example.ui.icons.People
import com.example.ui.icons.PointOfSale
import com.example.ui.icons.Settings
import com.example.ui.icons.WaterDrop
import com.example.ui.theme.ToyaIconSize
import com.example.viewmodel.ToyaScreen

/**
 * Definisi tunggal destinasi navigasi utama TOYA untuk Navigasi Bawah Aqua Clean (4 tab)
 * dan NavigationRail.
 */
@Immutable
data class ToyaNavDestination(
    val screen: ToyaScreen,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

/**
 * Merender ikon navigasi TOYA bergaya Aqua Clean yang bersih, modern, dan mudah dikenali:
 * - Beranda: siluet rumah solid/halus
 * - Kasir: kartu kasir/uang dengan titik indikator di tengah
 * - Perawatan: siluet tetesan air RO murni
 * - Laporan: 3 batang grafik naik berujung membulat
 */
@Composable
fun ToyaNavDuotoneIcon(
    screen: ToyaScreen,
    selected: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val semanticModifier = if (!contentDescription.isNullOrBlank()) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else {
        modifier
    }

    Canvas(modifier = semanticModifier.size(ToyaIconSize.xl)) {
        val w = size.width
        val h = size.height
        val sw = (size.minDimension * if (selected) 0.095f else 0.085f).coerceAtLeast(1.6f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val fillColor = tint.copy(alpha = if (selected) 0.24f else 0f)
        val roundRadius = CornerRadius(w * 0.12f, w * 0.12f)
        val barRadius = CornerRadius(w * 0.08f, w * 0.08f)

        when (screen) {
            ToyaScreen.DASHBOARD -> {
                // Siluet rumah lembut: garis linear saat non-aktif, solid membulat saat aktif
                val house = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.85f, h * 0.44f)
                    lineTo(w * 0.79f, h * 0.44f)
                    lineTo(w * 0.79f, h * 0.84f)
                    lineTo(w * 0.21f, h * 0.84f)
                    lineTo(w * 0.21f, h * 0.44f)
                    lineTo(w * 0.15f, h * 0.44f)
                    close()
                }
                if (selected) {
                    drawPath(house, color = tint)
                } else {
                    drawPath(house, color = tint, style = stroke)
                }
            }

            ToyaScreen.TRANSAKSI -> {
                // Kartu kasir/pembayaran: garis linear saat non-aktif, duotone solid lembut saat aktif
                val tl = Offset(w * 0.14f, h * 0.24f)
                val body = Size(w * 0.72f, h * 0.52f)
                if (selected) {
                    drawRoundRect(tint.copy(alpha = 0.22f), tl, body, roundRadius)
                }
                drawRoundRect(tint, tl, body, roundRadius, style = stroke)
                if (selected) {
                    drawCircle(
                        color = tint,
                        radius = w * 0.11f,
                        center = Offset(w * 0.50f, h * 0.50f)
                    )
                } else {
                    drawCircle(
                        color = tint,
                        radius = w * 0.095f,
                        center = Offset(w * 0.50f, h * 0.50f),
                        style = stroke
                    )
                }
            }

            ToyaScreen.PERAWATAN -> {
                // Siluet tetesan air RO murni: linear outline saat non-aktif, solid penuh saat aktif
                val droplet = Path().apply {
                    moveTo(w * 0.50f, h * 0.13f)
                    cubicTo(
                        w * 0.50f, h * 0.13f,
                        w * 0.80f, h * 0.46f,
                        w * 0.80f, h * 0.62f
                    )
                    cubicTo(
                        w * 0.80f, h * 0.78f,
                        w * 0.67f, h * 0.88f,
                        w * 0.50f, h * 0.88f
                    )
                    cubicTo(
                        w * 0.33f, h * 0.88f,
                        w * 0.20f, h * 0.78f,
                        w * 0.20f, h * 0.62f
                    )
                    cubicTo(
                        w * 0.20f, h * 0.46f,
                        w * 0.50f, h * 0.13f,
                        w * 0.50f, h * 0.13f
                    )
                    close()
                }
                if (selected) {
                    drawPath(droplet, color = tint)
                } else {
                    drawPath(droplet, color = tint, style = stroke)
                }
            }

            ToyaScreen.LAPORAN -> {
                // 3 batang grafik naik membulat: outline linear saat non-aktif, solid saat aktif
                val bars = listOf(
                    Triple(0.17f, 0.54f, 0.32f),
                    Triple(0.42f, 0.34f, 0.52f),
                    Triple(0.67f, 0.16f, 0.70f)
                )
                bars.forEach { (x, top, heightF) ->
                    if (selected) {
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(w * x, h * top),
                            size = Size(w * 0.16f, h * heightF),
                            cornerRadius = barRadius
                        )
                    } else {
                        drawRoundRect(
                            color = tint,
                            topLeft = Offset(w * x, h * top),
                            size = Size(w * 0.16f, h * heightF),
                            cornerRadius = barRadius,
                            style = stroke
                        )
                    }
                }
            }

            ToyaScreen.PELANGGAN -> {
                if (selected) {
                    drawCircle(fillColor, radius = w * 0.15f, center = Offset(w * 0.40f, h * 0.31f))
                }
                drawCircle(tint, radius = w * 0.15f, center = Offset(w * 0.40f, h * 0.31f), style = stroke)
                val shoulders = Path().apply {
                    moveTo(w * 0.14f, h * 0.84f)
                    lineTo(w * 0.14f, h * 0.66f)
                    lineTo(w * 0.24f, h * 0.56f)
                    lineTo(w * 0.56f, h * 0.56f)
                    lineTo(w * 0.66f, h * 0.66f)
                    lineTo(w * 0.66f, h * 0.84f)
                    close()
                }
                if (selected) drawPath(shoulders, color = fillColor)
                drawPath(shoulders, color = tint, style = stroke)
                drawCircle(tint, radius = w * 0.105f, center = Offset(w * 0.73f, h * 0.38f), style = stroke)
                val sideShoulder = Path().apply {
                    moveTo(w * 0.72f, h * 0.58f)
                    lineTo(w * 0.82f, h * 0.58f)
                    lineTo(w * 0.88f, h * 0.66f)
                    lineTo(w * 0.88f, h * 0.84f)
                }
                drawPath(sideShoulder, color = tint, style = stroke)
            }

            ToyaScreen.PENGELUARAN -> {
                val tl = Offset(w * 0.14f, h * 0.22f)
                val sz = Size(w * 0.72f, h * 0.58f)
                if (selected) drawRoundRect(fillColor, tl, sz, roundRadius)
                drawRoundRect(tint, tl, sz, roundRadius, style = stroke)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.58f, h * 0.43f),
                    size = Size(w * 0.28f, h * 0.18f),
                    cornerRadius = barRadius,
                    style = stroke
                )
                drawCircle(
                    color = tint,
                    radius = w * 0.04f,
                    center = Offset(w * 0.69f, h * 0.52f)
                )
            }

            ToyaScreen.PRODUK -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.37f, h * 0.12f),
                    size = Size(w * 0.26f, h * 0.11f),
                    cornerRadius = barRadius,
                    style = stroke
                )
                val tank = Path().apply {
                    moveTo(w * 0.37f, h * 0.23f)
                    lineTo(w * 0.22f, h * 0.37f)
                    lineTo(w * 0.22f, h * 0.86f)
                    lineTo(w * 0.78f, h * 0.86f)
                    lineTo(w * 0.78f, h * 0.37f)
                    lineTo(w * 0.63f, h * 0.23f)
                    close()
                }
                if (selected) drawPath(tank, color = fillColor)
                drawPath(tank, color = tint, style = stroke)
                drawLine(tint, Offset(w * 0.26f, h * 0.58f), Offset(w * 0.74f, h * 0.58f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
            }

            ToyaScreen.KURIR -> {
                val tl = Offset(w * 0.12f, h * 0.26f)
                val sz = Size(w * 0.48f, h * 0.42f)
                if (selected) drawRoundRect(fillColor, tl, sz, barRadius)
                drawRoundRect(tint, tl, sz, barRadius, style = stroke)
                val cab = Path().apply {
                    moveTo(w * 0.60f, h * 0.38f)
                    lineTo(w * 0.78f, h * 0.38f)
                    lineTo(w * 0.88f, h * 0.50f)
                    lineTo(w * 0.88f, h * 0.68f)
                    lineTo(w * 0.60f, h * 0.68f)
                    close()
                }
                if (selected) drawPath(cab, color = fillColor)
                drawPath(cab, color = tint, style = stroke)
                drawCircle(tint, radius = w * 0.085f, center = Offset(w * 0.30f, h * 0.76f), style = stroke)
                drawCircle(tint, radius = w * 0.085f, center = Offset(w * 0.74f, h * 0.76f), style = stroke)
            }

            ToyaScreen.SETTINGS -> {
                val minDim = size.minDimension
                val cx = w * 0.50f
                val cy = h * 0.50f
                val outerR = minDim * 0.405f
                val innerR = minDim * 0.292f
                val hubOuterR = minDim * 0.148f
                val hubCoreR = minDim * 0.056f
                val teeth = 8
                val stepDeg = 360f / teeth
                val halfStep = stepDeg * 0.5f

                fun px(deg: Float, r: Float): Float = cx + r * cos(deg * (PI / 180.0)).toFloat()
                fun py(deg: Float, r: Float): Float = cy + r * sin(deg * (PI / 180.0)).toFloat()

                val gearPath = Path().apply {
                    for (i in 0 until teeth) {
                        val c = -90f + i * stepDeg
                        val vStart = c - halfStep
                        val vEnd = c + halfStep
                        if (i == 0) {
                            moveTo(px(vStart, innerR), py(vStart, innerR))
                        }
                        quadraticTo(
                            px(c - halfStep * 0.78f, innerR - minDim * 0.005f),
                            py(c - halfStep * 0.78f, innerR - minDim * 0.005f),
                            px(c - halfStep * 0.60f, innerR),
                            py(c - halfStep * 0.60f, innerR)
                        )
                        cubicTo(
                            px(c - halfStep * 0.45f, innerR),
                            py(c - halfStep * 0.45f, innerR),
                            px(c - halfStep * 0.42f, outerR),
                            py(c - halfStep * 0.42f, outerR),
                            px(c - halfStep * 0.25f, outerR),
                            py(c - halfStep * 0.25f, outerR)
                        )
                        quadraticTo(
                            px(c, outerR + minDim * 0.01f),
                            py(c, outerR + minDim * 0.01f),
                            px(c + halfStep * 0.25f, outerR),
                            py(c + halfStep * 0.25f, outerR)
                        )
                        cubicTo(
                            px(c + halfStep * 0.42f, outerR),
                            py(c + halfStep * 0.42f, outerR),
                            px(c + halfStep * 0.45f, innerR),
                            py(c + halfStep * 0.45f, innerR),
                            px(c + halfStep * 0.60f, innerR),
                            py(c + halfStep * 0.60f, innerR)
                        )
                        quadraticTo(
                            px(c + halfStep * 0.78f, innerR - minDim * 0.005f),
                            py(c + halfStep * 0.78f, innerR - minDim * 0.005f),
                            px(vEnd, innerR),
                            py(vEnd, innerR)
                        )
                    }
                    close()
                }
                val duotoneRing = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addPath(gearPath)
                    addOval(Rect(cx - hubOuterR, cy - hubOuterR, cx + hubOuterR, cy + hubOuterR))
                }
                drawPath(duotoneRing, color = tint.copy(alpha = if (selected) 0.30f else 0.16f))
                drawPath(gearPath, color = tint, style = stroke)
                drawCircle(tint.copy(alpha = if (selected) 0.40f else 0.20f), radius = hubOuterR, center = Offset(cx, cy))
                drawCircle(tint, radius = hubOuterR, center = Offset(cx, cy), style = stroke)
                drawCircle(tint, radius = hubCoreR, center = Offset(cx, cy))
            }

            ToyaScreen.HELP_CENTER -> {
                val r = size.minDimension * 0.38f
                val c = Offset(w * 0.50f, h * 0.50f)
                if (selected) drawCircle(fillColor, radius = r, center = c)
                drawCircle(tint, radius = r, center = c, style = stroke)
                val qPath = Path().apply {
                    moveTo(w * 0.41f, h * 0.39f)
                    cubicTo(w * 0.41f, h * 0.31f, w * 0.59f, h * 0.31f, w * 0.59f, h * 0.41f)
                    cubicTo(w * 0.59f, h * 0.48f, w * 0.50f, h * 0.50f, w * 0.50f, h * 0.57f)
                }
                drawPath(qPath, color = tint, style = stroke)
                drawCircle(tint, radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.69f))
            }

            ToyaScreen.SUPER_ADMIN -> {
                val shield = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.80f, h * 0.27f)
                    lineTo(w * 0.80f, h * 0.53f)
                    cubicTo(w * 0.80f, h * 0.72f, w * 0.66f, h * 0.82f, w * 0.50f, h * 0.88f)
                    cubicTo(w * 0.34f, h * 0.82f, w * 0.20f, h * 0.72f, w * 0.20f, h * 0.53f)
                    lineTo(w * 0.20f, h * 0.27f)
                    close()
                }
                drawPath(shield, color = fillColor)
                drawPath(shield, color = tint, style = stroke)
            }
        }
    }
}

object ToyaNavIcons {
    private val dashboard = ToyaNavDestination(
        screen = ToyaScreen.DASHBOARD,
        labelRes = R.string.nav_rail_dashboard,
        selectedIcon = IconixtoIcons.Bulk.Home,
        unselectedIcon = IconixtoIcons.Linear.Home
    )
    private val transaksi = ToyaNavDestination(
        screen = ToyaScreen.TRANSAKSI,
        labelRes = R.string.nav_rail_transaksi,
        selectedIcon = IconixtoIcons.Bulk.PointOfSale,
        unselectedIcon = IconixtoIcons.Linear.PointOfSale
    )
    private val pelanggan = ToyaNavDestination(
        screen = ToyaScreen.PELANGGAN,
        labelRes = R.string.nav_rail_pelanggan,
        selectedIcon = IconixtoIcons.Bulk.People,
        unselectedIcon = IconixtoIcons.Linear.People
    )
    private val pengeluaran = ToyaNavDestination(
        screen = ToyaScreen.PENGELUARAN,
        labelRes = R.string.nav_rail_pengeluaran,
        selectedIcon = IconixtoIcons.Bulk.AccountBalanceWallet,
        unselectedIcon = IconixtoIcons.Linear.AccountBalanceWallet
    )
    private val laporan = ToyaNavDestination(
        screen = ToyaScreen.LAPORAN,
        labelRes = R.string.nav_rail_laporan,
        selectedIcon = IconixtoIcons.Bulk.Assessment,
        unselectedIcon = IconixtoIcons.Linear.Assessment
    )
    private val perawatan = ToyaNavDestination(
        screen = ToyaScreen.PERAWATAN,
        labelRes = R.string.nav_bar_perawatan,
        selectedIcon = IconixtoIcons.Bulk.WaterDrop,
        unselectedIcon = IconixtoIcons.Linear.WaterDrop
    )
    private val produk = ToyaNavDestination(
        screen = ToyaScreen.PRODUK,
        labelRes = R.string.nav_rail_produk,
        selectedIcon = IconixtoIcons.Bulk.Inventory2,
        unselectedIcon = IconixtoIcons.Linear.Inventory2
    )
    private val kurir = ToyaNavDestination(
        screen = ToyaScreen.KURIR,
        labelRes = R.string.nav_rail_kurir,
        selectedIcon = IconixtoIcons.Bulk.LocalShipping,
        unselectedIcon = IconixtoIcons.Linear.LocalShipping
    )
    private val settings = ToyaNavDestination(
        screen = ToyaScreen.SETTINGS,
        labelRes = R.string.nav_rail_settings,
        selectedIcon = IconixtoIcons.Bulk.Settings,
        unselectedIcon = IconixtoIcons.Linear.Settings
    )

    fun railDestinations(isKaryawan: Boolean): List<ToyaNavDestination> = buildList {
        add(dashboard)
        add(pelanggan)
        add(transaksi)
        if (!isKaryawan) {
            add(pengeluaran)
            add(laporan)
            add(perawatan)
            add(produk)
            add(kurir)
            add(settings)
        }
    }

    /**
     * Tab Navigasi Bawah:
     * Pemilik: Beranda, Pelanggan, Kasir, Biaya (Pengeluaran), Laporan
     * Karyawan (dibatasi): Beranda, Pelanggan, Kasir
     */
    fun bottomDestinations(isKaryawan: Boolean): List<ToyaNavDestination> = buildList {
        add(dashboard)
        add(pelanggan)
        add(transaksi)
        if (!isKaryawan) {
            add(pengeluaran)
            add(laporan)
        }
    }
}
