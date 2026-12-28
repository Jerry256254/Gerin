package cz.kuclab.hertzchat.ui.navigation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.kuclab.hertzchat.BuildConfig
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.data.agent.GerinAgentRepository
import cz.kuclab.hertzchat.ui.assistant.agent.warmGerinAgentMessageRows
import cz.kuclab.hertzchat.ui.settings.UpdateCheckState
import cz.kuclab.hertzchat.update.UpdateChecker
import cz.kuclab.hertzchat.update.UpdateInfo
import cz.kuclab.hertzchat.update.UpdateInstaller
import cz.kuclab.hertzchat.update.isNewerVersion
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class RootViewModel @Inject constructor(
    private val agentRepository: GerinAgentRepository,
    private val updateChecker: UpdateChecker,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _startDestination = MutableStateFlow<String?>(Routes.HOME)
    val startDestination: StateFlow<String?> = _startDestination

    private val _homeDestination = MutableStateFlow(Routes.HOME)
    val homeDestination: StateFlow<String> = _homeDestination

    private val _startupUpdate = MutableStateFlow<UpdateInfo?>(null)
    val startupUpdate: StateFlow<UpdateInfo?> = _startupUpdate

    private val _startupUpdateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val startupUpdateState: StateFlow<UpdateCheckState> = _startupUpdateState

    init {
        agentRepository.restore()
        viewModelScope.launch(Dispatchers.Default) {
            agentRepository.messages.collect { messages ->
                warmGerinAgentMessageRows(messages)
            }
        }
        checkStartupUpdate()
    }

    private fun checkStartupUpdate() {
        viewModelScope.launch {
            updateChecker.checkLatestVersion().onSuccess { info ->
                if (isNewerVersion(info.latestVersion, BuildConfig.VERSION_NAME)) {
                    _startupUpdate.value = info
                }
            }
        }
    }

    fun dismissStartupUpdate() {
        if (_startupUpdateState.value is UpdateCheckState.Downloading) return
        _startupUpdate.value = null
        _startupUpdateState.value = UpdateCheckState.Idle
    }

    fun downloadAndInstallStartupUpdate() {
        val info = _startupUpdate.value ?: return
        val apkUrl = info.apkUrl ?: return
        if (!UpdateInstaller.canInstall(context)) {
            _startupUpdateState.value = UpdateCheckState.InstallBlocked(info.latestVersion, apkUrl)
            return
        }
        _startupUpdateState.value = UpdateCheckState.Downloading(info.latestVersion, 0f)
        viewModelScope.launch {
            val dest = File(File(context.cacheDir, "updates").apply { mkdirs() }, "gerin-${info.latestVersion}.apk")
            UpdateInstaller.downloadApk(context, apkUrl, dest) { progress ->
                _startupUpdateState.value = UpdateCheckState.Downloading(info.latestVersion, progress)
            }.fold(
                onSuccess = { file ->
                    UpdateInstaller.installApk(context, file)
                    _startupUpdateState.value = UpdateCheckState.Idle
                    _startupUpdate.value = null
                },
                onFailure = { e ->
                    val reason = e.message ?: context.getString(R.string.settings_unknown_error)
                    _startupUpdateState.value = UpdateCheckState.Error(
                        context.getString(R.string.settings_download_failed, reason),
                    )
                },
            )
        }
    }

    fun openInstallSettings() = UpdateInstaller.openUnknownSourcesSettings(context)
}
