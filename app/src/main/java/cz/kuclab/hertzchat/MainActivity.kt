package cz.kuclab.hertzchat

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import cz.kuclab.hertzchat.data.agent.GerinAgentNotifier
import cz.kuclab.hertzchat.data.agent.GerinAgentRepository
import cz.kuclab.hertzchat.data.agent.NotificationPermissionPrompt
import cz.kuclab.hertzchat.data.agent.isGerinOAuthCallback
import cz.kuclab.hertzchat.diagnostics.CrashReportDialog
import cz.kuclab.hertzchat.locale.LocalePrefs
import cz.kuclab.hertzchat.locale.resolveEffectiveAccountLanguage
import cz.kuclab.hertzchat.ui.navigation.HertzNavHost
import cz.kuclab.hertzchat.ui.navigation.NotificationTarget
import cz.kuclab.hertzchat.ui.navigation.toNotificationTarget
import cz.kuclab.hertzchat.ui.theme.HertzChatTheme
import cz.kuclab.hertzchat.ui.theme.applyHertzWindowTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

private class GerinOAuthIntent(val uri: Uri)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var gerinAgentRepository: GerinAgentRepository

    private val notificationTarget = mutableStateOf<NotificationTarget?>(null)
    private val gerinOAuthCallback = mutableStateOf<GerinOAuthIntent?>(null)
    private val openGerinAgent = mutableStateOf(false)
    private var composeFocusManager: FocusManager? = null

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* denied means no system notifications */ }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocalePrefs.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_HertzChat)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applyHertzWindowTheme(this)
        val appliedLanguage = resolveEffectiveAccountLanguage(LocalePrefs.getLanguageCode(this))
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                gerinAgentRepository.syncedAccountLanguage.collect { serverLang ->
                    if (serverLang != null && serverLang != appliedLanguage) {
                        recreate()
                    }
                }
            }
        }
        val openAgent = intent.action == GerinAgentNotifier.ACTION_OPEN_GERIN_AGENT
        openGerinAgent.value = openAgent
        val oauthCallback = if (openAgent) false else handleGerinOAuthIntent(intent)
        notificationTarget.value = if (oauthCallback || openAgent) null else intent.toNotificationTarget()
        setContent {
            HertzChatTheme {
                val focusManager = LocalFocusManager.current
                SideEffect { composeFocusManager = focusManager }
                Surface(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        HertzNavHost(
                            notificationTarget = notificationTarget.value,
                            onNotificationTargetHandled = { notificationTarget.value = null },
                            gerinOAuthCallback = gerinOAuthCallback.value?.uri,
                            onGerinOAuthCallbackHandled = { gerinOAuthCallback.value = null },
                            openGerinAgent = openGerinAgent.value,
                            onOpenGerinAgentHandled = { openGerinAgent.value = false },
                        )
                        CrashReportDialog()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val openAgent = intent.action == GerinAgentNotifier.ACTION_OPEN_GERIN_AGENT
        openGerinAgent.value = openAgent
        val oauthCallback = if (openAgent) false else handleGerinOAuthIntent(intent)
        notificationTarget.value = if (oauthCallback || openAgent) null else intent.toNotificationTarget()
    }

    private fun handleGerinOAuthIntent(intent: Intent): Boolean {
        val uri = intent.data ?: return false
        if (!isGerinOAuthCallback(uri)) return false
        gerinOAuthCallback.value = GerinOAuthIntent(uri)
        intent.data = null
        return true
    }

    override fun onResume() {
        super.onResume()
        window.decorView.post { requestNotificationPermissionIfNeeded() }
    }

    override fun onPause() {
        runCatching { composeFocusManager?.clearFocus(force = true) }
        runCatching { currentFocus?.clearFocus() }
        runCatching {
            val inputMethodManager = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            inputMethodManager.hideSoftInputFromWindow(window.decorView.windowToken, 0)
        }
        super.onPause()
    }

    override fun onDestroy() {
        composeFocusManager = null
        super.onDestroy()
    }

    private fun requestNotificationPermissionIfNeeded() {
        val pending = NotificationPermissionPrompt.consumePending(this)
        NotificationPermissionPrompt.request(this, openSettingsWhenBlocked = pending) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
