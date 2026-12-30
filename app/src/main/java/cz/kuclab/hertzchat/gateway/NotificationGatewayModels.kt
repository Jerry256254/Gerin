package cz.kuclab.hertzchat.gateway

import kotlinx.serialization.Serializable

enum class NotificationAppFilterMode {
    ALLOW_ALL_EXCEPT_DENIED,
    ALLOW_ONLY_SELECTED,
}

enum class NotificationDetailLevel {
    FULL_TEXT,
    METADATA_ONLY,
}

enum class NotificationContentCategory {
    MESSAGES,
    CALLS,
    DELIVERY,
    VERIFICATION_CODES,
    BANKING,
    SOCIAL,
    OTHER,
}

/**
 * Device-side capabilities Gerin may perform on the phone.
 * Every capability is individually opt-in and defaults to OFF (fail-closed).
 */
@Serializable
data class PhoneActionPermissions(
    val allowReplyOrSms: Boolean = false,
    val allowDismissNotification: Boolean = false,
    val allowCalls: Boolean = false,
    val allowContacts: Boolean = false,
    val allowClipboard: Boolean = false,
) {
    fun enabledCount(): Int = listOf(
        allowReplyOrSms,
        allowDismissNotification,
        allowCalls,
        allowContacts,
        allowClipboard,
    ).count { it }

    fun anyEnabled(): Boolean = enabledCount() > 0
}

@Serializable
data class NotificationGatewayRules(
    val enabled: Boolean = false,
    val paused: Boolean = false,
    val appFilterMode: NotificationAppFilterMode = NotificationAppFilterMode.ALLOW_ALL_EXCEPT_DENIED,
    val allowedPackages: Set<String> = emptySet(),
    val deniedPackages: Set<String> = emptySet(),
    val enabledCategories: Set<NotificationContentCategory> = DEFAULT_ENABLED_CATEGORIES,
    val detailLevel: NotificationDetailLevel = NotificationDetailLevel.FULL_TEXT,
    val timeWindowEnabled: Boolean = false,
    val windowStartMinutes: Int = DEFAULT_WINDOW_START_MINUTES,
    val windowEndMinutes: Int = DEFAULT_WINDOW_END_MINUTES,
    val retentionHours: Int = DEFAULT_RETENTION_HOURS,
    val actions: PhoneActionPermissions = PhoneActionPermissions(),
) {
    val isCapturing: Boolean
        get() = enabled && !paused

    companion object {
        const val DEFAULT_WINDOW_START_MINUTES = 8 * 60 // 08:00
        const val DEFAULT_WINDOW_END_MINUTES = 22 * 60 // 22:00
        const val DEFAULT_RETENTION_HOURS = 24
        val RETENTION_HOUR_OPTIONS = listOf(1, 6, 24, 72, 168)

        /** Sensitive categories (OTP verification codes & banking) are OFF by default. */
        val DEFAULT_ENABLED_CATEGORIES: Set<NotificationContentCategory> = linkedSetOf(
            NotificationContentCategory.MESSAGES,
            NotificationContentCategory.CALLS,
            NotificationContentCategory.DELIVERY,
            NotificationContentCategory.SOCIAL,
            NotificationContentCategory.OTHER,
        )
    }
}

@Serializable
data class QueuedGatewayNotification(
    val id: String,
    val app: String,
    val title: String,
    val text: String,
    val timestamp: Long,
    val packageName: String,
    val category: NotificationContentCategory = NotificationContentCategory.OTHER,
    val detailLevel: NotificationDetailLevel = NotificationDetailLevel.FULL_TEXT,
    val queuedAtEpochMs: Long = timestamp,
    val syncedAtEpochMs: Long? = null,
) {
    fun dedupeKey(): String = "$id|$timestamp"
}

data class RawCapturedNotification(
    val id: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val timestamp: Long,
    val androidCategory: String? = null,
    val isOngoing: Boolean = false,
    val isGroupSummary: Boolean = false,
)

enum class NotificationDropReason {
    DISABLED,
    PAUSED,
    SELF_PACKAGE,
    ONGOING_OR_SUMMARY,
    EMPTY_CONTENT,
    OUTSIDE_TIME_WINDOW,
    APP_BLOCKED,
    CATEGORY_BLOCKED,
    EXPIRED,
}

sealed interface NotificationEvaluation {
    data class Allowed(val notification: QueuedGatewayNotification) : NotificationEvaluation
    data class Blocked(
        val reason: NotificationDropReason,
        val category: NotificationContentCategory,
    ) : NotificationEvaluation
}

data class NotificationGatewayStats(
    val pendingCount: Int = 0,
    val sharedCount: Int = 0,
    val blockedCount: Long = 0L,
    val lastSyncAtEpochMs: Long? = null,
    val lastSyncError: String? = null,
    val syncing: Boolean = false,
)

data class InstalledAppOption(
    val packageName: String,
    val label: String,
    val suggestedCategory: NotificationContentCategory,
)
