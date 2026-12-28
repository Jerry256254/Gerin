package cz.kuclab.hertzchat.ui.home

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.data.agent.GerinAgentStatus
import cz.kuclab.hertzchat.ui.assistant.agent.GerinAgentViewModel
import cz.kuclab.hertzchat.ui.common.AppCard
import cz.kuclab.hertzchat.ui.common.GerinContactAvatar
import cz.kuclab.hertzchat.ui.common.GlassAmbientBackground
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.GlassTextButton
import cz.kuclab.hertzchat.ui.theme.HertzDimensions

@Composable
fun GerinSignInScreen(
    oauthCallback: Uri?,
    onOAuthCallbackHandled: () -> Unit,
    onReady: () -> Unit,
    viewModel: GerinAgentViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val authorizationUrl by viewModel.authorizationUrl.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) { onReady() }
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

    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0)) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            GlassAmbientBackground()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = HertzDimensions.ScreenPadding),
                contentAlignment = Alignment.Center,
            ) {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = HertzDimensions.GridXXLarge,
                                vertical = HertzDimensions.SectionSpaceLarge,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        GerinContactAvatar(
                            size = HertzDimensions.DetailsAvatarSize,
                            contentDescription = null,
                        )
                        Text(
                            text = stringResource(R.string.gerin_agent_not_paired_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = HertzDimensions.GridLarge),
                        )
                        Text(
                            text = stringResource(
                                if (state.status == GerinAgentStatus.PAIRING) {
                                    R.string.gerin_agent_pairing_body
                                } else {
                                    R.string.gerin_agent_not_paired_body
                                },
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = HertzDimensions.GridMedium),
                        )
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
                                .padding(top = HertzDimensions.SectionSpaceLarge)
                                .height(50.dp),
                        )
                        if (state.status == GerinAgentStatus.PAIRING) {
                            GlassTextButton(
                                text = stringResource(R.string.common_cancel),
                                onClick = viewModel::cancelPairing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = HertzDimensions.GridMedium),
                            )
                        }
                    }
                }
            }
        }
    }
}
