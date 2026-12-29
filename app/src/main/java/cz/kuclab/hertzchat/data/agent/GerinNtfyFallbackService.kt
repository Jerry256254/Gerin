package cz.kuclab.hertzchat.data.agent

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import cz.kuclab.hertzchat.MainActivity
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.network.agent.AgentPushContract
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val BG_CHANNEL_ID = "gerin_background_push"
private const val BG_NOTIFICATION_ID = 4102
private const val INITIAL_BACKOFF_MS = 5_000L
private const val MAX_BACKOFF_MS = 300_000L

/**
 * Ultra-low-power nonstop foreground service for instant push wakeups without
 * Google Play Services / FCM.
 *
 * Battery & CPU discipline:
 * - Zero wake locks and zero busy-wait loops.
 * - Registers a [ConnectivityManager.NetworkCallback] and stays completely
 *   dormant (0% CPU, 0 timers) while offline.
 * - Holds a single passive blocking ntfy SSE socket on Dispatchers.IO that
 *   sleeps in kernel space until a tiny opaque wake ping arrives from heygerin.com.
 * - Syncs and posts notifications only when the app is not already in foreground.
 * - Automatically stops itself when the user disables notifications or signs out.
 */
@AndroidEntryPoint
class GerinNtfyFallbackService : Service() {

    @Inject lateinit var repository: GerinAgentRepository
    @Inject lateinit var notifier: GerinAgentNotifier

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var listenJob: Job? = null

    private val networkAvailable = MutableStateFlow(true)
    private val networkRestored = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning.set(true)
        registerNetworkMonitor()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundCompat()
        ensureListening()
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep the periodic WorkManager safety net armed even if the user
        // swipes the task card away from Recents.
        GerinAgentSyncWorker.schedule(applicationContext)
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        isRunning.set(false)
        unregisterNetworkMonitor()
        listenJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundCompat() {
        val notification = buildServiceNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                BG_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING,
            )
        } else {
            startForeground(BG_NOTIFICATION_ID, notification)
        }
    }

    private fun ensureListening() {
        if (listenJob?.isActive == true) return
        listenJob = serviceScope.launch {
            runPushLoop()
        }
    }

    private suspend fun runPushLoop() {
        var backoffMs = INITIAL_BACKOFF_MS
        var syncedSinceConnect = false
        GerinAgentSyncWorker.schedule(applicationContext)
        while (true) {
            val hasSession = runCatching { repository.hasSession() }.getOrDefault(false)
            if (!hasSession) {
                stopSelf()
                return
            }
            var state = runCatching { repository.pushUiState() }.getOrNull()
            if (state == null) {
                stopSelf()
                return
            }
            val userDisabled = runCatching { repository.isPushUserDisabled(state.linkId) }.getOrDefault(false)
            if (userDisabled || state.unifiedPushRegistered) {
                stopSelf()
                return
            }

            // Park completely dormant with 0% CPU while offline.
            if (!networkAvailable.value) {
                syncedSinceConnect = false
                networkAvailable.first { it }
            }

            // Ensure push notifications & topic are registered on heygerin.com if missing.
            if (!state.enabled || state.ntfyTopic.isNullOrBlank()) {
                val registerError = runCatching {
                    repository.registerNtfyFallback(state.linkId)
                }.exceptionOrNull()
                if (registerError != null) {
                    if (registerError is CancellationException) throw registerError
                    val forbidden = registerError is cz.kuclab.hertzchat.network.agent.AgentApiException &&
                        registerError.httpStatus in setOf(401, 403)
                    if (forbidden) {
                        // Token does not carry notify scope or link was revoked; stop spinning.
                        stopSelf()
                        return
                    }
                    waitBackoffOrNetwork(backoffMs)
                    backoffMs = (backoffMs * 2L).coerceAtMost(MAX_BACKOFF_MS)
                    continue
                }
                state = runCatching { repository.pushUiState() }.getOrNull()
                if (state == null || !state.enabled || state.ntfyTopic.isNullOrBlank()) {
                    waitBackoffOrNetwork(backoffMs)
                    backoffMs = (backoffMs * 2L).coerceAtMost(MAX_BACKOFF_MS)
                    continue
                }
            }

            val linkId = state.linkId
            val topic = state.ntfyTopic!!
            val serverUrl = state.ntfyServer.ifBlank { NtfyPing.DEFAULT_SERVER }

            try {
                // One quiet catch-up after boot or reconnect when app is backgrounded.
                if (!syncedSinceConnect && !repository.isForeground) {
                    syncAndDeliver(linkId, rawStreamData = null)
                    syncedSinceConnect = true
                }
                backoffMs = INITIAL_BACKOFF_MS
                NtfyPing.streamMessages(serverUrl, topic).collect { message ->
                    if (!repository.isForeground) {
                        runCatching { syncAndDeliver(linkId, message.data) }
                    }
                }
                // Stream closed cleanly by server; reconnect gently.
                syncedSinceConnect = false
                waitBackoffOrNetwork(INITIAL_BACKOFF_MS)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                syncedSinceConnect = false
                waitBackoffOrNetwork(backoffMs)
                backoffMs = (backoffMs * 2L).coerceAtMost(MAX_BACKOFF_MS)
            }
        }
    }

    private suspend fun syncAndDeliver(linkId: String, rawStreamData: String?) {
        val opaqueMessage = rawStreamData?.let { NtfyPing.payloadFromStreamData(it) }
        val payload = opaqueMessage?.let { AgentPushContract.parsePayload(it.toByteArray()) }
        val result = if (payload != null) {
            repository.backgroundSyncForPush(linkId, payload)
        } else {
            repository.backgroundSyncForWake(linkId)
        }
        if (result.linkId != linkId) return
        val posted = notifier.notify(result.messages)
        repository.markNotified(result.messages, posted)
        result.deletedMessages.forEach(notifier::cancel)
        val eventId = payload?.eventId
        if (result.errorEvent != null && eventId != null) {
            notifier.notifyError(linkId, eventId)
        }
        if (eventId != null) {
            repository.markPushEventHandled(linkId, eventId)
        }
    }

    private suspend fun waitBackoffOrNetwork(delayMs: Long) {
        if (!networkAvailable.value) {
            networkAvailable.first { it }
            return
        }
        withTimeoutOrNull(delayMs) {
            networkRestored.first()
        }
    }

    private fun registerNetworkMonitor() {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        networkAvailable.value = isCurrentlyOnline(cm)
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val wasOffline = !networkAvailable.value
                networkAvailable.value = true
                if (wasOffline) networkRestored.tryEmit(Unit)
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                val online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                val wasOffline = !networkAvailable.value
                networkAvailable.value = online
                if (online && wasOffline) networkRestored.tryEmit(Unit)
            }

            override fun onLost(network: Network) {
                networkAvailable.value = isCurrentlyOnline(cm)
            }
        }
        runCatching {
            cm.registerDefaultNetworkCallback(cb)
            networkCallback = cb
        }
    }

    private fun unregisterNetworkMonitor() {
        val cb = networkCallback ?: return
        networkCallback = null
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        runCatching { cm.unregisterNetworkCallback(cb) }
    }

    private fun isCurrentlyOnline(cm: ConnectivityManager): Boolean = runCatching {
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrDefault(false)

    private fun buildServiceNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            if (manager.getNotificationChannel(BG_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    BG_CHANNEL_ID,
                    getString(R.string.gerin_background_channel_name),
                    NotificationManager.IMPORTANCE_MIN,
                ).apply {
                    setShowBadge(false)
                    enableLights(false)
                    enableVibration(false)
                    setSound(null, null)
                }
                manager.createNotificationChannel(channel)
            }
        }
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            BG_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, BG_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_gerin_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.gerin_background_service_running))
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(pendingIntent)
            .build()
    }

    companion object {
        internal val isRunning = AtomicBoolean(false)
    }
}

/** Restores background push listening automatically after device reboot or app update. */
class GerinBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        GerinAgentSyncWorker.schedule(context)
        GerinNtfyFallbackControl.kick(context)
    }
}

internal object GerinNtfyFallbackControl {
    fun kick(context: Context) {
        val appContext = context.applicationContext
        if (GerinNtfyFallbackService.isRunning.get()) return
        val intent = Intent(appContext, GerinNtfyFallbackService::class.java)
        try {
            ContextCompat.startForegroundService(appContext, intent)
        } catch (_: Throwable) {
            // Android 12+ background start restrictions may disallow starting a
            // foreground service from an unexempted background transition.
            // Ensure the WorkManager safety net stays scheduled.
            GerinAgentSyncWorker.schedule(appContext)
        }
    }

    fun stop(context: Context) {
        val appContext = context.applicationContext
        if (!GerinNtfyFallbackService.isRunning.get()) return
        runCatching {
            appContext.stopService(Intent(appContext, GerinNtfyFallbackService::class.java))
        }
    }
}

@Singleton
class GerinNtfyFallbackStarter @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun start() = GerinNtfyFallbackControl.kick(context)
    fun stop() = GerinNtfyFallbackControl.stop(context)
    fun sync(state: AgentPushUiState?) {
        if (state != null && state.enabled && !state.unifiedPushRegistered) {
            start()
        } else {
            stop()
        }
    }
}
