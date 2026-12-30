package cz.kuclab.hertzchat.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.kuclab.hertzchat.gateway.InstalledAppOption
import cz.kuclab.hertzchat.gateway.NotificationAppFilterMode
import cz.kuclab.hertzchat.gateway.NotificationContentCategory
import cz.kuclab.hertzchat.gateway.NotificationDetailLevel
import cz.kuclab.hertzchat.gateway.NotificationGatewayRepository
import cz.kuclab.hertzchat.gateway.NotificationGatewayRules
import cz.kuclab.hertzchat.gateway.NotificationGatewayStats
import cz.kuclab.hertzchat.gateway.PhoneActionPermissions
import cz.kuclab.hertzchat.gateway.QueuedGatewayNotification
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class NotificationGatewayViewModel @Inject constructor(
    private val repository: NotificationGatewayRepository,
) : ViewModel() {

    val rules: StateFlow<NotificationGatewayRules> = repository.rules
    val pending: StateFlow<List<QueuedGatewayNotification>> = repository.pending
    val shared: StateFlow<List<QueuedGatewayNotification>> = repository.shared
    val stats: StateFlow<NotificationGatewayStats> = repository.stats

    private val _listenerGranted = MutableStateFlow(repository.isListenerPermissionGranted())
    val listenerGranted: StateFlow<Boolean> = _listenerGranted.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppOption>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppOption>> = _installedApps.asStateFlow()

    private val _appsLoading = MutableStateFlow(false)
    val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

    fun refreshPermissionState() {
        _listenerGranted.value = repository.isListenerPermissionGranted()
    }

    fun openListenerSettings() = repository.openListenerSettings()

    fun setEnabled(enabled: Boolean) = repository.setEnabled(enabled)

    fun resume() = repository.resume()

    fun pauseAndClearQueue() = repository.pauseAndClearQueue()

    fun clearAllHistory() = repository.clearAllHistory(disable = false)

    fun syncNow() = repository.triggerSyncNow()

    fun setAppFilterMode(mode: NotificationAppFilterMode) = repository.setAppFilterMode(mode)

    fun toggleAppRule(packageName: String) = repository.toggleAppRule(packageName)

    fun toggleCategory(category: NotificationContentCategory, enabled: Boolean) =
        repository.toggleCategory(category, enabled)

    fun setDetailLevel(level: NotificationDetailLevel) = repository.setDetailLevel(level)

    fun setTimeWindow(enabled: Boolean, startMinutes: Int? = null, endMinutes: Int? = null) =
        repository.setTimeWindow(enabled, startMinutes, endMinutes)

    fun setRetentionHours(hours: Int) = repository.setRetentionHours(hours)

    fun updateActions(transform: (PhoneActionPermissions) -> PhoneActionPermissions) =
        repository.updateActions(transform)

    fun loadInstalledAppsIfNeeded() {
        if (_installedApps.value.isNotEmpty() || _appsLoading.value) return
        _appsLoading.value = true
        viewModelScope.launch {
            try {
                _installedApps.value = repository.loadInstalledApps()
            } finally {
                _appsLoading.value = false
            }
        }
    }
}
