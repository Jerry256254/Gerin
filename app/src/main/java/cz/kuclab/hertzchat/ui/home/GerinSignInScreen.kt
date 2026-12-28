package cz.kuclab.hertzchat.ui.home

import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.data.agent.GerinAgentStatus
import cz.kuclab.hertzchat.ui.assistant.agent.GerinAgentViewModel
import cz.kuclab.hertzchat.ui.common.GerinContactAvatar
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.GlassSurface
import cz.kuclab.hertzchat.ui.common.GlassTextButton
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.theme.GerinPalette
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzMotion
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun GerinSignInScreen(
    oauthCallback: Uri?,
    onOAuthCallbackHandled: () -> Unit,
    viewModel: GerinAgentViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val authorizationUrl by viewModel.authorizationUrl.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(oauthCallback) {
        if (oauthCallback != null) {
            viewModel.handleCallback(oauthCallback)
            onOAuthCallbackHandled()
        }
    }
    LaunchedEffect(authorizationUrl) {
        val url = authorizationUrl ?: return@LaunchedEffect
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            viewModel.cancelPairing()
        }
        viewModel.authorizationLaunched()
    }

    val hazeState = remember { HazeState() }
    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0)) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(GerinPalette.Background))
                .padding(padding),
        ) {
            // Full-screen animated red ASCII fire backdrop over pure OLED black,
            // feeding real-time frosted Haze blur into the bottom login card.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .haze(hazeState, HertzGlass.hazeStyle()),
            ) {
                AsciiRedFireBackground(modifier = Modifier.fillMaxSize())
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = HertzDimensions.ScreenPadding),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Premium hero header docked cleanly in the upper section.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp, start = HertzDimensions.Grid, end = HertzDimensions.Grid),
                    horizontalAlignment = Alignment.Start,
                ) {
                    GerinContactAvatar(
                        size = HertzDimensions.AvatarSizeLarge,
                        contentDescription = stringResource(R.string.app_name),
                    )
                    Spacer(modifier = Modifier.height(HertzDimensions.CardPadding))
                    Text(
                        text = stringResource(R.string.app_name),
                        color = Color(GerinPalette.Text),
                        fontSize = 44.sp,
                        lineHeight = 48.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1.2).sp,
                    )
                    Text(
                        text = "Welcome to new ecosystem",
                        color = Color(GerinPalette.Text).copy(alpha = 0.78f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.2.sp,
                        modifier = Modifier.padding(top = HertzDimensions.GridMedium),
                    )
                }

                // Frosted login card docked cleanly at the bottom over live blurred fire.
                GlassSurface(
                    shape = HertzShapes.Card,
                    fill = HertzGlass.dialogFill(),
                    hazeState = hazeState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = HertzDimensions.CardPadding),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HertzDimensions.CardPadding),
                        verticalArrangement = Arrangement.spacedBy(HertzDimensions.CardPadding),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(HertzDimensions.Grid)) {
                            Text(
                                text = stringResource(
                                    if (state.status == GerinAgentStatus.PAIRING) {
                                        R.string.gerin_agent_pairing_title
                                    } else {
                                        R.string.gerin_agent_connect
                                    },
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(GerinPalette.Text),
                            )
                            Text(
                                text = stringResource(
                                    if (state.status == GerinAgentStatus.PAIRING) {
                                        R.string.gerin_agent_pairing_body
                                    } else {
                                        R.string.gerin_agent_not_paired_body
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        GlassPillButton(
                            text = stringResource(
                                if (state.status == GerinAgentStatus.PAIRING) {
                                    R.string.common_retry
                                } else {
                                    R.string.gerin_agent_connect
                                },
                            ),
                            onClick = viewModel::beginPairing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                        )

                        if (state.status == GerinAgentStatus.PAIRING) {
                            GlassTextButton(
                                text = stringResource(R.string.common_cancel),
                                onClick = viewModel::cancelPairing,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen cellular-automata red ASCII fire simulation over true #000000 OLED black.
 * Uses pure crimson ember-to-flame intensities with crisp monospace density glyphs so the
 * rising flames are unmistakable across the entire background.
 */
@Composable
private fun AsciiRedFireBackground(modifier: Modifier = Modifier) {
    val reduced = HertzMotion.reduced
    val lifecycleOwner = LocalLifecycleOwner.current
    val cols = 42
    val rows = 76
    val engine = remember { AsciiFireEngine(cols, rows) }
    var frameTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(lifecycleOwner, reduced) {
        engine.warmUp(steps = 60)
        frameTick += 1
        if (reduced) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(72L)
                engine.step()
                frameTick += 1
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
        // Read frameTick inside draw scope so Canvas redraws smoothly every tick.
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick
        val cellW = size.width / cols
        val cellH = size.height / rows
        paint.textSize = (minOf(cellW * 1.48f, cellH * 1.05f)).coerceAtLeast(10f)
        val native = drawContext.canvas.nativeCanvas
        val ramp = ASCII_FIRE_RAMP
        val palette = ASCII_RED_PALETTE
        val maxColorIdx = palette.lastIndex
        val maxGlyphIdx = ramp.lastIndex

        for (y in 0 until rows) {
            val rowOffset = y * cols
            val baselineY = (y + 0.85f) * cellH
            for (x in 0 until cols) {
                val heat = engine.heat[rowOffset + x]
                if (heat <= 0.055f) continue
                val glyphIdx = (heat * maxGlyphIdx).toInt().coerceIn(1, maxGlyphIdx)
                val colorIdx = (heat * maxColorIdx).toInt().coerceIn(0, maxColorIdx)
                paint.color = palette[colorIdx]
                native.drawText(
                    ramp[glyphIdx],
                    (x + 0.5f) * cellW,
                    baselineY,
                    paint,
                )
            }
        }
    }
}

private val ASCII_FIRE_RAMP = arrayOf(" ", ".", ":", "-", "=", "+", "*", "#", "%", "@")

private val ASCII_RED_PALETTE = intArrayOf(
    0xFF280000.toInt(),
    0xFF440000.toInt(),
    0xFF660000.toInt(),
    0xFF8C0000.toInt(),
    0xFFB30000.toInt(),
    0xFFD90000.toInt(),
    0xFFEE0000.toInt(),
    0xFFFF1A1A.toInt(),
    0xFFFF382B.toInt(),
    0xFFFF5C47.toInt(),
    0xFFFF856E.toInt(),
    0xFFFFB29E.toInt(),
)

private class AsciiFireEngine(
    private val cols: Int,
    private val rows: Int,
) {
    val heat = FloatArray(cols * rows)
    private val next = FloatArray(cols * rows)
    private val rng = Random(2026)
    private var phase = 0f

    fun warmUp(steps: Int) {
        repeat(steps) { step() }
    }

    fun step() {
        phase += 0.16f
        val bottomRow = (rows - 1) * cols
        val preBottomRow = (rows - 2) * cols
        // Seed turbulent flame tongues along the bottom two rows so tall crimson flames
        // rise organically across the entire screen height.
        for (x in 0 until cols) {
            val wave1 = sin(x * 0.28 + phase.toDouble()).toFloat() * 0.5f + 0.5f
            val wave2 = sin(x * 0.63 - phase.toDouble() * 1.4).toFloat() * 0.5f + 0.5f
            val burst = if (rng.nextFloat() < 0.22f) 0.25f else 0f
            val baseHeat = (0.58f + 0.28f * wave1 + 0.18f * wave2 + burst + rng.nextFloat() * 0.14f)
                .coerceIn(0.35f, 1f)
            heat[bottomRow + x] = baseHeat
            heat[preBottomRow + x] = (baseHeat * (0.88f + rng.nextFloat() * 0.12f)).coerceAtMost(1f)
        }

        // Propagate heat upward with wind flicker & gentle cooling so glowing embers
        // reach into the upper half of the screen while keeping the brand readable.
        for (y in 0 until rows - 2) {
            val dstRow = y * cols
            val srcRow1 = (y + 1) * cols
            val srcRow2 = (y + 2) * cols
            val heightFrac = 1f - (y.toFloat() / rows.toFloat())
            for (x in 0 until cols) {
                val left = if (x > 0) x - 1 else x
                val right = if (x < cols - 1) x + 1 else x
                val drift = when (rng.nextInt(5)) {
                    0 -> left
                    1 -> right
                    else -> x
                }
                val sample = (
                    heat[srcRow1 + drift] * 0.44f +
                        heat[srcRow1 + left] * 0.18f +
                        heat[srcRow1 + right] * 0.18f +
                        heat[srcRow2 + x] * 0.20f
                    )
                val cool = (0.008f + rng.nextFloat() * 0.017f) * (0.75f + heightFrac * 0.9f)
                next[dstRow + x] = (sample - cool).coerceIn(0f, 1f)
            }
        }
        System.arraycopy(next, 0, heat, 0, (rows - 2) * cols)
    }
}
