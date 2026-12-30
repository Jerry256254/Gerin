package cz.kuclab.hertzchat.gateway

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val GATEWAY_PREFS = "gerin_notification_gateway_prefs"
private const val KEY_RULES = "rules_json"
private const val KEY_PENDING = "pending_queue_json"
private const val KEY_SHARED = "shared_history_json"
private const val KEY_BLOCKED_COUNT = "blocked_count"
private const val KEY_LAST_SYNC_AT = "last_sync_at_ms"
private const val KEY_LAST_SYNC_ERROR = "last_sync_error"

/**
 * Keystore-encrypted local store for Notification Gateway rules, pending upload
 * queue, and the "Currently shared" transparency history.
 *
 * Notifications may contain private texts, so everything stays AES-256-GCM
 * encrypted at rest (same Keystore posture as GerinOAuthStore), bounded to the
 * 200 newest items matching the server limit, and pruned by [NotificationGatewayRules.retentionHours].
 */
@Singleton
class NotificationGatewayStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val appContext = context.applicationContext
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val prefs by lazy {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            GATEWAY_PREFS,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    private val _rules = MutableStateFlow(loadRulesLocked())
    val rules: StateFlow<NotificationGatewayRules> = _rules.asStateFlow()

    private val _pending = MutableStateFlow(loadListLocked(KEY_PENDING))
    val pending: StateFlow<List<QueuedGatewayNotification>> = _pending.asStateFlow()

    private val _shared = MutableStateFlow(loadListLocked(KEY_SHARED))
    val shared: StateFlow<List<QueuedGatewayNotification>> = _shared.asStateFlow()

    private val _stats = MutableStateFlow(loadStatsLocked(_pending.value.size, _shared.value.size))
    val stats: StateFlow<NotificationGatewayStats> = _stats.asStateFlow()

    @Synchronized
    fun updateRules(transform: (NotificationGatewayRules) -> NotificationGatewayRules): NotificationGatewayRules {
        val updated = transform(_rules.value)
        val encoded = json.encodeToString(updated)
        prefs.edit().putString(KEY_RULES, encoded).commit()
        _rules.value = updated
        pruneExpiredLocked(System.currentTimeMillis())
        return updated
    }

    @Synchronized
    fun enqueue(item: QueuedGatewayNotification, nowEpochMs: Long = System.currentTimeMillis()): Boolean {
        val currentRules = _rules.value
        val existingPending = pruneByRetention(_pending.value, currentRules.retentionHours, nowEpochMs)
        val existingShared = pruneByRetention(_shared.value, currentRules.retentionHours, nowEpochMs)
        val key = item.dedupeKey()
        if (existingPending.any { it.dedupeKey() == key } || existingShared.any { it.dedupeKey() == key }) {
            return false
        }
        val nextPending = (existingPending + item)
            .sortedByDescending { it.timestamp }
            .take(MAX_STORED_ITEMS)
        saveListLocked(KEY_PENDING, nextPending)
        _pending.value = nextPending
        if (existingShared.size != _shared.value.size) {
            saveListLocked(KEY_SHARED, existingShared)
            _shared.value = existingShared
        }
        refreshStatsLocked()
        return true
    }

    @Synchronized
    fun replacePending(items: List<QueuedGatewayNotification>) {
        val bounded = items.sortedByDescending { it.timestamp }.take(MAX_STORED_ITEMS)
        saveListLocked(KEY_PENDING, bounded)
        _pending.value = bounded
        refreshStatsLocked()
    }

    @Synchronized
    fun markBatchSynced(
        sentItems: List<QueuedGatewayNotification>,
        syncedAtEpochMs: Long = System.currentTimeMillis(),
    ) {
        val sentKeys = sentItems.mapTo(HashSet(sentItems.size)) { it.dedupeKey() }
        val retentionHours = _rules.value.retentionHours
        val remainingPending = pruneByRetention(
            _pending.value.filterNot { it.dedupeKey() in sentKeys },
            retentionHours,
            syncedAtEpochMs,
        )
        val mergedShared = buildList {
            val seen = HashSet<String>()
            sentItems.forEach { item ->
                if (seen.add(item.dedupeKey())) {
                    add(item.copy(syncedAtEpochMs = syncedAtEpochMs))
                }
            }
            _shared.value.forEach { item ->
                if (seen.add(item.dedupeKey())) {
                    add(item)
                }
            }
        }
        val nextShared = pruneByRetention(mergedShared, retentionHours, syncedAtEpochMs)
            .sortedByDescending { it.timestamp }
            .take(MAX_STORED_ITEMS)

        saveListLocked(KEY_PENDING, remainingPending)
        saveListLocked(KEY_SHARED, nextShared)
        prefs.edit()
            .putLong(KEY_LAST_SYNC_AT, syncedAtEpochMs)
            .remove(KEY_LAST_SYNC_ERROR)
            .commit()
        _pending.value = remainingPending
        _shared.value = nextShared
        refreshStatsLocked(syncing = false)
    }

    @Synchronized
    fun incrementBlocked() {
        val next = prefs.getLong(KEY_BLOCKED_COUNT, 0L) + 1L
        prefs.edit().putLong(KEY_BLOCKED_COUNT, next).commit()
        refreshStatsLocked()
    }

    @Synchronized
    fun setSyncing(syncing: Boolean) {
        refreshStatsLocked(syncing = syncing)
    }

    @Synchronized
    fun setSyncError(errorCode: String?) {
        val editor = prefs.edit()
        if (errorCode.isNullOrBlank()) {
            editor.remove(KEY_LAST_SYNC_ERROR)
        } else {
            editor.putString(KEY_LAST_SYNC_ERROR, errorCode)
        }
        editor.commit()
        refreshStatsLocked(syncing = false)
    }

    @Synchronized
    fun pruneExpired(nowEpochMs: Long = System.currentTimeMillis()) {
        pruneExpiredLocked(nowEpochMs)
    }

    @Synchronized
    fun clearQueueAndPause() {
        val pausedRules = _rules.value.copy(paused = true)
        prefs.edit()
            .putString(KEY_RULES, json.encodeToString(pausedRules))
            .remove(KEY_PENDING)
            .remove(KEY_LAST_SYNC_ERROR)
            .commit()
        _rules.value = pausedRules
        _pending.value = emptyList()
        refreshStatsLocked(syncing = false)
    }

    @Synchronized
    fun clearAllLocalData(disable: Boolean = false) {
        val nextRules = if (disable) {
            _rules.value.copy(enabled = false, paused = false)
        } else {
            _rules.value
        }
        prefs.edit()
            .putString(KEY_RULES, json.encodeToString(nextRules))
            .remove(KEY_PENDING)
            .remove(KEY_SHARED)
            .remove(KEY_BLOCKED_COUNT)
            .remove(KEY_LAST_SYNC_ERROR)
            .commit()
        _rules.value = nextRules
        _pending.value = emptyList()
        _shared.value = emptyList()
        refreshStatsLocked(syncing = false)
    }

    private fun pruneExpiredLocked(nowEpochMs: Long) {
        val retentionHours = _rules.value.retentionHours
        val nextPending = pruneByRetention(_pending.value, retentionHours, nowEpochMs)
        val nextShared = pruneByRetention(_shared.value, retentionHours, nowEpochMs)
        if (nextPending.size != _pending.value.size) {
            saveListLocked(KEY_PENDING, nextPending)
            _pending.value = nextPending
        }
        if (nextShared.size != _shared.value.size) {
            saveListLocked(KEY_SHARED, nextShared)
            _shared.value = nextShared
        }
        refreshStatsLocked()
    }

    private fun pruneByRetention(
        items: List<QueuedGatewayNotification>,
        retentionHours: Int,
        nowEpochMs: Long,
    ): List<QueuedGatewayNotification> = items.filterNot {
        NotificationGatewayRulesEngine.isExpired(it.timestamp, retentionHours, nowEpochMs)
    }

    private fun loadRulesLocked(): NotificationGatewayRules {
        val raw = runCatching { prefs.getString(KEY_RULES, null) }.getOrNull()
            ?: return NotificationGatewayRules()
        return runCatching { json.decodeFromString<NotificationGatewayRules>(raw) }
            .getOrElse { NotificationGatewayRules() }
    }

    private fun loadListLocked(key: String): List<QueuedGatewayNotification> {
        val raw = runCatching { prefs.getString(key, null) }.getOrNull() ?: return emptyList()
        return runCatching { json.decodeFromString<List<QueuedGatewayNotification>>(raw) }
            .getOrElse { emptyList() }
    }

    private fun saveListLocked(key: String, items: List<QueuedGatewayNotification>) {
        prefs.edit().putString(key, json.encodeToString(items)).commit()
    }

    private fun loadStatsLocked(pendingCount: Int, sharedCount: Int): NotificationGatewayStats {
        val lastSync = runCatching { prefs.getLong(KEY_LAST_SYNC_AT, 0L) }.getOrDefault(0L)
        return NotificationGatewayStats(
            pendingCount = pendingCount,
            sharedCount = sharedCount,
            blockedCount = runCatching { prefs.getLong(KEY_BLOCKED_COUNT, 0L) }.getOrDefault(0L),
            lastSyncAtEpochMs = lastSync.takeIf { it > 0L },
            lastSyncError = runCatching { prefs.getString(KEY_LAST_SYNC_ERROR, null) }.getOrNull(),
            syncing = false,
        )
    }

    private fun refreshStatsLocked(syncing: Boolean = _stats.value.syncing) {
        val lastSync = runCatching { prefs.getLong(KEY_LAST_SYNC_AT, 0L) }.getOrDefault(0L)
        _stats.value = NotificationGatewayStats(
            pendingCount = _pending.value.size,
            sharedCount = _shared.value.size,
            blockedCount = runCatching { prefs.getLong(KEY_BLOCKED_COUNT, 0L) }.getOrDefault(0L),
            lastSyncAtEpochMs = lastSync.takeIf { it > 0L },
            lastSyncError = runCatching { prefs.getString(KEY_LAST_SYNC_ERROR, null) }.getOrNull(),
            syncing = syncing,
        )
    }

    companion object {
        const val MAX_STORED_ITEMS = 200
    }
}
