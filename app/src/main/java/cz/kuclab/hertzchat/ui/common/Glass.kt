package cz.kuclab.hertzchat.ui.common

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import cz.kuclab.hertzchat.ui.theme.GerinPalette
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzMotion
import cz.kuclab.hertzchat.ui.theme.HertzOnScrim
import cz.kuclab.hertzchat.ui.theme.HertzScrim
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeChild
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Modern rounded foggy frosted-glass language over pure #000000 OLED black:
 * translucent frosted panes, real Haze blur with subtle frosted noise grain,
 * uniform hairline edges, and zero gradients or 3D shadows.
 */
object HertzGlass {
    /** Smoked matte glass pane for non-blurred cards and bubbles: keeps ambient ASCII waves subtle and non-distracting behind text. */
    @Composable
    fun fill(): Color = Color(0xFF0E0E11).copy(alpha = 0.86f)

    /** Slightly denser smoked glass for non-blurred raised surfaces, inputs, and pills. */
    @Composable
    fun fillRaised(): Color = Color(0xFF1A1A1F).copy(alpha = 0.90f)

    /** Subtle frosted crimson tint for active inline highlights. */
    @Composable
    fun fillAccentTint(): Color = Color(GerinPalette.Primary).copy(alpha = 0.18f)

    /** Pinned composer and floating bars. */
    @Composable
    fun fillPinned(): Color = Color(0xFF0A0A0C).copy(alpha = 0.68f)

    /** Frosted popup menus with live blurred activity backdrop. */
    @Composable
    fun menuFill(): Color = Color(0xFF0A0A0C).copy(alpha = 0.78f)

    /** Frosted dialogs and modal sheets with live blurred activity backdrop. */
    @Composable
    fun dialogFill(): Color = Color(0xFF0A0A0C).copy(alpha = 0.84f)

    /** Uniform frosted glass hairline edge. */
    @Composable
    fun stroke(): Color = Color(GerinPalette.Border)

    /** Uniform crimson hairline edge. */
    @Composable
    fun accentStroke(): Color = Color(GerinPalette.BorderAccent)

    /** Foggy frosted tint for live Haze blur surfaces. */
    @Composable
    fun hazeTint(): Color = Color(0xFF0A0A0C).copy(alpha = 0.56f)

    /** Shared foggy frosted Haze style with subtle optical frost grain. */
    @Composable
    fun hazeStyle(tint: Color = hazeTint()): HazeStyle =
        HazeStyle(tint = tint, blurRadius = HertzDimensions.BlurRadius, noiseFactor = 0.05f)

    /** Own messages use flat pure crimson red. */
    @Composable
    fun bubbleMine(): Color = MaterialTheme.colorScheme.primary

    /** Incoming messages use flat smoked glass. */
    @Composable
    fun bubbleTheirs(): Color = fill()

    /** Main text on glass. */
    @Composable
    fun contentOnGlass(): Color = MaterialTheme.colorScheme.onSurface

    /** Small accent text uses the accessible lifted 0-degree red. */
    @Composable
    fun accentText(): Color = Color(GerinPalette.PrimaryText)
}

/** Flat 1 dp hairline edge around a glass surface, with focus ring support. */
fun Modifier.glassEdge(
    shape: Shape,
    interactionSource: MutableInteractionSource? = null,
    accent: Boolean = false,
): Modifier = composed {
    val focused = interactionSource?.collectIsFocusedAsState()?.value == true
    val color = if (accent) HertzGlass.accentStroke() else HertzGlass.stroke()
    val base = border(width = HertzDimensions.Hairline, color = color, shape = shape)
    if (focused) {
        base.border(width = HertzDimensions.FocusRing, color = MaterialTheme.colorScheme.primary, shape = shape)
    } else {
        base
    }
}

/** Focus-only ring for rows nested inside an already bordered glass container. */
fun Modifier.glassFocusRing(
    shape: Shape,
    interactionSource: MutableInteractionSource,
): Modifier = composed {
    val focused = interactionSource.collectIsFocusedAsState().value
    if (focused) {
        border(
            width = HertzDimensions.FocusRing,
            color = MaterialTheme.colorScheme.primary,
            shape = shape,
        )
    } else {
        Modifier
    }
}

/**
 * Flat smoked-glass surface: translucent fill or live Haze blur, uniform 1 dp
 * hairline edge, and zero drop shadows or gradients.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = HertzShapes.Card,
    fill: Color = HertzGlass.fill(),
    showEdge: Boolean = true,
    accentEdge: Boolean = false,
    shadowElevation: Dp = HertzDimensions.NoElevation,
    onClick: (() -> Unit)? = null,
    hazeState: HazeState? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    /** Bounded neutral blur inside this surface only; never blurs the surrounding window. */
    internalBlur: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val defaultFill = HertzGlass.fill()
    val useHaze = hazeState != null && !internalBlur
    val resolvedHazeTint = if (fill == defaultFill) {
        HertzGlass.hazeTint()
    } else {
        fill.copy(alpha = fill.alpha.coerceAtMost(0.86f))
    }
    val clickableMod = if (onClick != null || onLongClick != null) {
        Modifier.clip(shape).glassClickable(
            interactionSource = source,
            onClick = onClick ?: {},
            onLongClick = onLongClick,
            enabled = enabled,
        )
    } else {
        Modifier
    }
    val hazeMod = if (useHaze) {
        Modifier.hazeChild(hazeState!!, shape, HertzGlass.hazeStyle(resolvedHazeTint))
    } else {
        Modifier
    }
    val edgeMod = if (showEdge) {
        Modifier.glassEdge(shape, source, accent = accentEdge)
    } else {
        Modifier.glassFocusRing(shape, source)
    }
    val underlay = if (useHaze) resolvedHazeTint else fill
    Box(
        modifier = modifier
            .clip(shape)
            .then(if (internalBlur) Modifier else Modifier.background(underlay))
            .then(hazeMod)
            .then(clickableMod)
            .then(if (internalBlur) Modifier else edgeMod),
    ) {
        if (internalBlur) {
            Box(Modifier.matchParentSize().activityGlassBlur())
            Box(Modifier.matchParentSize().background(underlay))
        }
        content()
        if (internalBlur) {
            Box(Modifier.matchParentSize().then(edgeMod))
        }
    }
}

/** Press tint disabled app-wide so taps/holds never paint a grey ghost highlight. */
@Composable
fun glassPressAlpha(interactionSource: MutableInteractionSource): Float = 0f

/** Click handling with no ripple indication - the caller draws the press tint itself. */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.glassClickable(
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
): Modifier = composed {
    val view = androidx.compose.ui.platform.LocalView.current
    fun tap() {
        view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
        onClick()
    }
    if (onLongClick != null) {
        combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = { tap() },
            onLongClick = {
                view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                onLongClick()
            },
        )
    } else {
        clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = { tap() },
        )
    }
}

/** Round glass icon button for bars and menus (back, options, settings, mic). */
@Composable
fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp = HertzDimensions.TouchTarget,
    /** Solid accent fill for the primary action; glass otherwise. */
    accent: Boolean = false,
    /** Solid red fill for destructive/recording states. */
    danger: Boolean = false,
    /** Blur behind this button - same deal as [GlassSurface]; ignored for solid accent/danger fills. */
    hazeState: HazeState? = null,
    /** Readable dark scrim for camera, WebView, player and editor surfaces where Haze must not run. */
    onScrim: Boolean = false,
    modifier: Modifier = Modifier,
    shadowElevation: Dp = HertzDimensions.NoElevation,
    iconSize: Dp = HertzDimensions.IconSize,
    /** Optical artwork correction; does not move the touch target or visual disc. */
    iconOffset: DpOffset = DpOffset.Zero,
    contentColor: Color? = null,
    enabled: Boolean = true,
    /** Smaller visual disc inside the unchanged [size] touch target; null draws a full-size disc. */
    visualSize: Dp? = null,
    /** False keeps a static hairline for controls whose focus must not recolor the surface. */
    showFocusRing: Boolean = true,
) {
    val blurred = hazeState != null && !accent && !danger && !onScrim
    val fill = when {
        danger -> MaterialTheme.colorScheme.error
        accent -> MaterialTheme.colorScheme.primary
        onScrim -> HertzScrim.copy(alpha = 0.62f)
        else -> HertzGlass.fill()
    }
    val iconTint = contentColor ?: when {
        danger -> MaterialTheme.colorScheme.onError
        accent -> MaterialTheme.colorScheme.onPrimary
        onScrim -> HertzOnScrim
        else -> HertzGlass.contentOnGlass()
    }
    val buttonShape = HertzShapes.Pill
    val hazeMod = if (blurred) {
        Modifier.hazeChild(hazeState!!, buttonShape, HertzGlass.hazeStyle())
    } else {
        Modifier
    }
    val underlay = if (blurred) HertzGlass.hazeTint() else fill
    val interactionSource = remember { MutableInteractionSource() }
    val effectiveIconTint = if (enabled) iconTint else iconTint.copy(alpha = 0.38f)
    val discSize = visualSize ?: size
    val isSolidFill = (accent || danger) && enabled
    val edge = when {
        isSolidFill && showFocusRing -> Modifier.glassFocusRing(buttonShape, interactionSource)
        isSolidFill -> Modifier
        showFocusRing -> Modifier.glassEdge(buttonShape, interactionSource)
        else -> Modifier.border(HertzDimensions.Hairline, HertzGlass.stroke(), buttonShape)
    }
    Box(
        modifier = modifier
            .size(size)
            .glassClickable(interactionSource, onClick, enabled = enabled),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(discSize)
                .clip(buttonShape)
                .background(underlay)
                .then(hazeMod)
                .then(edge),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = effectiveIconTint,
                modifier = Modifier.offset(x = iconOffset.x, y = iconOffset.y).size(iconSize),
            )
        }
    }
}

/**
 * Pure #000000 OLED black canvas layered with a calm, slow-drifting crimson
 * ASCII wave field so Home, Chat, and Settings feel alive and refract softly
 * behind frosted glass surfaces without ever competing with foreground text.
 * Full-screen media/document viewers pass [animated] = false for pure black.
 */
@Composable
fun GlassAmbientBackground(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(GerinPalette.Background)),
    ) {
        if (animated) {
            AsciiAmbientWaveBackground(modifier = Modifier.fillMaxSize())
        }
    }
}

/**
 * Calming, ultra-low-power crimson ASCII interference wave over pure OLED black:
 * - Zero per-frame allocations and zero Compose recompositions (state read only in Canvas draw).
 * - Automatically pauses via [repeatOnLifecycle] when backgrounded (0% CPU).
 * - Over half the screen stays pure #000000 OLED void between gentle breathing wave crests.
 */
@Composable
private fun AsciiAmbientWaveBackground(modifier: Modifier = Modifier) {
    val reduced = HertzMotion.reduced
    val lifecycleOwner = LocalLifecycleOwner.current
    var phase by remember { mutableFloatStateOf(2.2f) }

    LaunchedEffect(lifecycleOwner, reduced) {
        if (reduced) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(AMBIENT_WAVE_FRAME_MS)
                phase += 0.042f
                if (phase > 628.3185f) phase -= 628.3185f
            }
        }
    }

    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
    }

    Canvas(modifier = modifier) {
        val t = phase
        val cols = AMBIENT_WAVE_COLS
        val rows = AMBIENT_WAVE_ROWS
        val cellW = size.width / cols
        val cellH = size.height / rows
        paint.textSize = minOf(cellW * 1.12f, cellH * 0.82f).coerceAtLeast(10f)
        val native = drawContext.canvas.nativeCanvas
        val glyphs = AMBIENT_WAVE_GLYPHS
        val palette = AMBIENT_WAVE_PALETTE
        val maxGlyphIdx = glyphs.lastIndex
        val maxColorIdx = palette.lastIndex
        val invCols = 1f / (cols - 1)
        val invRows = 1f / (rows - 1)
        val t1 = t * 0.85f
        val t2 = t * 0.58f
        val t3 = t * 0.40f

        for (y in 0 until rows) {
            val ny = y * invRows
            val ny1 = -ny * 4.8f + t1
            val ny2 = ny * 6.6f - t2 + 1.5f
            val ny3 = -ny * 5.2f + t3 + 3.0f
            val baselineY = (y + 0.72f) * cellH
            for (x in 0 until cols) {
                val nx = x * invCols
                val r1 = sin(nx * 6.4f + ny1) * 0.5f + 0.5f
                val r2 = sin(nx * 3.8f + ny2) * 0.5f + 0.5f
                val r3 = sin(nx * 2.5f + ny3) * 0.5f + 0.5f
                val raw = r1 * 0.45f + r2 * 0.35f + r3 * 0.20f
                if (raw <= 0.30f) continue
                val crest = (raw - 0.30f) * 1.4285715f
                // Mild gamma curve (~1.18) keeps ribbons rich while preserving soft ember edges.
                val intensity = crest * (0.82f + 0.18f * crest)
                val glyphIdx = (intensity * maxGlyphIdx + 0.45f).toInt().coerceIn(1, maxGlyphIdx)
                val colorIdx = (intensity * maxColorIdx).toInt().coerceIn(0, maxColorIdx)
                paint.color = palette[colorIdx]
                native.drawText(
                    glyphs[glyphIdx],
                    (x + 0.5f) * cellW,
                    baselineY,
                    paint,
                )
            }
        }
    }
}

private const val AMBIENT_WAVE_COLS = 32
private const val AMBIENT_WAVE_ROWS = 60
private const val AMBIENT_WAVE_FRAME_MS = 95L

private val AMBIENT_WAVE_GLYPHS = arrayOf(" ", ".", ":", "-", "~", "=", "+", "*")

private val AMBIENT_WAVE_PALETTE = intArrayOf(
    0xFF360000.toInt(),
    0xFF520000.toInt(),
    0xFF740000.toInt(),
    0xFF980000.toInt(),
    0xFFBE0000.toInt(),
    0xFFDE0808.toInt(),
    0xFFF61A1A.toInt(),
)

/** Glass-tinted container for modal content using the same neutral bounded material as menus. */
@Composable
fun GlassDialogTheme(content: @Composable () -> Unit) {
    val container = HertzGlass.dialogFill()
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(surfaceContainerHigh = container),
        shapes = MaterialTheme.shapes,
        typography = MaterialTheme.typography,
        content = content,
    )
}
