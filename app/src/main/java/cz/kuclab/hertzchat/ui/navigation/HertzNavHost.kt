package cz.kuclab.hertzchat.ui.navigation

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.IntOffset
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cz.kuclab.hertzchat.data.agent.GerinAgentStatus
import cz.kuclab.hertzchat.ui.assistant.agent.GerinAgentScreen
import cz.kuclab.hertzchat.ui.assistant.agent.GerinAgentViewModel
import cz.kuclab.hertzchat.ui.assistant.agent.GerinFeature
import cz.kuclab.hertzchat.ui.assistant.agent.GerinFeatureContent
import cz.kuclab.hertzchat.ui.assistant.agent.GerinFeaturesViewModel
import cz.kuclab.hertzchat.ui.common.GlassAmbientBackground
import cz.kuclab.hertzchat.ui.home.GerinHomeScreen
import cz.kuclab.hertzchat.ui.home.GerinSignInScreen
import cz.kuclab.hertzchat.ui.settings.SettingsScreen
import cz.kuclab.hertzchat.ui.theme.HertzMotion
import cz.kuclab.hertzchat.ui.update.UpdateAvailableDialog
import kotlinx.coroutines.delay

@Composable
fun HertzNavHost(
    viewModel: RootViewModel = hiltViewModel(),
    notificationTarget: NotificationTarget? = null,
    onNotificationTargetHandled: () -> Unit = {},
    gerinOAuthCallback: Uri? = null,
    onGerinOAuthCallbackHandled: () -> Unit = {},
    openGerinAgent: Boolean = false,
    onOpenGerinAgentHandled: () -> Unit = {},
) {
    val startDestination by viewModel.startDestination.collectAsState()
    val startupUpdate by viewModel.startupUpdate.collectAsState()
    val startupUpdateState by viewModel.startupUpdateState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val destination = startDestination ?: return
    val agentViewModel: GerinAgentViewModel = hiltViewModel()
    val agentState by agentViewModel.state.collectAsState()
    val sessionLoaded by agentViewModel.sessionLoaded.collectAsState()

    // Wait for local session storage hydration before deciding sign-in vs home so
    // cold start or Activity recreation never flashes the login screen.
    if (!sessionLoaded) {
        GlassAmbientBackground()
        return
    }

    val signedIn = agentState.hasLink &&
        agentState.status != GerinAgentStatus.NOT_PAIRED &&
        agentState.status != GerinAgentStatus.REVOKED &&
        agentState.status != GerinAgentStatus.PAIRING

    // Single app-wide foreground lifecycle owner: keeps live SSE + mascot + activity
    // running smoothly across Home, Chat, and Settings without dropping on back navigation.
    DisposableEffect(lifecycleOwner, agentViewModel, signedIn) {
        if (signedIn && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            agentViewModel.startForeground()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (signedIn) agentViewModel.startForeground()
                Lifecycle.Event.ON_PAUSE -> agentViewModel.stopForeground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (!signedIn) agentViewModel.stopForeground()
        }
    }

    if (!signedIn) {
        GerinSignInScreen(
            oauthCallback = gerinOAuthCallback,
            onOAuthCallbackHandled = onGerinOAuthCallbackHandled,
            viewModel = agentViewModel,
        )
        startupUpdate?.let { info ->
            UpdateAvailableDialog(
                info = info,
                updateState = startupUpdateState,
                onUpdate = viewModel::downloadAndInstallStartupUpdate,
                onOpenReleasePage = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.releaseUrl))) }
                },
                onOpenInstallSettings = viewModel::openInstallSettings,
                onDismiss = viewModel::dismissStartupUpdate,
            )
        }
        return
    }

    val navController = rememberNavController()
    val enterOffsetSpec = HertzMotion.screenEnterSpec<IntOffset>()
    val exitOffsetSpec = HertzMotion.screenExitSpec<IntOffset>()
    NavHost(
        navController = navController,
        startDestination = destination,
        enterTransition = {
            slideInHorizontally(animationSpec = enterOffsetSpec) { it / 4 }
        },
        exitTransition = {
            slideOutHorizontally(animationSpec = exitOffsetSpec) { -it / 4 }
        },
        popEnterTransition = {
            slideInHorizontally(animationSpec = exitOffsetSpec) { -it / 4 }
        },
        popExitTransition = {
            slideOutHorizontally(animationSpec = exitOffsetSpec) { it / 4 }
        },
    ) {
        composable(Routes.HOME) {
            GerinHomeScreen(
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenChat = { navController.navigate(Routes.GERIN_AGENT) },
                onOpenFeature = { feature -> navController.navigate(Routes.settingsFeature(feature.name)) },
                agentViewModel = agentViewModel,
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenFeature = { feature -> navController.navigate(Routes.settingsFeature(feature.name)) },
                agentViewModel = agentViewModel,
            )
        }
        composable(
            route = Routes.SETTINGS_FEATURE,
            arguments = listOf(navArgument("feature") { type = NavType.StringType }),
        ) { entry ->
            val feature = runCatching {
                GerinFeature.valueOf(entry.arguments?.getString("feature").orEmpty())
            }.getOrNull()
            val featureViewModel: GerinFeaturesViewModel = hiltViewModel()
            val featureLifecycleOwner = LocalLifecycleOwner.current
            if (feature == null) {
                LaunchedEffect(Unit) { navController.popBackStack() }
            } else {
                LaunchedEffect(feature) { featureViewModel.open(feature) }
                LaunchedEffect(featureLifecycleOwner, feature) {
                    featureLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                        while (true) {
                            delay(20_000L)
                            featureViewModel.refreshActive(silentErrorIfCached = true)
                        }
                    }
                }
                Scaffold { padding ->
                    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                        GlassAmbientBackground()
                        GerinFeatureContent(
                            feature = feature,
                            viewModel = featureViewModel,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
        composable(Routes.GERIN_AGENT) {
            GerinAgentScreen(
                onBack = { navController.popBackStack() },
                oauthCallback = gerinOAuthCallback,
                onOAuthCallbackHandled = onGerinOAuthCallbackHandled,
                viewModel = agentViewModel,
            )
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    LaunchedEffect(currentRoute, gerinOAuthCallback) {
        val callback = gerinOAuthCallback ?: return@LaunchedEffect
        if (currentRoute == null) return@LaunchedEffect
        if (currentRoute != Routes.GERIN_AGENT) {
            navController.navigate(Routes.GERIN_AGENT) { launchSingleTop = true }
        }
    }

    LaunchedEffect(currentRoute, openGerinAgent) {
        if (!openGerinAgent || currentRoute == null) return@LaunchedEffect
        if (currentRoute != Routes.GERIN_AGENT) {
            navController.navigate(Routes.GERIN_AGENT) { launchSingleTop = true }
        }
        onOpenGerinAgentHandled()
    }

    LaunchedEffect(notificationTarget) {
        if (notificationTarget != null) onNotificationTargetHandled()
    }

    startupUpdate?.let { info ->
        UpdateAvailableDialog(
            info = info,
            updateState = startupUpdateState,
            onUpdate = viewModel::downloadAndInstallStartupUpdate,
            onOpenReleasePage = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.releaseUrl))) }
            },
            onOpenInstallSettings = viewModel::openInstallSettings,
            onDismiss = viewModel::dismissStartupUpdate,
        )
    }
}
