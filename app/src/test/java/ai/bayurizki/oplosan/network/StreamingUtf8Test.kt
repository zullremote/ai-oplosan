package ai.bayurizki.oplosan.network

import ai.bayurizki.oplosan.data.ProviderGroup
import ai.bayurizki.oplosan.data.ProviderSlot
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import okio.Source
import okio.Timeout
import okio.buffer
import org.json.JSONArray
import java.util.concurrent.TimeUnit
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamingUtf8Test {

    private val emoji = "\uD83D\uDE00"
    private val rocket = "\uD83D\uDE80"
    private val accented = "\u00E9"

    private fun slot(baseUrl: String) = ProviderSlot(
        id = "mock_local",
        label = "Mock Lokal",
        baseUrl = baseUrl,
        apiKey = "test-key",
        model = "mock-model",
        enabled = true,
        builtIn = false,
        group = ProviderGroup.CUSTOM
    )

    private fun sseChunk(content: String): String {
        val choices = JSONArray().put(
            JSONObject().put("index", 0).put("delta", JSONObject().put("content", content))
        )
        return "data: ${JSONObject().put("choices", choices)}\n\n"
    }

    @Test
    fun `sse stream preserves multi-byte utf8 split across network chunks`() = runBlocking {
        val server = MockWebServer()
        try {
            val expected = "Halo $emoji$rocket selesai $accented"
            val sse = sseChunk("Halo $emoji") +
                sseChunk("$rocket selesai $accented") +
                "data: [DONE]\n\n"
            // Small HTTP chunk size guarantees 4-byte UTF-8 code points straddle chunk boundaries.
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "text/event-stream; charset=utf-8")
                    .setChunkedBody(Buffer().writeUtf8(sse), 5)
            )
            server.start()

            val events = ChatApiClient()
                .stream(
                    slot = slot(server.url("/v1").toString().trimEnd('/')),
                    model = "mock-model",
                    messages = listOf(ApiMessage(role = "user", content = "Halo"))
                )
                .toList()

            val text = events.filterIsInstance<ApiStreamEvent.Delta>().joinToString("") { it.text }
            assertEquals(expected, text)
            assertTrue(text.contains(emoji))
            assertTrue(events.any { it is ApiStreamEvent.Completed })
            assertTrue(events.none { it is ApiStreamEvent.Error })
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `non-streaming json response decodes utf8 emoji intact`() = runBlocking {
        val server = MockWebServer()
        try {
            val expected = "Balasan $emoji $rocket $accented"
            val choices = JSONArray().put(
                JSONObject()
                    .put("index", 0)
                    .put("message", JSONObject().put("role", "assistant").put("content", expected))
                    .put("finish_reason", "stop")
            )
            val body = JSONObject().put("choices", choices).toString()
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setChunkedBody(Buffer().writeUtf8(body), 7)
            )
            server.start()

            val events = ChatApiClient()
                .stream(
                    slot = slot(server.url("/v1").toString().trimEnd('/')),
                    model = "mock-model",
                    messages = listOf(ApiMessage(role = "user", content = "Halo"))
                )
                .toList()

            val text = events.filterIsInstance<ApiStreamEvent.Delta>().joinToString("") { it.text }
            assertEquals(expected, text)
            assertTrue(events.any { it is ApiStreamEvent.Completed })
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `okio readUtf8Line reassembles emoji fed one byte at a time`() {
        val bytes = "data: {\"choices\":[{\"delta\":{\"content\":\"$emoji\"}}]}\n".toByteArray(Charsets.UTF_8)
        val oneByteSource = object : Source {
            private var index = 0
            override fun read(sink: Buffer, byteCount: Long): Long {
                if (index >= bytes.size) return -1L
                val count = minOf(byteCount, 1L)
                var written = 0L
                while (written < count) {
                    sink.writeByte(bytes[index].toInt())
                    index++
                    written++
                }
                return written
            }
            override fun timeout(): Timeout = Timeout.NONE
            override fun close() = Unit
        }
        val line = oneByteSource.buffer().readUtf8Line()
        assertEquals("data: {\"choices\":[{\"delta\":{\"content\":\"$emoji\"}}]}", line)
        val classified = OpenAiParser.classifySseLine(line!!)
        assertTrue(classified is SseLine.Payload)
        val parsed = OpenAiParser.parseChunk((classified as SseLine.Payload).json)
        assertEquals(emoji, parsed.content)
    }

    @Test
    fun `sse line classifier handles done comments and ndjson`() {
        assertEquals(SseLine.Done, OpenAiParser.classifySseLine("data: [DONE]"))
        assertEquals(SseLine.Ignore, OpenAiParser.classifySseLine(": keepalive"))
        val payload = OpenAiParser.classifySseLine("""{"choices":[]}""")
        assertTrue(payload is SseLine.Payload)
    }

    @Test
    fun `first token timeout cancels the request and emits timedOut failure`() = runBlocking {
        val server = MockWebServer()
        try {
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "text/event-stream; charset=utf-8")
                    .setBody("data: [DONE]\n\n")
                    .setBodyDelay(2, TimeUnit.SECONDS)
            )
            server.start()
            val startedAt = System.currentTimeMillis()
            val events = ChatApiClient()
                .stream(
                    slot = slot(server.url("/v1").toString().trimEnd('/')),
                    model = "mock-model",
                    messages = listOf(ApiMessage(role = "user", content = "Halo")),
                    firstTokenTimeoutMs = 100L
                )
                .toList()
            val elapsed = System.currentTimeMillis() - startedAt
            assertTrue("timeout should fire promptly (elapsed=${elapsed}ms)", elapsed < 1_500)
            val failure = events.filterIsInstance<ApiStreamEvent.Error>().singleOrNull()?.failure
            assertNotNull(failure)
            assertTrue(failure!!.timedOut)
            assertEquals("Timeout > 100ms", failure.message)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun `reasoning chunks reset the sliding SSE idle timeout`() = runBlocking {
        val server = MockWebServer()
        try {
            val events = (1..5).joinToString("") { index ->
                val choice = JSONObject().put(
                    "choices",
                    JSONArray().put(
                        JSONObject().put("index", 0).put(
                            "delta",
                            JSONObject().put("reasoning_content", "mikir-$index-" + "x".repeat(18))
                        )
                    )
                )
                "data: $choice\n\n"
            }
            val eventBytes = events.substringBefore("\n\n").toByteArray(Charsets.UTF_8).size
            val body = events + "data: [DONE]\n\n"
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "text/event-stream; charset=utf-8")
                    .setBody(body)
                    .throttleBody(eventBytes.toLong(), 80, TimeUnit.MILLISECONDS)
            )
            server.start()
            val startedAt = System.currentTimeMillis()
            val result = ChatApiClient()
                .stream(
                    slot = slot(server.url("/v1").toString().trimEnd('/')),
                    model = "mock-model",
                    messages = listOf(ApiMessage(role = "user", content = "Halo")),
                    firstTokenTimeoutMs = 180L
                )
                .toList()
            val elapsed = System.currentTimeMillis() - startedAt
            assertTrue("stream should outlive one 180ms timeout window (elapsed=${elapsed}ms)", elapsed > 180)
            assertTrue(result.none { it is ApiStreamEvent.Error })
            assertTrue(result.any { it is ApiStreamEvent.Completed })
        } finally {
            server.shutdown()
        }
    }
}
