package cz.kuclab.hertzchat.ui.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import cz.kuclab.hertzchat.ui.theme.HertzDimensions

/**
 * Dissolves the top and bottom of a scrolling surface into the page color.
 * Content fades out instead of stopping on a hard edge under a bar or button.
 */
@Composable
fun Modifier.softScrollFade(
    fade: Dp = HertzDimensions.ScrollFade,
    fadeTop: Boolean = true,
    fadeBottom: Boolean = true,
): Modifier {
    val color = MaterialTheme.colorScheme.background
    return drawWithContent {
        drawContent()
        val height = fade.toPx().coerceAtMost(size.height / 2f)
        if (height <= 0f) return@drawWithContent
        if (fadeTop) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(color, Color.Transparent),
                    startY = 0f,
                    endY = height,
                ),
                size = Size(size.width, height),
            )
        }
        if (fadeBottom) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, color),
                    startY = size.height - height,
                    endY = size.height,
                ),
                topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - height),
                size = Size(size.width, height),
            )
        }
    }
}
