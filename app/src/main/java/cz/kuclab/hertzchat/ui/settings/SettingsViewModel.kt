package cz.kuclab.hertzchat.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.kuclab.hertzchat.BuildConfig
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.data.agent.GerinAgentRepository
import cz.kuclab.hertzchat.data.repository.AppSettings
import cz.kuclab.hertzchat.data.repository.SettingsRepository
import cz.kuclab.hertzchat.gateway.NotificationGatewayRules
import cz.kuclab.hertzchat.gateway.NotificationGatewayStats
import cz.kuclab.hertzchat.gateway.NotificationGatewayStore
import cz.kuclab.hertzchat.update.UpdateChecker
import cz.kuclab.hertzchat.update.UpdateInstaller
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data object UpToDate : UpdateCheckState
    data class Available(val version: String, val url: String, val apkUrl: String?) : UpdateCheckState
    /** APK is streaming in; [progress] is 0..1, negative while the size is unknown. */
    data class Downloading(val version: String, val progress: Float) : UpdateCheckState
    /** The one-time "install unknown apps" toggle is still off - nothing was downloaded yet. */
    data class InstallBlocked(val version: String, val apkUrl: String) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val agentRepository: GerinAgentRepository,
    private val gatewayStore: NotificationGatewayStore,
    private val updateChecker: UpdateChecker,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    val settings = settingsRepository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())
    val gatewayRules: StateFlow<NotificationGatewayRules> = gatewayStore.rules
    val gatewayStats: StateFlow<NotificationGatewayStats> = gatewayStore.stats

    val currentVersion: String = BuildConfig.VERSION_NAME

    private val _updateCheckState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateCheckState: StateFlow<UpdateCheckState> = _updateCheckState

    fun setMediaQuality(value: String) = viewModelScope.launch { settingsRepository.setMediaQuality(value) }
    fun setNotificationsEnabled(value: Boolean) = viewModelScope.launch { settingsRepository.setNotificationsEnabled(value) }
    fun setPushWakeEnabled(value: Boolean) = viewModelScope.launch { settingsRepository.setPushWakeEnabled(value) }
    fun setSpawnScreen(value: String) = viewModelScope.launch { settingsRepository.setSpawnScreen(value) }

    /**
     * Persists the choice to both local stores and PUTs it to /account/language on
     * the process-scoped repository so Activity.recreate() never cancels the sync.
     */
    fun setLanguageCode(value: String) {
        agentRepository.updateAccountLanguage(value)
    }

    fun checkForUpdates() {
        _updateCheckState.value = UpdateCheckState.Checking
        viewModelScope.launch {
            updateChecker.checkLatestVersion().fold(
                onSuccess = { info ->
                    _updateCheckState.value = if (isNewerVersion(info.latestVersion, currentVersion)) {
                        UpdateCheckState.Available(info.latestVersion, info.releaseUrl, info.apkUrl)
                    } else {
                        UpdateCheckState.UpToDate
                    }
                },
                onFailure = { e ->
                    _updateCheckState.value = UpdateCheckState.Error(
                        e.message ?: context.getString(R.string.settings_update_check_failed),
                    )
                },
            )
        }
    }

    fun downloadAndInstall(apkUrl: String, version: String) {
        if (!UpdateInstaller.canInstall(context)) {
            _updateCheckState.value = UpdateCheckState.InstallBlocked(version, apkUrl)
            return
        }
        _updateCheckState.value = UpdateCheckState.Downloading(version, 0f)
        viewModelScope.launch {
            val dest = java.io.File(java.io.File(context.cacheDir, "updates").apply { mkdirs() }, "gerin-$version.apk")
            UpdateInstaller.downloadApk(context, apkUrl, dest) { progress ->
                _updateCheckState.value = UpdateCheckState.Downloading(version, progress)
            }.fold(
                onSuccess = { file ->
                    UpdateInstaller.installApk(context, file)
                    _updateCheckState.value = UpdateCheckState.Idle
                },
                onFailure = { e ->
                    val reason = e.message ?: context.getString(R.string.settings_unknown_error)
                    _updateCheckState.value = UpdateCheckState.Error(
                        context.getString(R.string.settings_download_failed, reason),
                    )
                },
            )
        }
    }

    fun openInstallSettings() = UpdateInstaller.openUnknownSourcesSettings(context)

    private fun isNewerVersion(remote: String, local: String): Boolean =
        cz.kuclab.hertzchat.update.isNewerVersion(remote, local)
}
