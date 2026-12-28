package cz.kuclab.hertzchat.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import dev.chrisbanes.haze.HazeState

/** The one card style used across the whole app - the shared smoked-glass material (see [GlassSurface]). */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    shape: Shape = HertzShapes.Card,
    containerColor: Color = HertzGlass.fill(),
    shadowElevation: Dp = HertzDimensions.NoElevation,
    hazeState: HazeState? = null,
    accentEdge: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassSurface(
        modifier = modifier,
        shape = shape,
        fill = containerColor,
        accentEdge = accentEdge,
        shadowElevation = shadowElevation,
        hazeState = hazeState,
        onClick = onClick,
        onLongClick = onLongClick,
        enabled = enabled,
    ) {
        Column(content = content)
    }
}
