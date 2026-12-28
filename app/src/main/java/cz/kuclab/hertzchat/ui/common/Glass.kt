package cz.kuclab.hertzchat.ui.common

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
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
 * Flat smoked-glass language over pure #000000 black: translucent surfaces with
 * real Haze blur over scrolling content, uniform 1 dp hairline borders, and
 * zero gradients, drop shadows, or 3D bevels.
 */
object HertzGlass {
    /** Flat smoked pane for cards, rows and incoming messages. */
    @Composable
    fun fill(): Color = Color(GerinPalette.SurfaceContainer).copy(alpha = 0.78f)

    /** Raised flat smoked pane for pills and inner surfaces. */
    @Composable
    fun fillRaised(): Color = Color(GerinPalette.SurfaceHigh).copy(alpha = 0.86f)

    /** Subtle flat red tint for active or highlighted pill chips. */
    @Composable
    fun fillAccentTint(): Color = Color(GerinPalette.Primary).copy(alpha = 0.16f)

    /** Pinned composer and floating controls. */
    @Composable
    fun fillPinned(): Color = Color(GerinPalette.SurfaceHigh).copy(alpha = 0.88f)

    /** Menus stay crisp over blurred background. */
    @Composable
    fun menuFill(): Color = Color(GerinPalette.SurfaceHighest).copy(alpha = 0.92f)

    /** Dialogs and sheets stay readable over blurred background. */
    @Composable
    fun dialogFill(): Color = Color(GerinPalette.SurfaceHighest).copy(alpha = 0.96f)

    /** Uniform flat glass hairline edge. */
    @Composable
    fun stroke(): Color = Color(GerinPalette.Border)

    /** Uniform flat red hairline edge. */
    @Composable
    fun accentStroke(): Color = Color(GerinPalette.BorderAccent)

    /** Flat frosted tint used by in-layout Haze surfaces. */
    @Composable
    fun hazeTint(): Color = Color(GerinPalette.SurfaceContainer).copy(alpha = 0.62f)

    /** Shared Haze style for blurred floating chrome. */
    @Composable
    fun hazeStyle(tint: Color = hazeTint()): HazeStyle =
        HazeStyle(tint = tint, blurRadius = HertzDimensions.BlurRadius, noiseFactor = 0f)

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
    val interactive = enabled && (onClick != null || onLongClick != null)
    val press = if (interactive) glassPressAlpha(source) else 0f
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
        if (press > 0f) {
            Box(Modifier.matchParentSize().background(pressColor.copy(alpha = 0.08f * press), shape))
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
    val pressColor = HertzGlass.contentOnGlass()
    val effectiveIconTint = if (enabled) iconTint else iconTint.copy(alpha = 0.38f)
    val discSize = visualSize ?: size
    val isSolidFill = (accent || danger) && enabled
    val edge = when {
        isSolidFill && showFocusRing -> Modifier.glassFocusRing(HertzShapes.Pill, interactionSource)
        isSolidFill -> Modifier
        showFocusRing -> Modifier.glassEdge(HertzShapes.Pill, interactionSource)
        else -> Modifier.border(HertzDimensions.Hairline, HertzGlass.stroke(), HertzShapes.Pill)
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
                .clip(HertzShapes.Pill)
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
            if (press > 0f) {
                Box(Modifier.matchParentSize().background(pressColor.copy(alpha = 0.10f * press), HertzShapes.Pill))
            }
        }
    }
}

/** Pure flat #000000 OLED black canvas with zero gradients. */
@Composable
fun GlassAmbientBackground(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(GerinPalette.Background)),
    )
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
