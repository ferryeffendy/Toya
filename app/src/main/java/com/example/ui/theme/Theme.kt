package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch

@Immutable
data class ToyaExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val successFill: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val info: Color,
    val onInfo: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val waterCyan: Color,
    val waterTrack: Color,
    val oceanHeroStart: Color,
    val oceanHeroEnd: Color,
    val oceanWaveBack: Color,
    val oceanWaveFront: Color,
    val rankGold: Color,
    val rankGoldContainer: Color,
    val onRankGold: Color,
    val rankSilver: Color,
    val rankSilverContainer: Color,
    val onRankSilver: Color,
    val rankBronze: Color,
    val rankBronzeContainer: Color,
    val onRankBronze: Color,
    val onHero: Color,
    val onHeroMuted: Color,
    val heroEmeraldDot: Color,
    val onHeader: Color,
    val onHeaderSubtitle: Color,
    val onHeaderMuted: Color,
    val heroLeafTint: Color,
    val heroEmeraldAccent: Color,
    val heroAmberAccent: Color,
    val heroRoseAccent: Color,
    val heroCyanAccent: Color,
    val heroTrackText: Color,
    val headerStart: Color,
    val headerEnd: Color,
    val headerContainer: Color,
    val headerPanel: Color,
    val onHeaderPanel: Color,
    val onHeaderPanelMuted: Color,
    val iconSurface: Color,
    val heroCardSurface: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val sheetSurface: Color,
    val softInputSurface: Color,
    val dockSurface: Color,
    val dockBorder: Color,
    val dockActiveKey: Color,
    val dockActiveContent: Color,
    val dockMutedContent: Color,
    val keycapPrimaryBevel: Color,
    val squircleBlue: Color,
    val squircleGreen: Color,
    val squircleRoIdle: Color,
    val receiptSurface: Color,
    val receiptOnSurface: Color,
    val receiptMuted: Color,
    val receiptDivider: Color,
    val pastelBlueCard: Color,
    val pastelGreenCard: Color,
    val pastelNeutralCard: Color,
    val onPastelCard: Color,
    val onPastelCardMuted: Color,
    val snackbarSurface: Color,
    val onSnackbarSurface: Color,
    val snackbarAction: Color,
    val isDark: Boolean
)

private val LightExtendedColors = ToyaExtendedColors(
    success = SuccessLight,
    onSuccess = OnSuccessLight,
    successContainer = SuccessContainerLight,
    onSuccessContainer = OnSuccessContainerLight,
    successFill = AquaSuccessFillLight,
    warning = WarningLight,
    onWarning = OnWarningLight,
    warningContainer = WarningContainerLight,
    onWarningContainer = OnWarningContainerLight,
    danger = ErrorLight,
    onDanger = OnErrorLight,
    dangerContainer = ErrorContainerLight,
    onDangerContainer = OnErrorContainerLight,
    info = InfoLight,
    onInfo = OnInfoLight,
    infoContainer = InfoContainerLight,
    onInfoContainer = OnInfoContainerLight,
    waterCyan = AquaCyan,
    waterTrack = AquaProgressTrackLight,
    oceanHeroStart = AquaOceanHeroStartLight,
    oceanHeroEnd = AquaOceanHeroEndLight,
    oceanWaveBack = AquaOceanWaveBack,
    oceanWaveFront = AquaOceanWaveFront,
    rankGold = RankGold,
    rankGoldContainer = RankGoldContainer,
    onRankGold = OnRankGold,
    rankSilver = RankSilver,
    rankSilverContainer = RankSilverContainer,
    onRankSilver = OnRankSilver,
    rankBronze = RankBronze,
    rankBronzeContainer = RankBronzeContainer,
    onRankBronze = OnRankBronze,
    onHero = HeroOnSurface,
    onHeroMuted = HeroOnSurfaceMuted,
    heroEmeraldDot = HeroGlowEmeraldSoft,
    onHeader = StitchOnHeaderLight,
    onHeaderSubtitle = StitchOnHeaderSubtitleLight,
    onHeaderMuted = StitchOnHeaderSubtitleLight,
    heroLeafTint = AquaSuccessFillLight,
    heroEmeraldAccent = SuccessLight,
    heroAmberAccent = WarningLight,
    heroRoseAccent = ErrorLight,
    heroCyanAccent = AquaCyan,
    heroTrackText = HeroTrackInk,
    headerStart = StitchHeaderStartLight,
    headerEnd = StitchHeaderEndLight,
    headerContainer = FinWiseHeaderLight,
    headerPanel = FinWiseHeaderPanelLight,
    onHeaderPanel = StitchOnHeaderPanelLight,
    onHeaderPanelMuted = StitchOnHeaderPanelMutedLight,
    iconSurface = StitchIconSurfaceLight,
    heroCardSurface = HeroCardSurfaceLight,
    surfaceContainerLowest = StitchSurfaceContainerLowestLight,
    surfaceContainerLow = StitchSurfaceContainerLowLight,
    surfaceContainer = StitchSurfaceContainerLight,
    surfaceContainerHigh = StitchSurfaceContainerHighLight,
    sheetSurface = FinWiseSheetLight,
    softInputSurface = FinWiseSoftInputLight,
    dockSurface = FinWiseDockLight,
    dockBorder = DockConsoleBorderLight,
    dockActiveKey = DockConsoleActiveKeyLight,
    dockActiveContent = DockConsoleActiveContentLight,
    dockMutedContent = DockConsoleMutedContentLight,
    keycapPrimaryBevel = KeycapPrimaryBevelLight,
    squircleBlue = FinWiseSquircleBlueLight,
    squircleGreen = FinWiseSquircleGreenLight,
    squircleRoIdle = FinWiseSquircleRoIdleLight,
    receiptSurface = ReceiptPaperLight,
    receiptOnSurface = ReceiptInkLight,
    receiptMuted = ReceiptMutedLight,
    receiptDivider = ReceiptDividerLight,
    pastelBlueCard = ToyaMistBlue,
    pastelGreenCard = ToyaDewMint,
    pastelNeutralCard = StitchSurfaceContainerLowLight,
    onPastelCard = OnSurfaceLight,
    onPastelCardMuted = OnSurfaceVariantLight,
    snackbarSurface = SnackbarSurfaceLight,
    onSnackbarSurface = OnSnackbarSurfaceLight,
    snackbarAction = SnackbarActionLight,
    isDark = false
)

private val DarkExtendedColors = ToyaExtendedColors(
    success = SuccessDark,
    onSuccess = OnSuccessDark,
    successContainer = SuccessContainerDark,
    onSuccessContainer = OnSuccessContainerDark,
    successFill = AquaSuccessFillDark,
    warning = WarningDark,
    onWarning = OnWarningDark,
    warningContainer = WarningContainerDark,
    onWarningContainer = OnWarningContainerDark,
    danger = ErrorDark,
    onDanger = OnErrorDark,
    dangerContainer = ErrorContainerDark,
    onDangerContainer = OnErrorContainerDark,
    info = InfoDark,
    onInfo = OnInfoDark,
    infoContainer = InfoContainerDark,
    onInfoContainer = OnInfoContainerDark,
    waterCyan = SecondaryDark,
    waterTrack = AquaProgressTrackDark,
    oceanHeroStart = AquaOceanHeroStartDark,
    oceanHeroEnd = AquaOceanHeroEndDark,
    oceanWaveBack = AquaOceanWaveBackDark,
    oceanWaveFront = AquaOceanWaveFrontDark,
    rankGold = RankGoldDark,
    rankGoldContainer = RankGoldContainerDark,
    onRankGold = OnRankGoldDark,
    rankSilver = RankSilverDark,
    rankSilverContainer = RankSilverContainerDark,
    onRankSilver = OnRankSilverDark,
    rankBronze = RankBronzeDark,
    rankBronzeContainer = RankBronzeContainerDark,
    onRankBronze = OnRankBronzeDark,
    onHero = HeroOnSurface,
    onHeroMuted = HeroOnSurfaceMuted,
    heroEmeraldDot = SuccessDark,
    onHeader = StitchOnHeaderDark,
    onHeaderSubtitle = StitchOnHeaderSubtitleDark,
    onHeaderMuted = StitchOnHeaderSubtitleDark,
    heroLeafTint = AquaSuccessFillDark,
    heroEmeraldAccent = SuccessDark,
    heroAmberAccent = WarningDark,
    heroRoseAccent = ErrorDark,
    heroCyanAccent = SecondaryDark,
    heroTrackText = OnSurfaceDark,
    headerStart = StitchHeaderStartDark,
    headerEnd = StitchHeaderEndDark,
    headerContainer = FinWiseHeaderDark,
    headerPanel = FinWiseHeaderPanelDark,
    onHeaderPanel = StitchOnHeaderPanelDark,
    onHeaderPanelMuted = StitchOnHeaderPanelMutedDark,
    iconSurface = StitchIconSurfaceDark,
    heroCardSurface = HeroCardSurfaceDark,
    surfaceContainerLowest = StitchSurfaceContainerLowestDark,
    surfaceContainerLow = StitchSurfaceContainerLowDark,
    surfaceContainer = StitchSurfaceContainerDark,
    surfaceContainerHigh = StitchSurfaceContainerHighDark,
    sheetSurface = FinWiseSheetDark,
    softInputSurface = FinWiseSoftInputDark,
    dockSurface = FinWiseDockDark,
    dockBorder = DockConsoleBorderDark,
    dockActiveKey = DockConsoleActiveKeyDark,
    dockActiveContent = DockConsoleActiveContentDark,
    dockMutedContent = DockConsoleMutedContentDark,
    keycapPrimaryBevel = KeycapPrimaryBevelDark,
    squircleBlue = FinWiseSquircleBlueDark,
    squircleGreen = FinWiseSquircleGreenDark,
    squircleRoIdle = FinWiseSquircleRoIdleDark,
    receiptSurface = ReceiptPaperDark,
    receiptOnSurface = ReceiptInkDark,
    receiptMuted = ReceiptMutedDark,
    receiptDivider = ReceiptDividerDark,
    pastelBlueCard = ToyaPastelBlueDark,
    pastelGreenCard = ToyaPastelGreenDark,
    pastelNeutralCard = StitchSurfaceContainerLowDark,
    onPastelCard = OnSurfaceDark,
    onPastelCardMuted = OnSurfaceVariantDark,
    snackbarSurface = SnackbarSurfaceDark,
    onSnackbarSurface = OnSnackbarSurfaceDark,
    snackbarAction = SnackbarActionDark,
    isDark = true
)

val LocalToyaColors = staticCompositionLocalOf { LightExtendedColors }

val MaterialTheme.toyaColors: ToyaExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalToyaColors.current

/**
 * Standar warna OutlinedTextField Tema Pure Azure & Leaf (adaptif Mode Terang & Gelap).
 */
object ToyaFieldDefaults {
    @Composable
    fun softOutlinedColors(
        focusedContainerColor: Color = MaterialTheme.toyaColors.surfaceContainerLowest,
        unfocusedContainerColor: Color = MaterialTheme.toyaColors.softInputSurface,
        disabledContainerColor: Color = MaterialTheme.toyaColors.softInputSurface.copy(alpha = 0.6f),
        focusedBorderColor: Color = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor: Color = MaterialTheme.colorScheme.outline,
        errorBorderColor: Color = MaterialTheme.colorScheme.error
    ): TextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = focusedContainerColor,
        unfocusedContainerColor = unfocusedContainerColor,
        disabledContainerColor = disabledContainerColor,
        focusedBorderColor = focusedBorderColor,
        unfocusedBorderColor = unfocusedBorderColor,
        errorBorderColor = errorBorderColor,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private val LightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight,
    onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    surfaceContainerLowest = StitchSurfaceContainerLowestLight,
    surfaceContainerLow = StitchSurfaceContainerLowLight,
    surfaceContainer = StitchSurfaceContainerLight,
    surfaceContainerHigh = StitchSurfaceContainerHighLight,
    surfaceContainerHighest = StitchSurfaceContainerHighestLight
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    surfaceContainerLowest = StitchSurfaceContainerLowestDark,
    surfaceContainerLow = StitchSurfaceContainerLowDark,
    surfaceContainer = StitchSurfaceContainerDark,
    surfaceContainerHigh = StitchSurfaceContainerHighDark,
    surfaceContainerHighest = StitchSurfaceContainerHighestDark
)

/**
 * Modifier kompatibilitas (permukaan bersih tanpa bevel keras).
 */
@Suppress("UNUSED_PARAMETER")
fun Modifier.hydroKeycapBevel(
    bevelColor: Color,
    bevelHeight: Dp = 0.dp
): Modifier = this

/**
 * Efek skala taktil ringan tanpa rekomposisi untuk tombol dan kartu POS menggunakan [ModifierNodeElement].
 */
fun Modifier.pressClickEffect(
    pressedScale: Float = 0.965f,
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClickLabel: String? = null,
    onClick: () -> Unit
): Modifier = this
    .then(PressScaleElement(pressedScale = pressedScale, enabled = enabled))
    .clickable(
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role,
        onClick = onClick
    )

private data class PressScaleElement(
    val pressedScale: Float,
    val enabled: Boolean
) : ModifierNodeElement<PressScaleNode>() {
    override fun create(): PressScaleNode = PressScaleNode(pressedScale, enabled)

    override fun update(node: PressScaleNode) {
        node.updateParams(pressedScale, enabled)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "pressScale"
        properties["pressedScale"] = pressedScale
        properties["enabled"] = enabled
    }
}

private class PressScaleNode(
    private var pressedScale: Float,
    private var enabled: Boolean
) : Modifier.Node(), PointerInputModifierNode, LayoutModifierNode {

    private val scaleAnim = Animatable(1f)
    private val scaleSpec = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessHigh
    )
    private var isPressed: Boolean = false
    private var isHovered: Boolean = false

    fun updateParams(newPressedScale: Float, newEnabled: Boolean) {
        pressedScale = newPressedScale
        enabled = newEnabled
        if (!newEnabled) {
            setInteraction(pressed = false, hovered = false)
        }
    }

    private fun setInteraction(pressed: Boolean = isPressed, hovered: Boolean = isHovered) {
        val effectivePressed = pressed && enabled
        val effectiveHovered = hovered && enabled
        if (isPressed == effectivePressed && isHovered == effectiveHovered) return
        isPressed = effectivePressed
        isHovered = effectiveHovered
        if (!isAttached) return
        val target = when {
            effectivePressed -> pressedScale
            effectiveHovered -> 0.99f
            else -> 1f
        }
        coroutineScope.launch {
            scaleAnim.animateTo(targetValue = target, animationSpec = scaleSpec)
        }
    }

    override fun onDetach() {
        isPressed = false
        isHovered = false
    }

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize
    ) {
        if (pass != PointerEventPass.Main) return
        when (pointerEvent.type) {
            PointerEventType.Enter -> setInteraction(hovered = true)
            PointerEventType.Press -> setInteraction(pressed = true)
            PointerEventType.Release -> setInteraction(pressed = false)
            PointerEventType.Exit -> setInteraction(pressed = false, hovered = false)
            PointerEventType.Move -> {
                if (isPressed && pointerEvent.changes.none { it.pressed }) {
                    setInteraction(pressed = false)
                }
            }
        }
    }

    override fun onCancelPointerInput() {
        setInteraction(pressed = false, hovered = false)
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val s = scaleAnim.value
                scaleX = s
                scaleY = s
            }
        }
    }
}

/**
 * Tema utama Santoya RO — Tema Pure Azure & Leaf (mendukung Mode Terang & Gelap).
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun ToyaTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    lightStatusBarsOverride: Boolean? = null,
    lightNavigationBarsOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.decorView.setBackgroundColor(colorScheme.background.toArgb())
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = lightStatusBarsOverride ?: !darkTheme
                insetsController.isAppearanceLightNavigationBars = lightNavigationBarsOverride ?: !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalToyaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = ToyaShapes,
            content = content
        )
    }
}
