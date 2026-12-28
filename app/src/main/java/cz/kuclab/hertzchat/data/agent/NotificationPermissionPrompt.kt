package cz.kuclab.hertzchat.data.agent

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/** Decides when Gerin must ask for notification permission. */
object NotificationPermissionPrompt {
    private const val PREFS = "gerin_notification_permission"
    private const val KEY_ASKED = "asked"
    private const val KEY_PENDING = "pending"

    fun needsRuntimePermission(sdk: Int = Build.VERSION.SDK_INT): Boolean =
        sdk >= Build.VERSION_CODES.TIRAMISU

    fun isGranted(context: Context): Boolean {
        if (!needsRuntimePermission()) return true
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun markPending(context: Context) {
        if (isGranted(context)) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PENDING, true)
            .apply()
    }

    fun consumePending(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val pending = prefs.getBoolean(KEY_PENDING, false)
        if (pending) prefs.edit().putBoolean(KEY_PENDING, false).apply()
        return pending
    }

    fun request(activity: Activity, openSettingsWhenBlocked: Boolean, launch: () -> Unit) {
        if (isGranted(activity)) return
        val prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val asked = prefs.getBoolean(KEY_ASKED, false)
        val canAskAgain = !asked ||
            ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
        if (canAskAgain) {
            prefs.edit().putBoolean(KEY_ASKED, true).apply()
            launch()
            return
        }
        if (!openSettingsWhenBlocked) return
        activity.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName)
                data = Uri.parse("package:${activity.packageName}")
            },
        )
    }
}
