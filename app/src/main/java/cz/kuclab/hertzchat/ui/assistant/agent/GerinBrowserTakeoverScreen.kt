package cz.kuclab.hertzchat.ui.assistant.agent

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.network.agent.account.AccountBrowserTab
import cz.kuclab.hertzchat.ui.common.AppCard
import cz.kuclab.hertzchat.ui.common.AtomSpinner
import cz.kuclab.hertzchat.ui.common.GlassAmbientBackground
import cz.kuclab.hertzchat.ui.common.GlassBar
import cz.kuclab.hertzchat.ui.common.GlassCircleButton
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.GlassSurface
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.common.HertzScreenAppear
import cz.kuclab.hertzchat.ui.common.HertzTextField
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzIcons
import cz.kuclab.hertzchat.ui.theme.HertzMotion
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import java.net.URI
import kotlin.math.min

/**
 * Compact OLED + crimson frosted-glass remote browser/computer takeover screen.
 * Maximizes the live interactive browser preview while keeping tabs, scrolling,
 * text input, Enter, Cancel and Done cleanly docked at the edges.
 */
@Composable
fun GerinBrowserTakeoverScreen(
    viewModel: GerinBrowserViewModel,
    onClosed: () -> Unit,
) {
    val state by viewModel.takeover.collectAsState()
    BackHandler(enabled = !state.finishing) { viewModel.finish("cancel", onClosed) }
    var typed by remember { mutableStateOf("") }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }
    val hazeState = remember { HazeState() }
    val url = state.status?.url ?: state.handover?.url
    val topTitle = url?.takeIf { it.isNotBlank() }?.let(::tabLabel)
        ?: stringResource(R.string.gerin_handover_title)
    val reason = state.handover?.reason?.takeIf { it.isNotBlank() }
    val tabs = state.tabs?.tabs.orEmpty()
    val preview = state.preview

    HertzScreenAppear(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF000000))
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .haze(hazeState, HertzGlass.hazeStyle()),
            ) {
                GlassAmbientBackground(animated = false)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = HertzDimensions.ScreenPadding,
                            end = HertzDimensions.ScreenPadding,
                            top = HertzDimensions.BarContentTop + HertzDimensions.Grid,
                            bottom = HertzDimensions.GridLarge,
                        ),
                    verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    if (reason != null) {
                        GlassSurface(
                            shape = HertzShapes.CardInner,
                            fill = HertzGlass.fill(),
                            shadowElevation = HertzDimensions.NoElevation,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = HertzGlass.contentOnGlass(),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(
                                    horizontal = HertzDimensions.GridLarge,
                                    vertical = HertzDimensions.GridMedium,
                                ),
                            )
                        }
                    }

                    if (state.errorCode != null) {
                        FeatureMessage(text = featureErrorText(state.errorCode!!), error = true)
                    }

                    AnimatedVisibility(
                        visible = tabs.isNotEmpty(),
                        enter = fadeIn(HertzMotion.overlayEnterSpec()) +
                            expandVertically(HertzMotion.overlayEnterSpec()),
                        exit = fadeOut(HertzMotion.overlayExitSpec()) +
                            shrinkVertically(HertzMotion.overlayExitSpec()),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            tabs.forEach { tab ->
                                BrowserTabChip(
                                    tab = tab,
                                    selected = tab.index == (state.tabs?.activeIndex ?: 0),
                                    enabled = !state.finishing,
                                    onSelect = { viewModel.selectTab(tab.index) },
                                    onClose = { viewModel.closeTab(tab.index) },
                                )
                            }
                        }
                    }

                    // Maximized live interactive browser canvas
                    GlassSurface(
                        shape = HertzShapes.Card,
                        fill = Color(0xF2050507),
                        shadowElevation = HertzDimensions.NoElevation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .heightIn(min = 200.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged { previewSize = it }
                                .pointerInput(previewSize, preview, state.finishing) {
                                    detectTapGestures { offset ->
                                        if (state.finishing || preview == null) return@detectTapGestures
                                        val point = previewTap(
                                            offsetX = offset.x,
                                            offsetY = offset.y,
                                            box = previewSize,
                                            imageWidth = preview.width,
                                            imageHeight = preview.height,
                                        ) ?: return@detectTapGestures
                                        viewModel.click(point.first, point.second)
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            TakeoverPreview(preview = preview)
                            if (preview == null) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                    modifier = Modifier.padding(HertzDimensions.CardPadding),
                                ) {
                                    if (state.busy) {
                                        AtomSpinner(
                                            color = MaterialTheme.colorScheme.primary,
                                            size = HertzDimensions.IconSizeMedium,
                                        )
                                    }
                                    Text(
                                        text = stringResource(
                                            if (state.busy) {
                                                R.string.gerin_handover_loading
                                            } else {
                                                R.string.gerin_handover_no_preview
                                            },
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            // Floating compact scroll up/down controls tucked in bottom-right
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(HertzDimensions.GridLarge),
                                verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                            ) {
                                TakeoverScrollDot(
                                    up = true,
                                    contentDescription = stringResource(R.string.gerin_handover_scroll_up),
                                    enabled = !state.finishing,
                                    onClick = { viewModel.scroll(-240) },
                                )
                                TakeoverScrollDot(
                                    up = false,
                                    contentDescription = stringResource(R.string.gerin_handover_scroll_down),
                                    enabled = !state.finishing,
                                    onClick = { viewModel.scroll(240) },
                                )
                            }
                        }
                    }

                    // Compact docked control deck: single-row input + send/enter, plus Cancel / Done
                    GlassSurface(
                        shape = HertzShapes.Card,
                        fill = HertzGlass.fill(),
                        shadowElevation = HertzDimensions.NoElevation,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(HertzDimensions.GridLarge),
                            verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                            ) {
                                HertzTextField(
                                    value = typed,
                                    onValueChange = { typed = it.take(2_000) },
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.gerin_handover_type_label),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(
                                        onSend = {
                                            if (!state.finishing && typed.isNotEmpty()) {
                                                viewModel.type(typed)
                                                typed = ""
                                            }
                                        },
                                    ),
                                    enabled = !state.finishing,
                                    modifier = Modifier.weight(1f),
                                )
                                GlassCircleButton(
                                    icon = HertzIcons.Send,
                                    contentDescription = stringResource(R.string.gerin_handover_send_text),
                                    onClick = {
                                        viewModel.type(typed)
                                        typed = ""
                                    },
                                    enabled = !state.finishing && typed.isNotEmpty(),
                                    size = 44.dp,
                                    visualSize = 40.dp,
                                )
                                GlassPillButton(
                                    text = stringResource(R.string.gerin_handover_enter),
                                    onClick = viewModel::pressEnter,
                                    filled = false,
                                    enabled = !state.finishing,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                            ) {
                                GlassPillButton(
                                    text = stringResource(R.string.gerin_handover_cancel),
                                    onClick = { viewModel.finish("cancel", onClosed) },
                                    filled = false,
                                    enabled = !state.finishing,
                                    modifier = Modifier.weight(1f),
                                )
                                GlassPillButton(
                                    text = stringResource(R.string.gerin_handover_done),
                                    onClick = { viewModel.finish("done", onClosed) },
                                    enabled = !state.finishing,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            GlassBar(
                title = topTitle,
                hazeState = hazeState,
                onBack = { if (!state.finishing) viewModel.finish("cancel", onClosed) },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun TakeoverScrollDot(
    up: Boolean,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    GlassSurface(
        shape = HertzShapes.Pill,
        fill = Color(0xCC0E0E12),
        shadowElevation = HertzDimensions.NoElevation,
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(36.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = HertzIcons.ScrollDown,
                contentDescription = contentDescription,
                tint = HertzGlass.contentOnGlass(),
                modifier = Modifier
                    .size(HertzDimensions.IconSizeSmall)
                    .rotate(if (up) 180f else 0f),
            )
        }
    }
}

@Composable
private fun TakeoverPreview(preview: android.graphics.Bitmap?) {
    AnimatedVisibility(
        visible = preview != null,
        enter = fadeIn(HertzMotion.overlayEnterSpec()),
        exit = fadeOut(HertzMotion.overlayExitSpec()),
    ) {
        if (preview != null) {
            Image(
                bitmap = preview.asImageBitmap(),
                contentDescription = stringResource(R.string.gerin_handover_preview),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

@Composable
private fun BrowserTabChip(
    tab: AccountBrowserTab,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
) {
    val label = tab.title?.takeIf { it.isNotBlank() }
        ?: tab.url?.let(::tabLabel)
        ?: stringResource(R.string.gerin_handover_tab, tab.index + 1)
    GlassSurface(
        shape = HertzShapes.Pill,
        fill = if (selected) HertzGlass.fillAccentTint() else HertzGlass.fill(),
        accentEdge = selected,
        shadowElevation = HertzDimensions.NoElevation,
        modifier = Modifier.height(34.dp),
    ) {
        Row(
            modifier = Modifier
                .padding(start = HertzDimensions.GridLarge, end = HertzDimensions.Grid),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) HertzGlass.accentText() else HertzGlass.contentOnGlass(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .widthIn(max = 150.dp)
                    .clickable(enabled = enabled, role = Role.Tab, onClick = onSelect)
                    .padding(vertical = 6.dp),
            )
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(HertzShapes.Pill)
                    .clickable(
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onClose,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = HertzIcons.Close,
                    contentDescription = stringResource(R.string.gerin_handover_close_tab),
                    tint = if (selected) HertzGlass.accentText() else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
fun GerinHandoverCard(
    reason: String?,
    url: String?,
    onTakeOver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(HertzDimensions.CardPadding),
            verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(HertzShapes.Pill)
                        .background(HertzGlass.fillAccentTint()),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = HertzIcons.Globe,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(HertzDimensions.IconSize),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.gerin_handover_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = HertzGlass.contentOnGlass(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!url.isNullOrBlank()) {
                        Text(
                            text = tabLabel(url),
                            style = MaterialTheme.typography.labelSmall,
                            color = HertzGlass.accentText(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (!reason.isNullOrBlank()) {
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            GlassPillButton(
                text = stringResource(R.string.gerin_handover_take_over),
                onClick = onTakeOver,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

internal fun tabLabel(url: String): String {
    val host = runCatching { URI(url).host }.getOrNull()?.removePrefix("www.")
    return host?.takeIf { it.isNotBlank() } ?: url.take(24)
}

internal fun previewTap(
    offsetX: Float,
    offsetY: Float,
    box: IntSize,
    imageWidth: Int,
    imageHeight: Int,
): Pair<Float, Float>? {
    if (box.width <= 0 || box.height <= 0 || imageWidth <= 0 || imageHeight <= 0) return null
    val scale = min(box.width / imageWidth.toFloat(), box.height / imageHeight.toFloat())
    val drawnWidth = imageWidth * scale
    val drawnHeight = imageHeight * scale
    val left = (box.width - drawnWidth) / 2f
    val top = (box.height - drawnHeight) / 2f
    val x = offsetX - left
    val y = offsetY - top
    if (x < 0f || y < 0f || x > drawnWidth || y > drawnHeight) return null
    return (x / drawnWidth).coerceIn(0f, 1f) to (y / drawnHeight).coerceIn(0f, 1f)
}
