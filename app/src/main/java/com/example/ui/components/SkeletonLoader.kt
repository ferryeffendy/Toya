package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ToyaBreakpoint
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors

/**
 * Shared shimmer translation progress state provided by [ToyaShimmerHost] so an entire skeleton
 * screen runs on a single [rememberInfiniteTransition] clock without per-frame recompositions.
 */
private val LocalShimmerProgress = compositionLocalOf<State<Float>?> { null }

/**
 * Provides a single shared sweeping shimmer clock to all descendant [shimmerEffect] modifiers.
 */
@Composable
fun ToyaShimmerHost(
    content: @Composable () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "shared_shimmer_transition")
    val sweepState = transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shared_shimmer_sweep"
    )
    CompositionLocalProvider(LocalShimmerProgress provides sweepState) {
        content()
    }
}

/**
 * Diagonal sweeping sheen shimmer placeholder modifier for Soft UI skeletons.
 * Reuses [LocalShimmerProgress] when inside [ToyaShimmerHost] for zero per-frame recomposition.
 */
@Composable
fun Modifier.shimmerEffect(): Modifier {
    val sharedState = LocalShimmerProgress.current
    val progressState = sharedState ?: rememberInfiniteTransition(label = "fallback_shimmer_transition")
        .animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "fallback_shimmer_sweep"
        )

    val baseColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val highlightColor = MaterialTheme.toyaColors.surfaceContainerLowest.copy(alpha = 0.92f)
    val shimmerColors = remember(baseColor, highlightColor) {
        listOf(baseColor, highlightColor, baseColor)
    }

    return this.drawWithCache {
        onDrawBehind {
            val w = size.width.coerceAtLeast(1f)
            val h = size.height.coerceAtLeast(1f)
            val sweepBand = (w * 0.65f).coerceAtLeast(90f)
            val centerX = w * progressState.value
            drawRect(
                brush = Brush.linearGradient(
                    colors = shimmerColors,
                    start = Offset(centerX - sweepBand, 0f),
                    end = Offset(centerX + sweepBand, h * 0.65f)
                )
            )
        }
    }
}

/**
 * Skeleton loading item placeholder untuk kartu Transaksi bergaya Hydro-Instrument RO.
 */
@Composable
fun TransaksiSkeletonItem(modifier: Modifier = Modifier) {
    val barShape = RoundedCornerShape(ToyaRadius.xs)
    Surface(
        shape = RoundedCornerShape(ToyaRadius.lg),
        color = MaterialTheme.toyaColors.sheetSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(barShape)
                            .shimmerEffect()
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .width(130.dp)
                            .height(14.dp)
                            .clip(barShape)
                            .shimmerEffect()
                    )
                }
                Box(
                    modifier = Modifier
                        .width(74.dp)
                        .height(20.dp)
                        .clip(barShape)
                        .shimmerEffect()
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .shimmerEffect()
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .width(120.dp)
                                .height(16.dp)
                                .clip(barShape)
                                .shimmerEffect()
                        )
                        Box(
                            modifier = Modifier
                                .width(80.dp)
                                .height(12.dp)
                                .clip(barShape)
                                .shimmerEffect()
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(88.dp)
                            .height(20.dp)
                            .clip(barShape)
                            .shimmerEffect()
                    )
                    Box(
                        modifier = Modifier
                            .width(60.dp)
                            .height(12.dp)
                            .clip(barShape)
                            .shimmerEffect()
                    )
                }
            }
        }
    }
}

/**
 * Skeleton loading item placeholder untuk kartu Pelanggan bergaya Bento Box.
 */
@Composable
fun PelangganSkeletonItem(modifier: Modifier = Modifier) {
    val barShape = RoundedCornerShape(ToyaRadius.xs)
    val pillShape = RoundedCornerShape(ToyaRadius.pill)
    Surface(
        shape = RoundedCornerShape(ToyaRadius.lg),
        color = MaterialTheme.toyaColors.sheetSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .shimmerEffect()
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(16.dp)
                        .clip(barShape)
                        .shimmerEffect()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.35f)
                        .height(12.dp)
                        .clip(barShape)
                        .shimmerEffect()
                )
            }
            Box(
                modifier = Modifier
                    .width(74.dp)
                    .height(26.dp)
                    .clip(pillShape)
                    .shimmerEffect()
            )
        }
    }
}

/**
 * Skeleton layout khusus Dashboard yang selaras dengan tata letak Bento Beranda (1-kolom HP & 2-kolom tablet):
 * 1. Kartu Hero Keuangan Hari Ini
 * 2. Baris 2 Kartu Piutang & Jadwal Kirim
 * 3. Kartu Meter TDS Horizontal
 * 4. Baris 3 Kolom Operasional Depot (Produk, Kurir, Rawat RO)
 * 5. Kartu Aksi Utama Catat Penjualan (Kasir + CTA) di posisi bawah (thumb zone)
 *
 * Menggunakan shared shimmer clock dari [SkeletonCrossfadeContainer] bila tersedia (tanpa double host).
 */
@Composable
fun DashboardSkeletonContent(
    message: String? = null,
    modifier: Modifier = Modifier,
    isTwoColumn: Boolean = false,
    maxContentWidth: Dp = ToyaBreakpoint.sheetMaxWidth
) {
    val border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant)
    val cardBg = MaterialTheme.toyaColors.surfaceContainerLowest
    val cardShape = RoundedCornerShape(ToyaCardDefaults.cornerRadius)
    val pillShape = RoundedCornerShape(ToyaRadius.pill)
    val barShape = RoundedCornerShape(ToyaRadius.xs)

    val heroSkeleton: @Composable () -> Unit = {
        Surface(
            shape = cardShape,
            color = cardBg,
            border = border,
            shadowElevation = ToyaCardDefaults.heroElevation,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(126.dp)
                            .height(14.dp)
                            .clip(barShape)
                            .shimmerEffect()
                    )
                    Box(
                        modifier = Modifier
                            .width(86.dp)
                            .height(20.dp)
                            .clip(pillShape)
                            .shimmerEffect()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    repeat(2) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(12.dp)
                                    .clip(barShape)
                                    .shimmerEffect()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .height(24.dp)
                                    .clip(barShape)
                                    .shimmerEffect()
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(ToyaRadius.sm))
                        .shimmerEffect()
                )
            }
        }
    }

    val piutangJadwalSkeleton: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(114.dp)
                    .height(14.dp)
                    .clip(barShape)
                    .shimmerEffect()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.xs)
            ) {
                repeat(2) {
                    Surface(
                        shape = cardShape,
                        color = cardBg,
                        border = border,
                        shadowElevation = 0.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(76.dp)
                                    .height(12.dp)
                                    .clip(barShape)
                                    .shimmerEffect()
                            )
                            Box(
                                modifier = Modifier
                                    .width(104.dp)
                                    .height(20.dp)
                                    .clip(barShape)
                                    .shimmerEffect()
                            )
                            Box(
                                modifier = Modifier
                                    .width(92.dp)
                                    .height(12.dp)
                                    .clip(barShape)
                                    .shimmerEffect()
                            )
                        }
                    }
                }
            }
        }
    }

    val tdsSkeleton: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(92.dp)
                    .height(14.dp)
                    .clip(barShape)
                    .shimmerEffect()
            )
            Surface(
                shape = cardShape,
                color = cardBg,
                border = border,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(48.dp)
                                    .height(12.dp)
                                    .clip(barShape)
                                    .shimmerEffect()
                            )
                            Box(
                                modifier = Modifier
                                    .width(132.dp)
                                    .height(20.dp)
                                    .clip(barShape)
                                    .shimmerEffect()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .height(34.dp)
                                .clip(pillShape)
                                .shimmerEffect()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(pillShape)
                            .shimmerEffect()
                    )
                }
            }
        }
    }

    val operationalSkeleton: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(14.dp)
                    .clip(barShape)
                    .shimmerEffect()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                repeat(3) {
                    Surface(
                        shape = cardShape,
                        color = cardBg,
                        border = border,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                                .clip(barShape)
                                .shimmerEffect()
                        )
                    }
                }
            }
        }
    }

    val renderContent: @Composable () -> Unit = {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = maxContentWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = ToyaSpacing.pageHorizontal, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(ToyaSpacing.sm)
            ) {
                if (!message.isNullOrBlank()) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isTwoColumn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ToyaSpacing.gridGap),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.06f),
                            verticalArrangement = Arrangement.spacedBy(ToyaSpacing.sm)
                        ) {
                            heroSkeleton()
                            piutangJadwalSkeleton()
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(ToyaSpacing.sm)
                        ) {
                            tdsSkeleton()
                            operationalSkeleton()
                        }
                    }
                } else {
                    heroSkeleton()
                    piutangJadwalSkeleton()
                    tdsSkeleton()
                    operationalSkeleton()
                }
            }
        }
    }

    if (LocalShimmerProgress.current != null) {
        renderContent()
    } else {
        ToyaShimmerHost {
            renderContent()
        }
    }
}

/**
 * Daftar kartu skeleton reusable untuk Pengeluaran, Produk, Kurir, dan Perawatan RO dengan 1 shared shimmer clock.
 */
@Composable
fun ListCardSkeletonColumn(
    itemCount: Int = 4,
    message: String? = null,
    modifier: Modifier = Modifier
) {
    ToyaShimmerHost {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = ToyaSpacing.pageHorizontal, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!message.isNullOrBlank()) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            repeat(itemCount) {
                PelangganSkeletonItem()
            }
        }
    }
}

/**
 * Wadah pembungkus dengan animasi [Crossfade] dari skeleton placeholder ke data asli.
 */
@Composable
fun SkeletonCrossfadeContainer(
    isLoading: Boolean,
    skeletonContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Crossfade(
        targetState = isLoading,
        animationSpec = tween(durationMillis = 300),
        label = "skeleton_crossfade_transition",
        modifier = modifier
    ) { loading ->
        if (loading) {
            ToyaShimmerHost {
                skeletonContent()
            }
        } else {
            content()
        }
    }
}
