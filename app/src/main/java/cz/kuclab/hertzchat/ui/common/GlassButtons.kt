package cz.kuclab.hertzchat.ui.common

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import dev.chrisbanes.haze.HazeState

/** Calm text action for dialogs, cards and inline controls. */
@Composable
fun GlassTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    contentColor: Color? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val resolvedColor = contentColor ?: if (destructive) scheme.error else HertzGlass.accentText()
    val effectiveColor = if (enabled) resolvedColor else resolvedColor.copy(alpha = 0.38f)
    GlassSurface(
        modifier = modifier.defaultMinSize(
            minWidth = HertzDimensions.TouchTarget,
            minHeight = HertzDimensions.ControlHeight,
        ),
        shape = HertzShapes.Control,
        fill = Color.Transparent,
        showEdge = false,
        showSheen = false,
        shadowElevation = HertzDimensions.NoElevation,
        onClick = onClick,
        enabled = enabled,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = effectiveColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(
                    horizontal = HertzDimensions.CardPadding,
                    vertical = HertzDimensions.GridLarge,
                ),
        )
    }
}

/** Primary crimson glass, outlined smoked glass, or destructive pill action. */
@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = true,
    destructive: Boolean = false,
    icon: ImageVector? = null,
    hazeState: HazeState? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val containerColor = when {
        !enabled -> HertzGlass.fill()
        filled && destructive -> scheme.error
        filled -> scheme.primary.copy(alpha = if (hazeState != null) 0.90f else 1f)
        destructive -> scheme.errorContainer.copy(alpha = 0.45f)
        else -> HertzGlass.fillRaised().copy(alpha = 0.62f)
    }
    val contentColor = when {
        !enabled -> HertzGlass.contentOnGlass().copy(alpha = 0.38f)
        destructive -> if (filled) scheme.onError else scheme.error
        filled -> scheme.onPrimary
        else -> HertzGlass.contentOnGlass()
    }
    val useAccentEdge = enabled && (filled || destructive)
    GlassSurface(
        modifier = modifier.defaultMinSize(
            minWidth = HertzDimensions.TouchTarget,
            minHeight = HertzDimensions.ControlHeight,
        ),
        shape = HertzShapes.Control,
        fill = containerColor,
        accentEdge = useAccentEdge,
        shadowElevation = if (filled && enabled) HertzDimensions.FloatingElevation else HertzDimensions.NoElevation,
        hazeState = hazeState,
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(
                    horizontal = HertzDimensions.GridXLarge,
                    vertical = HertzDimensions.GridLarge,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier
                        .padding(end = HertzDimensions.ControlGap)
                        .size(HertzDimensions.IconSize),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
