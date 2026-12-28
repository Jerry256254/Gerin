package cz.kuclab.hertzchat.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import cz.kuclab.hertzchat.ui.theme.HertzDimensions

/**
 * Keeps scrolling lists completely flat with zero gradient overlays so content
 * passes cleanly behind blurred floating glass bars.
 */
@Composable
fun Modifier.softScrollFade(
    fade: Dp = HertzDimensions.ScrollFade,
    fadeTop: Boolean = true,
    fadeBottom: Boolean = true,
): Modifier = this
