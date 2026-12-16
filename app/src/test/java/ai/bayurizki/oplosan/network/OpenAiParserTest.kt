package ai.bayurizki.oplosan.network

import ai.bayurizki.oplosan.data.ProviderSlot
import ai.bayurizki.oplosan.data.ProviderGroup
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenAiParserTest {

    @Test
    fun `parses SSE delta content and finish reason`() {
        val payload = """{"choices":[{"index":0,"delta":{"content":"Halo "},"finish_reason":null}]}"""
        val parsed = OpenAiParser.parseChunk(payload)
        assertEquals("Halo ", parsed.content)
        assertNull(parsed.finishReason)
        assertNull(parsed.failure)

        val finish = """{"choices":[{"index":0,"delta":{},"finish_reason":"stop"}]}"""
        val done = OpenAiParser.parseChunk(finish)
        assertEquals("", done.content)
        assertEquals("stop", done.finishReason)
    }

    @Test
    fun `parses non-streaming message content`() {
        val payload = """{"choices":[{"message":{"role":"assistant","content":"Jawaban lengkap"},"finish_reason":"stop"}]}"""
        val parsed = OpenAiParser.parseChunk(payload)
        assertEquals("Jawaban lengkap", parsed.content)
        assertEquals("stop", parsed.finishReason)
    }

    @Test
    fun `parses streamed array content parts`() {
        val payload = """{"choices":[{"delta":{"content":[{"type":"text","text":"Satu "},{"type":"text","text":"dua"}]}}]}"""
        assertEquals("Satu dua", OpenAiParser.parseChunk(payload).content)
    }

    @Test
    fun `parses error envelope with HTTP code`() {
        val payload = """{"error":{"message":"Rate limit","code":429}}"""
        val parsed = OpenAiParser.parseChunk(payload)
        val failure = parsed.failure
        assertNotNull(failure)
        assertEquals(429, failure!!.httpCode)
        assertTrue(failure.retryable)
        assertTrue(failure.message.contains("429"))
    }

    @Test
    fun `retryable statuses follow waterfall policy`() {
        listOf(401, 402, 403, 408, 409, 429, 500, 502, 503, 504).forEach {
            assertTrue("HTTP $it should fail over", OpenAiParser.isRetryableHttp(it))
        }
        listOf(400, 404, 405, 410, 422).forEach {
            assertFalse("HTTP $it should not fail over", OpenAiParser.isRetryableHttp(it))
        }
    }

    @Test
    fun `http failure builds friendly message and honors Retry-After`() {
        val failure = OpenAiParser.failureForHttp(
            code = 429,
            body = """{"error":{"message":"Resource exhausted"}}""",
            retryAfterHeader = "45"
        )
        assertEquals(429, failure.httpCode)
        assertTrue(failure.retryable)
        assertEquals(45L, failure.retryAfterSeconds)
        assertEquals("Batas permintaan tercapai (HTTP 429)", failure.message)

        val bad = OpenAiParser.failureForHttp(
            code = 400,
            body = """{"error":{"message":"Invalid model id"}}""",
            retryAfterHeader = null
        )
        assertFalse(bad.retryable)
        assertEquals("HTTP 400: Invalid model id", bad.message)
    }

    @Test
    fun `extracts error messages from OpenAI, Gemini and plain string envelopes`() {
        assertEquals("Invalid key", OpenAiParser.extractServerMessage("""{"error":{"message":"Invalid key"}}"""))
        assertEquals("Quota exceeded", OpenAiParser.extractServerMessage("""[{"error":{"message":"Quota exceeded"}}]"""))
        assertEquals("Upstream down", OpenAiParser.extractServerMessage("""{"error":"Upstream down"}"""))
        assertNull(OpenAiParser.extractServerMessage("not-json"))
    }

    @Test
    fun `parses Retry-After delta seconds and HTTP date`() {
        assertEquals(90L, OpenAiParser.parseRetryAfter("90"))
        assertNull(OpenAiParser.parseRetryAfter(null))
        assertNull(OpenAiParser.parseRetryAfter("not-a-date"))
        val now = 1_700_000_000_000L
        val futureDate = "Tue, 14 Nov 2023 22:13:40 GMT" // 20 seconds after `now`
        assertEquals(20L, OpenAiParser.parseRetryAfter(futureDate, now))
    }

    @Test
    fun `endpoint appends chat completions once`() {
        assertEquals(
            "https://api.example.com/v1/chat/completions",
            ChatApiClient.endpointFor("https://api.example.com/v1/")
        )
        assertEquals(
            "https://api.example.com/v1/chat/completions",
            ChatApiClient.endpointFor("https://api.example.com/v1/chat/completions")
        )
    }

    @Test
    fun `request body streams and encodes text plus base64 image parts`() {
        val slot = ProviderSlot(
            id = "custom_1",
            label = "Custom",
            baseUrl = "https://example.com/v1",
            apiKey = "",
            model = "vision-model",
            builtIn = false,
            group = ProviderGroup.CUSTOM
        )
        assertNotNull(slot)

        val body = ChatApiClient.buildRequestBody(
            model = "vision-model",
            messages = listOf(
                ApiMessage(role = "user", content = "Apa isi gambar ini?", imageDataUrls = listOf("data:image/jpeg;base64,AAAA")),
                ApiMessage(role = "assistant", content = "Ini gambar uji."),
                ApiMessage(role = "user", content = "Terima kasih")
            )
        )
        val root = JSONObject(body)
        assertTrue(root.getBoolean("stream"))
        assertEquals("vision-model", root.getString("model"))
        val messages = root.getJSONArray("messages")
        assertEquals(3, messages.length())

        val firstContent = messages.getJSONObject(0).getJSONArray("content")
        assertEquals(2, firstContent.length())
        assertEquals("text", firstContent.getJSONObject(0).getString("type"))
        assertEquals("image_url", firstContent.getJSONObject(1).getString("type"))
        assertEquals("data:image/jpeg;base64,AAAA", firstContent.getJSONObject(1).getJSONObject("image_url").getString("url"))

        assertEquals("Ini gambar uji.", messages.getJSONObject(1).getString("content"))
        assertEquals("Terima kasih", messages.getJSONObject(2).getString("content"))
    }

    @Test
    fun `request body keeps text-only messages as plain strings`() {
        val body = ChatApiClient.buildRequestBody(
            model = "text-model",
            messages = listOf(ApiMessage(role = "user", content = "Halo"))
        )
        val content = JSONObject(body).getJSONArray("messages").getJSONObject(0).get("content")
        assertEquals("Halo", content)
    }

    @Test
    fun `request body includes max_tokens only when provided`() {
        val messages = listOf(ApiMessage(role = "user", content = "hallo gaes"))
        val limited = JSONObject(ChatApiClient.buildRequestBody("mock-model", messages, maxTokens = 800))
        assertEquals(800, limited.getInt("max_tokens"))

        val normal = JSONObject(ChatApiClient.buildRequestBody("mock-model", messages))
        assertFalse(normal.has("max_tokens"))
    }

    @Test
    fun `parses reasoning_content chunk and marks it as a valid event`() {
        val payload = """{"choices":[{"index":0,"delta":{"role":"assistant","content":null,"reasoning_content":"mikir dulu"},"finish_reason":null}]}"""
        val parsed = OpenAiParser.parseChunk(payload)
        assertEquals("mikir dulu", parsed.reasoningContent)
        assertEquals("", parsed.content)
        assertTrue(parsed.validEvent)
        assertNull(parsed.failure)
    }
}
