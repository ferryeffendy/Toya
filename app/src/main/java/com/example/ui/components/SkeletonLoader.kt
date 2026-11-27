package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSpacing
import com.example.ui.theme.toyaColors

/**
 * Shared shimmer translation progress state provided by [ToyaShimmerHost] so an entire skeleton
 * screen runs on a single [rememberInfiniteTransition] clock without per-frame recompositions.
 */
private val LocalShimmerProgress = compositionLocalOf<State<Float>?> { null }

/**
 * Provides a single shared pulsing animation clock to all descendant [shimmerEffect] modifiers.
 */
@Composable
fun ToyaShimmerHost(
    content: @Composable () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "shared_pulse_transition")
    val alphaState = transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shared_pulse_alpha"
    )
    CompositionLocalProvider(LocalShimmerProgress provides alphaState) {
        content()
    }
}

/**
 * Gradient-free flat pulsing placeholder modifier for Soft UI skeletons.
 * Reuses [LocalShimmerProgress] when inside [ToyaShimmerHost].
 */
@Composable
fun Modifier.shimmerEffect(): Modifier {
    val sharedState = LocalShimmerProgress.current
    val progressState = sharedState ?: rememberInfiniteTransition(label = "fallback_pulse_transition")
        .animateFloat(
            initialValue = 0.35f,
            targetValue = 0.72f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "fallback_pulse_alpha"
        )

    val baseColor = MaterialTheme.colorScheme.surfaceVariant

    return this.drawWithCache {
        onDrawBehind {
            drawRect(color = baseColor.copy(alpha = progressState.value))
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
 * Skeleton layout khusus Dashboard yang selaras dengan tata letak ringkas Beranda:
 * 1. Pasangan 2 Kartu KPI (Laba bersih & Piutang)
 * 2. Tombol Pil Aksi Utama (Catat penjualan)
 */
@Composable
fun DashboardSkeletonContent(
    message: String? = null,
    modifier: Modifier = Modifier
) {
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val cardBg = MaterialTheme.toyaColors.surfaceContainerLowest
    val cardShape = RoundedCornerShape(ToyaRadius.bentoCard)
    val pillShape = RoundedCornerShape(ToyaRadius.pill)
    val barShape = RoundedCornerShape(ToyaRadius.xs)

    ToyaShimmerHost {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = ToyaSpacing.pageHorizontal, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!message.isNullOrBlank()) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Baris 2 Kartu KPI (Laba bersih & Piutang)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(13.dp)
                                    .clip(barShape)
                                    .shimmerEffect()
                            )
                            Box(
                                modifier = Modifier
                                    .width(110.dp)
                                    .height(22.dp)
                                    .clip(barShape)
                                    .shimmerEffect()
                            )
                            Box(
                                modifier = Modifier
                                    .width(82.dp)
                                    .height(22.dp)
                                    .clip(pillShape)
                                    .shimmerEffect()
                            )
                        }
                    }
                }
            }

            // 2. Tombol Pil Aksi Utama Placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(pillShape)
                    .shimmerEffect()
            )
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
