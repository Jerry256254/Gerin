package cz.kuclab.hertzchat.ui.common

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import cz.kuclab.hertzchat.ui.theme.GerinPalette
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzMotion
import cz.kuclab.hertzchat.ui.theme.HertzOnScrim
import cz.kuclab.hertzchat.ui.theme.HertzScrim
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeChild

/**
 * The app's glass language: smoked optical obsidian glass over pure OLED black
 * with subtle crimson refraction, a vertical beveled specular rim, and real blur.
 *
 * Two blur mechanisms, because Android gives no single one:
 * - in-layout chrome and home surfaces blur via Haze: the screen puts
 *   [dev.chrisbanes.haze.haze] on the background or scrolling content and passes
 *   the [HazeState] down to glass surfaces, which register with [hazeChild].
 * - popup menus, dialogs and bottom sheets use [activityGlassBlur]: a neutral
 *   activity snapshot drawn only inside the element's clipped bounds.
 */
object HertzGlass {
    /** Smoked translucent pane for cards, rows and incoming messages. */
    @Composable
    fun fill(): Color = Color(GerinPalette.SurfaceContainer).copy(alpha = 0.64f)

    /** Raised smoked pane for floating pills, switches and active surfaces. */
    @Composable
    fun fillRaised(): Color = Color(GerinPalette.SurfaceHigh).copy(alpha = 0.78f)

    /** Subtle ruby-tinted smoked glass for active states, badges and subtle highlights. */
    @Composable
    fun fillAccentTint(): Color = Color(GerinPalette.Primary).copy(alpha = 0.16f)

    /** Pinned composer and controls use a denser frosted pane for crisp legibility. */
    @Composable
    fun fillPinned(): Color = Color(GerinPalette.SurfaceHigh).copy(alpha = 0.82f)

    /** Menus stay crisp over the page while letting internal blur breathe softly. */
    @Composable
    fun menuFill(): Color = Color(GerinPalette.SurfaceHighest).copy(alpha = 0.90f)

    /** Dialogs and sheets stay readable over the page with soft internal blur. */
    @Composable
    fun dialogFill(): Color = Color(GerinPalette.SurfaceHighest).copy(alpha = 0.94f)

    /** Base glass edge color. */
    @Composable
    fun stroke(): Color = Color(GerinPalette.Border)

    /** Directional top-lit specular glass bevel brush. */
    @Composable
    fun edgeBrush(accent: Boolean = false): Brush = if (accent) {
        Brush.verticalGradient(
            colors = listOf(
                Color(GerinPalette.BorderAccentTop),
                Color(GerinPalette.BorderAccent),
                Color(GerinPalette.Primary).copy(alpha = 0.28f),
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(GerinPalette.BorderHighlight),
                Color(GerinPalette.Border),
                Color(GerinPalette.BorderSubtle),
            ),
        )
    }

    /** Subtle top specular reflection inside smoked glass panes. */
    @Composable
    fun sheenBrush(accent: Boolean = false): Brush = Brush.verticalGradient(
        0.0f to Color.White.copy(alpha = if (accent) 0.14f else 0.06f),
        0.45f to Color.Transparent,
    )

    /** Frosted smoked tint used by in-layout Haze surfaces. */
    @Composable
    fun hazeTint(): Color = Color(GerinPalette.SurfaceLow).copy(alpha = 0.50f)

    /** Shared Haze style for neutral smoked glass. */
    @Composable
    fun hazeStyle(tint: Color = hazeTint()): HazeStyle =
        HazeStyle(tint = tint, blurRadius = HertzDimensions.BlurRadius, noiseFactor = 0f)

    /** Own messages use pure crimson red. */
    @Composable
    fun bubbleMine(): Color = MaterialTheme.colorScheme.primary

    /** Other people's bubbles use neutral smoked glass. */
    @Composable
    fun bubbleTheirs(): Color = fill()

    /** Main text on glass. */
    @Composable
    fun contentOnGlass(): Color = MaterialTheme.colorScheme.onSurface

    /** Small accent text uses the accessible lifted 0-degree red. */
    @Composable
    fun accentText(): Color = Color(GerinPalette.PrimaryText)
}

/**
 * Beveled specular hairline edge around a glass surface. Top catches light
 * crisply and fades toward the bottom edge for tangible optical depth.
 */
fun Modifier.glassEdge(
    shape: Shape,
    interactionSource: MutableInteractionSource? = null,
    accent: Boolean = false,
): Modifier = composed {
    val focused = interactionSource?.collectIsFocusedAsState()?.value == true
    val base = border(width = HertzDimensions.Hairline, brush = HertzGlass.edgeBrush(accent), shape = shape)
    // Focus adds an instant ring; the base hairline never changes width, so
    // focusing a field cannot re-measure or shift its contents by one pixel.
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
 * One smoked-glass panel: tinted shadow, translucent fill or live Haze blur,
 * subtle top optical sheen, and a directional beveled specular hairline.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = HertzShapes.Card,
    fill: Color = HertzGlass.fill(),
    showEdge: Boolean = true,
    accentEdge: Boolean = false,
    showSheen: Boolean = true,
    shadowElevation: Dp = HertzDimensions.GlassElevation,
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
    val interactive = enabled && (onClick != null || onLongClick != null)
    val press = if (interactive) glassPressAlpha(source) else 0f
    val scrim = MaterialTheme.colorScheme.scrim
    val pressColor = HertzGlass.contentOnGlass()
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
    val renderSheen = showSheen && (useHaze || fill.alpha > 0.02f)
    val sheen = HertzGlass.sheenBrush(accent = accentEdge)
    Box(
        modifier = modifier
            .shadow(
                shadowElevation,
                shape,
                clip = false,
                ambientColor = scrim.copy(alpha = 0.45f),
                spotColor = scrim.copy(alpha = 0.65f),
            )
            .clip(shape)
            // Internal blur gets its own empty background child below. Applying
            // a render effect to this parent would blur content() as well.
            .then(if (internalBlur) Modifier else Modifier.background(underlay))
            .then(hazeMod)
            .then(if (renderSheen && !internalBlur) Modifier.background(sheen) else Modifier)
            .then(clickableMod)
            .then(if (internalBlur) Modifier else edgeMod),
    ) {
        if (internalBlur) {
            Box(Modifier.matchParentSize().activityGlassBlur())
            // A translucent reading fill sits above the blurred bitmap and
            // below the sharp content, exactly like the in-layout Haze chrome.
            Box(Modifier.matchParentSize().background(underlay))
            if (renderSheen) {
                Box(Modifier.matchParentSize().background(sheen))
            }
        }
        content()
        if (internalBlur) {
            Box(Modifier.matchParentSize().then(edgeMod))
        }
        if (press > 0f) {
            Box(Modifier.matchParentSize().background(pressColor.copy(alpha = 0.09f * press), shape))
        }
    }
}

/**
 * Press feedback for glass: no ripple wash (gone app-wide, it read as a grey
 * shadow blooming over the frost). Instead the surface tints a breath brighter
 * while held. Returns the animated pressed-ness 0..1 for overlays.
 */
@Composable
fun glassPressAlpha(interactionSource: MutableInteractionSource): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    return animateFloatAsState(if (pressed) 1f else 0f, HertzMotion.pressSpec(), label = "glassPress").value
}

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
    val hazeMod = if (blurred) {
        Modifier.hazeChild(hazeState!!, HertzShapes.Pill, HertzGlass.hazeStyle())
    } else {
        Modifier
    }
    val underlay = if (blurred) HertzGlass.hazeTint() else fill
    // Press feedback is a breath of brightness only - no ripple wash, and icons
    // and buttons are never scaled or otherwise deformed.
    val interactionSource = remember { MutableInteractionSource() }
    val press = if (enabled) glassPressAlpha(interactionSource) else 0f
    val scrim = MaterialTheme.colorScheme.scrim
    val pressColor = HertzGlass.contentOnGlass()
    val effectiveIconTint = if (enabled) iconTint else iconTint.copy(alpha = 0.38f)
    val discSize = visualSize ?: size
    val isAccent = (accent || danger) && enabled
    val edge = if (showFocusRing) {
        Modifier.glassEdge(HertzShapes.Pill, interactionSource, accent = isAccent)
    } else {
        Modifier.border(HertzDimensions.Hairline, HertzGlass.edgeBrush(accent = isAccent), HertzShapes.Pill)
    }
    val sheen = HertzGlass.sheenBrush(accent = isAccent)
    Box(
        modifier = modifier
            .size(size)
            .glassClickable(interactionSource, onClick, enabled = enabled),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(discSize)
                .shadow(
                    shadowElevation,
                    HertzShapes.Pill,
                    clip = false,
                    ambientColor = scrim.copy(alpha = 0.45f),
                    spotColor = scrim.copy(alpha = 0.60f),
                )
                .clip(HertzShapes.Pill)
                .background(underlay)
                .then(hazeMod)
                .background(sheen)
                .then(edge),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = effectiveIconTint,
                modifier = Modifier.offset(x = iconOffset.x, y = iconOffset.y).size(iconSize),
            )
            if (press > 0f) {
                Box(Modifier.matchParentSize().background(pressColor.copy(alpha = 0.11f * press), HertzShapes.Pill))
            }
        }
    }
}

/**
 * Pure OLED black canvas with two disciplined pure-crimson optical light pools.
 * Most of the screen remains true #000000 black while frosted Haze panes catch
 * subtle ruby refraction behind their beveled glass edges.
 */
@Composable
fun GlassAmbientBackground(modifier: Modifier = Modifier) {
    val black = Color(GerinPalette.Background)
    val crimson = Color(GerinPalette.Primary)
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = black)
        val longest = maxOf(size.width, size.height).coerceAtLeast(1f)
        // Upper-right studio key glow behind header and calendar glass.
        val topCenter = Offset(size.width * 0.88f, size.height * 0.08f)
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to crimson.copy(alpha = 0.28f),
                    0.42f to crimson.copy(alpha = 0.10f),
                    1.0f to Color.Transparent,
                ),
                center = topCenter,
                radius = longest * 0.68f,
            ),
        )
        // Lower-left deep ruby rim glow behind tasks and floating chat dock.
        val bottomCenter = Offset(size.width * 0.10f, size.height * 0.92f)
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to crimson.copy(alpha = 0.22f),
                    0.45f to crimson.copy(alpha = 0.07f),
                    1.0f to Color.Transparent,
                ),
                center = bottomCenter,
                radius = longest * 0.62f,
            ),
        )
    }
}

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
