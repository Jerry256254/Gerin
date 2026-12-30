package cz.kuclab.hertzchat.gateway

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import cz.kuclab.hertzchat.data.agent.GerinAgentRepository
import cz.kuclab.hertzchat.network.agent.AgentApiException
import cz.kuclab.hertzchat.network.agent.AgentContractException
import cz.kuclab.hertzchat.network.agent.gateway.GerinNotificationGatewayApi
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class GatewaySyncOutcome {
    DONE,
    RETRY,
    PERMANENT_FAILURE,
}

/**
 * Coordinates Notification Gateway rules, local encrypted queue, on-device
 * filtering/redaction, and WorkManager batch uploads to Gerin.
 */
@Singleton
class NotificationGatewayRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: NotificationGatewayStore,
    private val agentRepository: GerinAgentRepository,
    private val api: GerinNotificationGatewayApi,
) {
    private val syncMutex = Mutex()

    val rules: StateFlow<NotificationGatewayRules> = store.rules
    val pending: StateFlow<List<QueuedGatewayNotification>> = store.pending
    val shared: StateFlow<List<QueuedGatewayNotification>> = store.shared
    val stats: StateFlow<NotificationGatewayStats> = store.stats

    fun isListenerPermissionGranted(): Boolean =
        GerinNotificationListenerService.isPermissionGranted(context)

    fun openListenerSettings() {
        GerinNotificationListenerService.openListenerSettings(context)
    }

    fun setEnabled(enabled: Boolean) {
        val updated = store.updateRules { current ->
            current.copy(
                enabled = enabled,
                paused = if (enabled) false else current.paused,
            )
        }
        if (!updated.isCapturing) {
            NotificationGatewaySyncWorker.cancel(context)
        } else if (store.pending.value.isNotEmpty()) {
            NotificationGatewaySyncWorker.scheduleImmediate(context)
        }
    }

    fun resume() {
        val updated = store.updateRules { it.copy(paused = false) }
        if (updated.isCapturing && store.pending.value.isNotEmpty()) {
            NotificationGatewaySyncWorker.scheduleImmediate(context)
        }
    }

    /**
     * One-tap kill switch: pauses capture/sync immediately, cancels any queued
     * WorkManager upload, and wipes the pending local queue.
     */
    fun pauseAndClearQueue() {
        NotificationGatewaySyncWorker.cancel(context)
        store.clearQueueAndPause()
    }

    fun clearAllHistory(disable: Boolean = false) {
        NotificationGatewaySyncWorker.cancel(context)
        store.clearAllLocalData(disable = disable)
    }

    fun setAppFilterMode(mode: NotificationAppFilterMode) {
        store.updateRules { it.copy(appFilterMode = mode) }
    }

    fun toggleAppRule(packageName: String) {
        val pkg = packageName.trim()
        if (pkg.isEmpty() || pkg == context.packageName) return
        store.updateRules { current ->
            when (current.appFilterMode) {
                NotificationAppFilterMode.ALLOW_ALL_EXCEPT_DENIED -> {
                    val nextDenied = if (pkg in current.deniedPackages) {
                        current.deniedPackages - pkg
                    } else {
                        current.deniedPackages + pkg
                    }
                    current.copy(deniedPackages = nextDenied)
                }
                NotificationAppFilterMode.ALLOW_ONLY_SELECTED -> {
                    val nextAllowed = if (pkg in current.allowedPackages) {
                        current.allowedPackages - pkg
                    } else {
                        current.allowedPackages + pkg
                    }
                    current.copy(
                        allowedPackages = nextAllowed,
                        deniedPackages = current.deniedPackages - pkg,
                    )
                }
            }
        }
    }

    fun toggleCategory(category: NotificationContentCategory, enabled: Boolean) {
        store.updateRules { current ->
            val next = if (enabled) {
                current.enabledCategories + category
            } else {
                current.enabledCategories - category
            }
            current.copy(enabledCategories = next)
        }
    }

    fun setDetailLevel(level: NotificationDetailLevel) {
        store.updateRules { it.copy(detailLevel = level) }
    }

    fun setTimeWindow(enabled: Boolean, startMinutes: Int? = null, endMinutes: Int? = null) {
        store.updateRules { current ->
            current.copy(
                timeWindowEnabled = enabled,
                windowStartMinutes = (startMinutes ?: current.windowStartMinutes).coerceIn(0, 23 * 60 + 59),
                windowEndMinutes = (endMinutes ?: current.windowEndMinutes).coerceIn(0, 23 * 60 + 59),
            )
        }
    }

    fun setRetentionHours(hours: Int) {
        val valid = if (hours in NotificationGatewayRules.RETENTION_HOUR_OPTIONS) {
            hours
        } else {
            NotificationGatewayRules.DEFAULT_RETENTION_HOURS
        }
        store.updateRules { it.copy(retentionHours = valid) }
    }

    fun updateActions(transform: (PhoneActionPermissions) -> PhoneActionPermissions) {
        store.updateRules { current -> current.copy(actions = transform(current.actions)) }
    }

    fun onNotificationCaptured(raw: RawCapturedNotification) {
        val currentRules = store.rules.value
        val evaluation = NotificationGatewayRulesEngine.evaluate(
            raw = raw,
            rules = currentRules,
            ownPackageName = context.packageName,
        )
        when (evaluation) {
            is NotificationEvaluation.Blocked -> {
                if (currentRules.enabled &&
                    evaluation.reason != NotificationDropReason.SELF_PACKAGE &&
                    evaluation.reason != NotificationDropReason.ONGOING_OR_SUMMARY &&
                    evaluation.reason != NotificationDropReason.EMPTY_CONTENT
                ) {
                    store.incrementBlocked()
                }
            }
            is NotificationEvaluation.Allowed -> {
                val added = store.enqueue(evaluation.notification)
                if (added) {
                    NotificationGatewaySyncWorker.scheduleSoon(context)
                }
            }
        }
    }

    fun triggerSyncNow() {
        if (!store.rules.value.isCapturing) return
        NotificationGatewaySyncWorker.scheduleImmediate(context)
    }

    suspend fun syncPendingNow(): GatewaySyncOutcome = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            store.pruneExpired(now)
            val currentRules = store.rules.value
            if (!currentRules.isCapturing) {
                return@withContext GatewaySyncOutcome.DONE
            }

            // Re-enforce current rules on every pending notification before upload
            // so tightening privacy settings while offline never leaks older items.
            val rawPending = store.pending.value
            if (rawPending.isEmpty()) return@withContext GatewaySyncOutcome.DONE

            val allowedForUpload = rawPending.mapNotNull { item ->
                NotificationGatewayRulesEngine.revalidateForUpload(
                    item = item,
                    rules = currentRules,
                    ownPackageName = context.packageName,
                    nowEpochMs = now,
                )
            }
            if (allowedForUpload.size != rawPending.size) {
                store.replacePending(allowedForUpload)
            }
            if (allowedForUpload.isEmpty()) return@withContext GatewaySyncOutcome.DONE

            val hasSession = runCatching { agentRepository.hasSession() }.getOrDefault(false)
            if (!hasSession) return@withContext GatewaySyncOutcome.DONE

            store.setSyncing(true)
            try {
                // Upload oldest-first in batches of at most 50.
                val ordered = allowedForUpload.sortedBy { it.timestamp }
                for (batch in ordered.chunked(GerinNotificationGatewayApi.MAX_BATCH_SIZE)) {
                    if (!store.rules.value.isCapturing) {
                        store.setSyncing(false)
                        return@withContext GatewaySyncOutcome.DONE
                    }
                    val payloads = batch.map(GerinNotificationGatewayApi::toPayload)
                    agentRepository.withFreshAgentSession { session ->
                        if (GerinNotificationGatewayApi.SCOPE_WRITE !in session.scopes) {
                            throw AgentContractException("Missing gerin.agent.write scope")
                        }
                        api.postNotifications(session.accessToken, payloads)
                    }
                    store.markBatchSynced(batch, System.currentTimeMillis())
                }
                GatewaySyncOutcome.DONE
            } catch (error: CancellationException) {
                store.setSyncing(false)
                throw error
            } catch (error: AgentApiException) {
                store.setSyncError(error.code)
                val unrecoverable = error.httpStatus == 400 ||
                    error.httpStatus == 401 ||
                    error.httpStatus == 403 ||
                    error.code in setOf("E_LINK_REVOKED", "invalid_grant", "E_FORBIDDEN_SCOPE")
                if (unrecoverable) GatewaySyncOutcome.PERMANENT_FAILURE else GatewaySyncOutcome.RETRY
            } catch (error: AgentContractException) {
                store.setSyncError("E_CONTRACT")
                GatewaySyncOutcome.PERMANENT_FAILURE
            } catch (error: IOException) {
                store.setSyncError("E_NETWORK")
                GatewaySyncOutcome.RETRY
            } catch (error: Throwable) {
                store.setSyncError("E_SYNC_FAILED")
                GatewaySyncOutcome.RETRY
            }
        }
    }

    suspend fun loadInstalledApps(): List<InstalledAppOption> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching {
            pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
        }.getOrElse { emptyList() }

        val byPackage = LinkedHashMap<String, InstalledAppOption>()
        for (info in resolved) {
            val pkg = info.activityInfo?.packageName?.trim().orEmpty()
            if (pkg.isEmpty() || pkg == context.packageName || pkg in byPackage) continue
            val label = runCatching { info.loadLabel(pm).toString().trim() }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: pkg
            byPackage[pkg] = InstalledAppOption(
                packageName = pkg,
                label = label,
                suggestedCategory = NotificationGatewayRulesEngine.classifyPackage(pkg),
            )
        }
        // Also ensure any package already referenced in user rules appears in the picker.
        val currentRules = store.rules.value
        (currentRules.allowedPackages + currentRules.deniedPackages).forEach { pkg ->
            if (pkg !in byPackage && pkg != context.packageName) {
                val label = runCatching {
                    val appInfo = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(appInfo).toString().trim().ifBlank { pkg }
                }.getOrDefault(pkg)
                byPackage[pkg] = InstalledAppOption(
                    packageName = pkg,
                    label = label,
                    suggestedCategory = NotificationGatewayRulesEngine.classifyPackage(pkg),
                )
            }
        }
        byPackage.values.sortedWith(
            compareBy<InstalledAppOption> { it.label.lowercase(Locale.getDefault()) }
                .thenBy { it.packageName },
        )
    }
}
