package ai.bayurizki.oplosan.network

import ai.bayurizki.oplosan.data.ProviderSlot
import ai.bayurizki.oplosan.util.AppConsoleLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.net.ssl.SSLException

/** One message sent to an OpenAI-compatible /chat/completions endpoint. */
data class ApiMessage(
    val role: String,
    val content: String,
    val imageDataUrls: List<String> = emptyList()
)

sealed interface ApiStreamEvent {
    data class Delta(val text: String) : ApiStreamEvent
    data class Completed(val finishReason: String? = null) : ApiStreamEvent
    data class Error(val failure: ProviderFailure) : ApiStreamEvent
}

/**
 * Streaming client for OpenAI-compatible `POST {baseUrl}/chat/completions` with `"stream": true`.
 *
 * Supports text deltas, SSE comment/keepalive lines, non-streaming JSON fallbacks and Base64
 * `image_url` parts. Cancelling the collecting coroutine immediately cancels the underlying
 * OkHttp call, which powers the Stop Generate button.
 */
class ChatApiClient(
    private val client: OkHttpClient = defaultClient()
) {
    fun stream(
        slot: ProviderSlot,
        model: String,
        messages: List<ApiMessage>,
        maxTokens: Int? = null,
        firstTokenTimeoutMs: Long? = null
    ): Flow<ApiStreamEvent> = channelFlow {
        val call: okhttp3.Call
        try {
            val request = buildRequest(slot, model, messages, maxTokens)
            call = client.newCall(request)
            AppConsoleLogger.info(
                "API",
                "POST ${request.url} provider=${slot.label} model=$model stream=true " +
                    "maxTokens=${maxTokens ?: "-"} key=${slot.apiKey.takeIf { it.isNotBlank() }?.let { AppConsoleLogger.maskToken(it) } ?: "-"}"
            )
        } catch (e: IllegalArgumentException) {
            AppConsoleLogger.error("API", "Base URL tidak valid: ${e.message ?: "format URL salah"}")
            send(ApiStreamEvent.Error(ProviderFailure("Base URL tidak valid: ${e.message ?: "periksa format URL"}", retryable = false)))
            return@channelFlow
        }

        val contentTokenSeen = AtomicBoolean(false)
        val reasoningLogged = AtomicBoolean(false)
        val activityTimedOut = AtomicBoolean(false)
        val lastValidEventNanos = AtomicLong(System.nanoTime())
        // Sliding idle timeout: every valid SSE event (including reasoning_content) resets the deadline.
        val timeoutWatcher = if (firstTokenTimeoutMs != null && firstTokenTimeoutMs > 0L) {
            launch {
                val timeoutNanos = firstTokenTimeoutMs * 1_000_000L
                try {
                    while (currentCoroutineContext().isActive) {
                        val elapsedNanos = System.nanoTime() - lastValidEventNanos.get()
                        val remainingNanos = timeoutNanos - elapsedNanos
                        if (remainingNanos <= 0L) {
                            activityTimedOut.set(true)
                            AppConsoleLogger.warn(
                                "API",
                                "Timeout > ${firstTokenTimeoutMs}ms tanpa event valid dari ${slot.label} ($model); request dibatalkan."
                            )
                            call.cancel()
                            break
                        }
                        val sleepMs = (remainingNanos / 1_000_000L).coerceIn(1L, 200L)
                        delay(sleepMs)
                    }
                } catch (_: CancellationException) {
                    // Request completed or was cancelled before the idle timer fired.
                }
            }
        } else {
            null
        }

        // OkHttp's blocking reads are not cancellable by coroutine cancellation alone. This sibling
        // watcher is cancelled together with the surrounding channelFlow, and its finally block
        // calls call.cancel() immediately so Stop Generate unblocks the socket right away.
        val cancellationWatcher = launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                call.cancel()
            }
        }

        try {
            withContext(Dispatchers.IO) {
                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        timeoutWatcher?.cancel()
                        val errorBody = runCatching { response.body?.source()?.readUtf8() }.getOrNull()
                        val failure = OpenAiParser.failureForHttp(
                            code = response.code,
                            body = errorBody,
                            retryAfterHeader = response.header("Retry-After")
                        )
                        AppConsoleLogger.error(
                            "API",
                            "HTTP ${response.code} ${slot.label} ($model): ${failure.message}" +
                                errorBody?.take(180)?.let { " | ${it.replace('\n', ' ')}" }.orEmpty()
                        )
                        send(ApiStreamEvent.Error(failure))
                        return@withContext
                    }

                    val body = response.body
                    if (body == null) {
                        timeoutWatcher?.cancel()
                        AppConsoleLogger.error("API", "Respons kosong dari ${slot.label} ($model)")
                        send(ApiStreamEvent.Error(ProviderFailure("Provider mengembalikan respons kosong.", retryable = true)))
                        return@withContext
                    }

                    val contentType = response.header("Content-Type").orEmpty()
                    val contentTypeLower = contentType.lowercase()
                    AppConsoleLogger.info(
                        "API",
                        "HTTP ${response.code} ${slot.label} ($model) content-type=${contentType.ifBlank { "-" }}"
                    )
                    if (contentTypeLower.contains("application/json") && !contentTypeLower.contains("event-stream")) {
                        timeoutWatcher?.cancel()
                        // Decode explicitly as UTF-8 so non-ASCII replies stay intact end to end.
                        val raw = body.source().readUtf8()
                        val parsed = OpenAiParser.parseChunk(raw)
                        when {
                            parsed.failure != null -> {
                                AppConsoleLogger.error("SSE", "JSON non-streaming gagal diparse ${slot.label}: ${parsed.failure.message}")
                                send(ApiStreamEvent.Error(parsed.failure))
                            }
                            else -> {
                                AppConsoleLogger.info("SSE", "Respons JSON non-streaming ${slot.label}: ${parsed.content.length} karakter")
                                if (parsed.content.isNotEmpty()) send(ApiStreamEvent.Delta(parsed.content))
                                send(ApiStreamEvent.Completed(parsed.finishReason))
                            }
                        }
                        return@withContext
                    }

                    val source = body.source()
                    var finishReason: String? = null
                    var streamFailure: ProviderFailure? = null

                    while (true) {
                        // Okio buffers raw bytes and decodes each COMPLETE line as UTF-8, so a
                        // multi-byte character (including 4-byte emoji) that straddles network
                        // chunks is reassembled before decoding instead of becoming U+FFFD.
                        val line = source.readUtf8Line() ?: break
                        when (val classified = OpenAiParser.classifySseLine(line)) {
                            SseLine.Ignore -> Unit
                            SseLine.Done -> break
                            is SseLine.Payload -> {
                                val parsed = OpenAiParser.parseChunk(classified.json)
                                if (parsed.failure != null) {
                                    AppConsoleLogger.error("SSE", "Chunk SSE gagal diparse ${slot.label} (${model}): ${parsed.failure.message}")
                                    streamFailure = parsed.failure
                                    break
                                }
                                if (parsed.validEvent) {
                                    lastValidEventNanos.set(System.nanoTime())
                                    if (parsed.reasoningContent.isNotEmpty() && reasoningLogged.compareAndSet(false, true)) {
                                        AppConsoleLogger.info(
                                            "SSE",
                                            "Chunk reasoning_content diterima dari ${slot.label} (${model}); timer timeout direset."
                                        )
                                    }
                                }
                                if (parsed.content.isNotEmpty()) {
                                    if (contentTokenSeen.compareAndSet(false, true)) {
                                        AppConsoleLogger.info("SSE", "Token pertama diterima dari ${slot.label} (${model})")
                                    }
                                    send(ApiStreamEvent.Delta(parsed.content))
                                }
                                if (parsed.finishReason != null) finishReason = parsed.finishReason
                            }
                        }
                    }

                    if (streamFailure != null) {
                        send(ApiStreamEvent.Error(streamFailure))
                    } else {
                        AppConsoleLogger.info(
                            "SSE",
                            "Stream selesai ${slot.label} (${model}) finish=${finishReason ?: "-"}"
                        )
                        send(ApiStreamEvent.Completed(finishReason))
                    }
                }
            }
        } catch (e: CancellationException) {
            call.cancel()
            throw e
        } catch (e: IOException) {
            if (!currentCoroutineContext().isActive) {
                call.cancel()
                throw CancellationException("Permintaan dibatalkan", e)
            }
            if (activityTimedOut.get()) {
                sendTimeoutError(firstTokenTimeoutMs ?: 0L)
            } else {
                val message = when (e) {
                    is SocketTimeoutException, is InterruptedIOException ->
                        "Waktu koneksi habis sebelum balasan selesai (timeout)."
                    is UnknownHostException -> "Host provider tidak ditemukan. Periksa koneksi internet."
                    is SSLException -> "Koneksi aman (SSL) ke provider gagal."
                    is ConnectException -> "Tidak dapat terhubung ke server provider."
                    else -> "Koneksi ke provider gagal: ${e.message?.take(120) ?: "gangguan jaringan"}"
                }
                AppConsoleLogger.error("API", "Gangguan jaringan ${slot.label} ($model): $message")
                sendNetworkError(message, e)
            }
        } finally {
            timeoutWatcher?.cancel()
            cancellationWatcher.cancel()
        }
    }

    private suspend fun kotlinx.coroutines.channels.ProducerScope<ApiStreamEvent>.sendNetworkError(
        message: String,
        cause: Throwable
    ) {
        // If the collector stopped, the channel is already closed and sending would throw.
        if (!currentCoroutineContext().isActive) throw CancellationException("Permintaan dibatalkan", cause)
        send(ApiStreamEvent.Error(ProviderFailure(message = message, httpCode = null, retryable = true)))
    }

    private suspend fun kotlinx.coroutines.channels.ProducerScope<ApiStreamEvent>.sendTimeoutError(timeoutMs: Long) {
        if (!currentCoroutineContext().isActive) throw CancellationException("Permintaan dibatalkan")
        send(
            ApiStreamEvent.Error(
                ProviderFailure(
                    message = "Timeout > ${timeoutMs}ms",
                    httpCode = null,
                    retryable = true,
                    timedOut = true
                )
            )
        )
    }

    private fun buildRequest(
        slot: ProviderSlot,
        model: String,
        messages: List<ApiMessage>,
        maxTokens: Int? = null
    ): Request {
        val endpoint = endpointFor(slot.baseUrl)
        val json = buildRequestBody(model, messages, maxTokens)
        val builder = Request.Builder()
            .url(endpoint)
            .post(json.toRequestBody(JSON_MEDIA_TYPE))
            .header("Accept", "text/event-stream")
            .header("Content-Type", "application/json")
            .header("User-Agent", "AI-Oplosan/1.0 (Android)")

        if (slot.apiKey.isNotBlank()) {
            builder.header("Authorization", "Bearer ${slot.apiKey.trim()}")
        }
        if (slot.id == "openrouter" || slot.baseUrl.contains("openrouter.ai", ignoreCase = true)) {
            // Optional attribution headers recommended by OpenRouter.
            builder.header("HTTP-Referer", "https://ai.bayurizki.oplosan")
            builder.header("X-Title", "AI Oplosan")
        }
        return builder.build()
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        fun endpointFor(baseUrl: String): String {
            var url = baseUrl.trim().trimEnd('/')
            if (!url.endsWith("/chat/completions")) url += "/chat/completions"
            return url
        }

        /** Builds the request JSON. Images become OpenAI-style `image_url` data URL parts. */
        fun buildRequestBody(
            model: String,
            messages: List<ApiMessage>,
            maxTokens: Int? = null
        ): String {
            val root = JSONObject()
            root.put("model", model)
            root.put("stream", true)
            if (maxTokens != null) {
                root.put("max_tokens", maxTokens)
            }

            val array = JSONArray()
            messages.forEach { message ->
                val obj = JSONObject()
                obj.put("role", message.role)
                if (message.imageDataUrls.isEmpty()) {
                    obj.put("content", message.content)
                } else {
                    val parts = JSONArray()
                    if (message.content.isNotBlank()) {
                        parts.put(JSONObject().put("type", "text").put("text", message.content))
                    }
                    message.imageDataUrls.forEach { dataUrl ->
                        parts.put(
                            JSONObject()
                                .put("type", "image_url")
                                .put("image_url", JSONObject().put("url", dataUrl))
                        )
                    }
                    obj.put("content", parts)
                }
                array.put(obj)
            }
            root.put("messages", array)
            return root.toString()
        }
    }
}
