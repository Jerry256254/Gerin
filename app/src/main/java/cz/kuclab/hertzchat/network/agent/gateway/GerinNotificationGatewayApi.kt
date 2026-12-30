package cz.kuclab.hertzchat.network.agent.gateway

import cz.kuclab.hertzchat.gateway.QueuedGatewayNotification
import cz.kuclab.hertzchat.network.agent.GerinAgentContract
import cz.kuclab.hertzchat.network.agent.features.defaultFeatureHttpClient
import cz.kuclab.hertzchat.network.agent.features.executeFeatureJson
import cz.kuclab.hertzchat.network.agent.features.jsonRequestBody
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

data class GatewayNotificationPayload(
    val id: String,
    val app: String,
    val title: String,
    val text: String,
    val timestamp: Long,
    val packageName: String,
)

data class NotificationGatewayUploadResult(
    val accepted: Int,
    val stored: Int? = null,
)

/**
 * Channel v1 client for the Phone Notification Gateway endpoint:
 * `POST https://heygerin.com/app/api/agent/channel/v1/notifications`
 *
 * Uses the existing paired Bearer access token with scope `gerin.agent.write`.
 * Max 50 notifications per batch; the server retains the newest 200 and
 * deduplicates on `id + timestamp`.
 */
@Singleton
class GerinNotificationGatewayApi internal constructor(
    baseUrl: String,
    private val client: OkHttpClient,
) {
    private val baseUrl = baseUrl.trimEnd('/')

    @Inject constructor() : this(
        GerinAgentContract.BASE_URL + GerinAgentContract.CHANNEL_BASE_PATH,
        defaultFeatureHttpClient(),
    )

    init {
        require(this.baseUrl.startsWith("https://")) { "Notification gateway API requires HTTPS" }
    }

    suspend fun postNotifications(
        accessToken: String,
        notifications: List<GatewayNotificationPayload>,
    ): NotificationGatewayUploadResult {
        require(notifications.isNotEmpty()) { "Notification batch must not be empty" }
        require(notifications.size <= MAX_BATCH_SIZE) {
            "Notification batch exceeds maximum size of $MAX_BATCH_SIZE"
        }
        val body = buildRequestBody(notifications)
        val request = Request.Builder()
            .url("$baseUrl$NOTIFICATIONS_PATH")
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json")
            .post(body.jsonRequestBody())
            .build()
        val response = executeFeatureJson(client, request, allowEmpty = true)
        return parseUploadResponse(response.body, fallbackAccepted = notifications.size)
    }

    companion object {
        const val NOTIFICATIONS_PATH = "/notifications"
        const val MAX_BATCH_SIZE = 50
        const val SCOPE_WRITE = "gerin.agent.write"

        private val parser = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        fun toPayload(item: QueuedGatewayNotification): GatewayNotificationPayload =
            GatewayNotificationPayload(
                id = item.id,
                app = item.app,
                title = item.title,
                text = item.text,
                timestamp = item.timestamp,
                packageName = item.packageName,
            )

        fun buildRequestBody(notifications: List<GatewayNotificationPayload>): String {
            val array = JsonArray(
                notifications.map { item ->
                    JsonObject(
                        mapOf(
                            "id" to JsonPrimitive(item.id),
                            "app" to JsonPrimitive(item.app),
                            "title" to JsonPrimitive(item.title),
                            "text" to JsonPrimitive(item.text),
                            "timestamp" to JsonPrimitive(item.timestamp),
                            "packageName" to JsonPrimitive(item.packageName),
                        ),
                    )
                },
            )
            return JsonObject(mapOf("notifications" to array)).toString()
        }

        fun parseUploadResponse(body: String, fallbackAccepted: Int): NotificationGatewayUploadResult {
            if (body.isBlank()) return NotificationGatewayUploadResult(accepted = fallbackAccepted)
            val obj = runCatching { parser.parseToJsonElement(body) as? JsonObject }.getOrNull()
                ?: return NotificationGatewayUploadResult(accepted = fallbackAccepted)
            val accepted = (obj["accepted"] as? JsonPrimitive)?.intOrNull
                ?: (obj["added"] as? JsonPrimitive)?.intOrNull
                ?: (obj["received"] as? JsonPrimitive)?.intOrNull
                ?: fallbackAccepted
            val stored = (obj["stored"] as? JsonPrimitive)?.intOrNull
                ?: (obj["total"] as? JsonPrimitive)?.intOrNull
                ?: (obj["count"] as? JsonPrimitive)?.intOrNull
            return NotificationGatewayUploadResult(accepted = accepted, stored = stored)
        }
    }
}
