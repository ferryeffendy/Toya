package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.icons.*
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.toyaColors

/**
 * Wadah ikon presisi bergaya Iconixto Linear:
 * badge bulat dengan border halus untuk menampung ikon sistem.
 */
@Composable
fun ToyaIconBadge(
    containerColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = ToyaIconSize.badgeMd,
    cornerRadius: Dp = ToyaRadius.pill,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        border = if (borderColor == Color.Transparent || borderColor == containerColor) {
            null
        } else {
            BorderStroke(1.dp, borderColor.copy(alpha = 0.25f))
        },
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center, content = content)
    }
}

// ============================================================================
// ICONIXTO LINEAR GLYPHS — Delegasi Ikon Domain Depot Air Minum TOYA
// ============================================================================

/**
 * 1. GALON 19L GLYPH (Iconixto Linear WaterGallon / WaterGallonRo)
 */
@Composable
fun HydroGalonIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    isRoVariant: Boolean = false,
    filled: Boolean = false
) {
    Icon(
        imageVector = if (isRoVariant) IconixtoIcons.Linear.WaterGallonRo else IconixtoIcons.Linear.WaterGallon,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

/**
 * Tetes / Botol Air Instrumen (Iconixto Linear WaterBottle)
 */
@Composable
fun HydroDropletSparkIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = IconixtoIcons.Linear.WaterBottle,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

/**
 * 2. PELANGGAN (Iconixto Linear People)
 */
@Composable
fun HydroCustomerDropIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    Icon(
        imageVector = IconixtoIcons.Linear.People,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

/**
 * 3. PENGELUARAN (Iconixto Linear ExpenseFlow)
 */
@Composable
fun HydroExpenseFlowIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    Icon(
        imageVector = IconixtoIcons.Linear.ExpenseFlow,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

/**
 * 4. LAPORAN (Iconixto Linear TrendingUp)
 */
@Composable
fun HydroReportChartIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    Icon(
        imageVector = IconixtoIcons.Linear.TrendingUp,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

/**
 * 5. NOTA / STRUK (Iconixto Linear ClipboardNote)
 */
@Composable
fun HydroReceiptNoteIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    Icon(
        imageVector = IconixtoIcons.Linear.ClipboardNote,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

/**
 * 6. KURIR ANTAR (Iconixto Linear LocalShipping)
 */
@Composable
fun HydroCourierWaveIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    Icon(
        imageVector = IconixtoIcons.Linear.LocalShipping,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

/**
 * 7. TOREN / TANGKI AIR (Iconixto Linear WaterTank)
 */
@Composable
fun HydroTorenLevelIcon(
    isLow: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val resolvedTint = if (isLow) MaterialTheme.toyaColors.warning else tint
    Icon(
        imageVector = IconixtoIcons.Linear.WaterTank,
        contentDescription = null,
        tint = resolvedTint,
        modifier = modifier
    )
}

/**
 * 8. KURAS & BILAS TOREN (Iconixto Linear WaterTankFlush)
 */
@Composable
fun HydroTorenFlushIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = IconixtoIcons.Linear.WaterTankFlush,
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}
