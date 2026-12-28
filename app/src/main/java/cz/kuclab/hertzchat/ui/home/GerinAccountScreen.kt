package cz.kuclab.hertzchat.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.data.agent.GerinAgentStatus
import cz.kuclab.hertzchat.ui.assistant.agent.GerinAgentViewModel
import cz.kuclab.hertzchat.ui.assistant.agent.GerinFeatureContent
import cz.kuclab.hertzchat.ui.assistant.agent.GerinFeaturesViewModel
import cz.kuclab.hertzchat.ui.assistant.agent.GerinProfileContent
import cz.kuclab.hertzchat.ui.assistant.agent.gerinMascotState
import cz.kuclab.hertzchat.ui.common.GlassAmbientBackground
import cz.kuclab.hertzchat.ui.common.HertzGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import cz.kuclab.hertzchat.ui.common.GlassBar
import cz.kuclab.hertzchat.ui.common.HertzAlertDialog
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.GlassTextButton
import cz.kuclab.hertzchat.ui.theme.HertzMotion
import androidx.compose.material3.Text

@Composable
fun GerinAccountScreen(
    onBack: () -> Unit,
    agentViewModel: GerinAgentViewModel = hiltViewModel(),
    featureViewModel: GerinFeaturesViewModel = hiltViewModel(),
) {
    val state by agentViewModel.state.collectAsState()
    val activeFeature by featureViewModel.activeFeature.collectAsState()
    var confirmRevoke by remember { mutableStateOf(false) }

    val hazeState = remember { HazeState() }
    Scaffold { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (activeFeature == null) {
                            Modifier.haze(hazeState, HertzGlass.hazeStyle())
                        } else {
                            Modifier
                        },
                    ),
            ) {
                GlassAmbientBackground()
                val featureEnter = HertzMotion.containerSpec<Float>()
                val featureExit = HertzMotion.overlayExitSpec<Float>()
                AnimatedContent(
                    targetState = activeFeature,
                    transitionSpec = {
                        (fadeIn(featureEnter) togetherWith fadeOut(featureExit))
                            .using(SizeTransform(clip = false) { _, _ -> snap() })
                    },
                    contentKey = { feature -> feature?.name ?: "account" },
                    label = "gerinAccountFeature",
                    modifier = Modifier.fillMaxSize(),
                ) { feature ->
                    if (feature == null) {
                        GerinProfileContent(
                            state = state,
                            mascotState = gerinMascotState(
                                connected = state.networkOnline && state.status == GerinAgentStatus.CONNECTED,
                                hasLink = state.hasLink,
                                phase = null,
                                errorCode = state.errorCode,
                                stopped = false,
                                doneMessageVisible = false,
                            ),
                            viewModel = featureViewModel,
                            onOpenFeature = featureViewModel::open,
                            onLogout = { confirmRevoke = true },
                        )
                    } else {
                        GerinFeatureContent(
                            feature = feature,
                            viewModel = featureViewModel,
                            onBack = featureViewModel::close,
                        )
                    }
                }
            }
            if (activeFeature == null) {
                GlassBar(
                    title = stringResource(R.string.gerin_home_account),
                    hazeState = hazeState,
                    onBack = onBack,
                    modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter),
                )
            }
        }
    }

    if (confirmRevoke) {
        HertzAlertDialog(
            onDismissRequest = { confirmRevoke = false },
            title = { Text(stringResource(R.string.gerin_agent_logout)) },
            text = { Text(stringResource(R.string.gerin_home_logout_confirm)) },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { confirmRevoke = false })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.gerin_agent_logout),
                    onClick = {
                        confirmRevoke = false
                        agentViewModel.revoke()
                        onBack()
                    },
                    destructive = true,
                )
            },
        )
    }
}
