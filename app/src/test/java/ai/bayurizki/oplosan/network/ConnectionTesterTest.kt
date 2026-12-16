package ai.bayurizki.oplosan.network

import ai.bayurizki.oplosan.data.ProviderGroup
import ai.bayurizki.oplosan.data.ProviderSlot
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionTesterTest {

    private fun slot(
        baseUrl: String,
        apiKey: String = "secret-key",
        builtIn: Boolean = false,
        model: String = "test-model"
    ) = ProviderSlot(
        id = "custom_test",
        label = "Test Provider",
        baseUrl = baseUrl,
        apiKey = apiKey,
        model = model,
        enabled = true,
        builtIn = builtIn,
        group = ProviderGroup.CUSTOM
    )

    private fun jsonResponse(code: Int = 200, body: String, headers: Map<String, String> = emptyMap()): MockResponse =
        MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body).apply {
            headers.forEach { (k, v) -> setHeader(k, v) }
        }

    @Test
    fun `models endpoint 200 returns success and sends bearer token`() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(jsonResponse(body = """{"object":"list","data":[{"id":"test-model"}]}"""))
            server.start()
            val tester = ConnectionTester()
            val result = tester.test(slot(server.url("/v1/chat/completions").toString().trimEnd('/')))

            assertTrue(result.success)
            assertNull(result.retryAfterSeconds)
            assertFalse(result.usedChatFallback)
            val request = server.takeRequest()
            assertEquals("GET", request.method)
            assertEquals("/v1/models", request.path)
            assertEquals("Bearer secret-key", request.getHeader("Authorization"))
            assertEquals(1, server.requestCount)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `models endpoint 401 is a failed result and does not call chat completions`() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(jsonResponse(401, """{"error":{"message":"Invalid API key"}}"""))
            server.start()
            val result = ConnectionTester().test(slot(server.url("/v1").toString().trimEnd('/')))

            assertFalse(result.success)
            assertEquals(401, result.httpCode)
            assertTrue(result.message.contains("401"))
            assertFalse(result.usedChatFallback)
            assertEquals(1, server.requestCount)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `models endpoint 429 keeps retry-after seconds for cooldown`() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(
                jsonResponse(
                    429,
                    """{"error":{"message":"Rate limit"}}""",
                    mapOf("Retry-After" to "45")
                )
            )
            server.start()
            val result = ConnectionTester().test(slot(server.url("/v1").toString().trimEnd('/')))

            assertFalse(result.success)
            assertEquals(429, result.httpCode)
            assertEquals(45L, result.retryAfterSeconds)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `models endpoint 500 fails without falling back to chat`() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(jsonResponse(500, """{"error":{"message":"Upstream down"}}"""))
            server.start()
            val result = ConnectionTester().test(slot(server.url("/v1").toString().trimEnd('/')))

            assertFalse(result.success)
            assertEquals(500, result.httpCode)
            assertFalse(result.usedChatFallback)
            assertEquals(1, server.requestCount)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `404 models falls back to minimal non-streaming chat completion`() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(MockResponse().setResponseCode(404).setBody("not found"))
            server.enqueue(
                jsonResponse(
                    200,
                    """{"choices":[{"message":{"role":"assistant","content":"pong"},"finish_reason":"stop"}]}"""
                )
            )
            server.start()
            val result = ConnectionTester().test(slot(server.url("/v1").toString().trimEnd('/'), model = "custom-model"))

            assertTrue(result.success)
            assertTrue(result.usedChatFallback)
            val modelsRequest = server.takeRequest()
            assertEquals("/v1/models", modelsRequest.path)
            val chatRequest = server.takeRequest()
            assertEquals("POST", chatRequest.method)
            assertEquals("/v1/chat/completions", chatRequest.path)
            val body = chatRequest.body.readUtf8()
            assertTrue(body.contains("\"stream\":false"))
            assertTrue(body.contains("\"model\":\"custom-model\""))
            assertTrue(body.contains("\"max_tokens\":8"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `fallback chat failure returns its HTTP status`() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(MockResponse().setResponseCode(404).setBody("not found"))
            server.enqueue(jsonResponse(401, """{"error":{"message":"Bad key"}}"""))
            server.start()
            val result = ConnectionTester().test(slot(server.url("/v1").toString().trimEnd('/')))

            assertFalse(result.success)
            assertTrue(result.usedChatFallback)
            assertEquals(401, result.httpCode)
            assertEquals(2, server.requestCount)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `non-JSON 200 response is not accepted as verified`() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(MockResponse().setResponseCode(200).setBody("<html>Just a moment...</html>"))
            server.start()
            val result = ConnectionTester().test(slot(server.url("/v1").toString().trimEnd('/')))

            assertFalse(result.success)
            assertEquals(200, result.httpCode)
            assertTrue(result.message.contains("bukan JSON"))
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `network failure returns failed result without HTTP code`() = runBlocking {
        val server = MockWebServer()
        server.start()
        val baseUrl = server.url("/v1").toString().trimEnd('/')
        server.shutdown()

        val result = ConnectionTester().test(slot(baseUrl))
        assertFalse(result.success)
        assertNull(result.httpCode)
        assertNotNull(result.message)
        assertTrue(result.message.contains("Uji koneksi gagal") || result.message.contains("terhubung"))
    }

    @Test
    fun `built-in slot without API key fails immediately`() = runBlocking {
        val result = ConnectionTester().test(
            slot("https://example.invalid/v1", apiKey = "   ", builtIn = true)
        )
        assertFalse(result.success)
        assertNull(result.httpCode)
        assertTrue(result.message.contains("belum diisi"))
    }

    @Test
    fun `models endpoint derivation handles trailing slashes and chat path`() {
        assertEquals("https://api.example.com/v1/models", ConnectionTester.modelsEndpointFor("https://api.example.com/v1"))
        assertEquals("https://api.example.com/v1/models", ConnectionTester.modelsEndpointFor("https://api.example.com/v1/"))
        assertEquals(
            "https://api.example.com/v1/models",
            ConnectionTester.modelsEndpointFor("https://api.example.com/v1/chat/completions")
        )
        assertEquals("https://api.example.com/v1/models", ConnectionTester.modelsEndpointFor("https://api.example.com/v1/models"))
        assertEquals("http://127.0.0.1:8080/models", ConnectionTester.modelsEndpointFor("http://127.0.0.1:8080"))
    }
}
