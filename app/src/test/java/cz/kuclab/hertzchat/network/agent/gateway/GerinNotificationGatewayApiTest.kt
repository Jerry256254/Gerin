package cz.kuclab.hertzchat.network.agent.gateway

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GerinNotificationGatewayApiTest {

    private data class Captured(
        val method: String,
        val path: String,
        val authorization: String?,
        val body: String,
    )

    private fun api(
        status: Int = 200,
        body: String = """{"accepted":2,"stored":2}""",
        onRequest: (Captured) -> Unit = {},
    ): GerinNotificationGatewayApi {
        val interceptor = Interceptor { chain ->
            val request = chain.request()
            val buffer = okio.Buffer()
            request.body?.writeTo(buffer)
            onRequest(
                Captured(
                    method = request.method,
                    path = request.url.encodedPath,
                    authorization = request.header("Authorization"),
                    body = buffer.readUtf8(),
                ),
            )
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(status)
                .message("unit-test")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }
        return GerinNotificationGatewayApi(
            "https://unit.test/app/api/agent/channel/v1",
            OkHttpClient.Builder().addInterceptor(interceptor).build(),
        )
    }

    @Test
    fun `postNotifications sends exact JSON contract with bearer token`() = runBlocking {
        lateinit var captured: Captured
        val client = api { captured = it }
        val result = client.postNotifications(
            accessToken = "channel-token",
            notifications = listOf(
                GatewayNotificationPayload(
                    id = "0|com.whatsapp|1|null|1000",
                    app = "WhatsApp",
                    title = "Honza",
                    text = "Dorazím v 18:00",
                    timestamp = 1767114800000L,
                    packageName = "com.whatsapp",
                ),
                GatewayNotificationPayload(
                    id = "0|cz.zasilkovna.app|2|null|1000",
                    app = "Zásilkovna",
                    title = "",
                    text = "",
                    timestamp = 1767114900000L,
                    packageName = "cz.zasilkovna.app",
                ),
            ),
        )
        assertEquals("POST", captured.method)
        assertEquals("/app/api/agent/channel/v1/notifications", captured.path)
        assertEquals("Bearer channel-token", captured.authorization)
        assertTrue(captured.body.contains("\"notifications\":["))
        assertTrue(captured.body.contains("\"id\":\"0|com.whatsapp|1|null|1000\""))
        assertTrue(captured.body.contains("\"app\":\"WhatsApp\""))
        assertTrue(captured.body.contains("\"title\":\"Honza\""))
        assertTrue(captured.body.contains("\"text\":\"Dorazím v 18:00\""))
        assertTrue(captured.body.contains("\"timestamp\":1767114800000"))
        assertTrue(captured.body.contains("\"packageName\":\"com.whatsapp\""))
        assertEquals(2, result.accepted)
        assertEquals(2, result.stored)
    }

    @Test
    fun `batch limits reject empty and over-50 payloads before hitting transport`() = runBlocking {
        var calls = 0
        val client = api { calls += 1 }
        try {
            client.postNotifications("token", emptyList())
            throw AssertionError("accepted empty batch")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
        val overLimit = List(51) { i ->
            GatewayNotificationPayload(
                id = "id-$i",
                app = "App",
                title = "T",
                text = "Body",
                timestamp = 1767114800000L + i,
                packageName = "com.example.app",
            )
        }
        try {
            client.postNotifications("token", overLimit)
            throw AssertionError("accepted >50 batch")
        } catch (expected: IllegalArgumentException) {
            // expected
        }
        assertEquals(0, calls)
    }
}
