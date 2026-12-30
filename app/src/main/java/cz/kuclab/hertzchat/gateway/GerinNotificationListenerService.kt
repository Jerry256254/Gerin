package cz.kuclab.hertzchat.gateway

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android [NotificationListenerService] feeding Gerin's on-device Notification
 * Gateway. When the gateway is disabled or paused, incoming events return
 * immediately without reading notification content or touching disk/network.
 */
@AndroidEntryPoint
class GerinNotificationListenerService : NotificationListenerService() {

    @Inject lateinit var repository: NotificationGatewayRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notificationSbn = sbn ?: return
        if (!repository.rules.value.isCapturing) return

        val pkg = notificationSbn.packageName?.trim().orEmpty()
        if (pkg.isEmpty() || pkg == packageName) return

        val notif = notificationSbn.notification ?: return
        val flags = notif.flags
        val isOngoing = (flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            (flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
        val isGroupSummary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0
        if (isOngoing || isGroupSummary) return

        val extras = notif.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?.ifBlank { extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString().orEmpty() }
            .orEmpty()
        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val baseText = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val text = when {
            bigText.isNotBlank() -> bigText
            baseText.isNotBlank() -> baseText
            subText.isNotBlank() -> subText
            else -> notif.tickerText?.toString().orEmpty()
        }

        val stableId = notificationSbn.key?.takeIf { it.isNotBlank() }
            ?: "$pkg:${notificationSbn.id}:${notificationSbn.tag.orEmpty()}"
        val postTime = notificationSbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        val androidCategory = notif.category

        serviceScope.launch {
            val appName = resolveAppLabel(pkg)
            repository.onNotificationCaptured(
                RawCapturedNotification(
                    id = stableId,
                    packageName = pkg,
                    appName = appName,
                    title = title,
                    text = text,
                    timestamp = postTime,
                    androidCategory = androidCategory,
                    isOngoing = isOngoing,
                    isGroupSummary = isGroupSummary,
                ),
            )
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun resolveAppLabel(packageName: String): String = runCatching {
        val info = packageManager.getApplicationInfo(packageName, 0)
        packageManager.getApplicationLabel(info).toString().ifBlank { packageName }
    }.getOrDefault(packageName)

    companion object {
        fun isPermissionGranted(context: Context): Boolean {
            val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
            if (context.packageName in enabledPackages) return true
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ).orEmpty()
            val expected = ComponentName(context, GerinNotificationListenerService::class.java)
                .flattenToString()
            return flat.split(':').any { it.equals(expected, ignoreCase = true) }
        }

        fun openListenerSettings(context: Context) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }
}
