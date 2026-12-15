package ai.bayurizki.oplosan.network

import ai.bayurizki.oplosan.data.ProviderSlot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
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
        messages: List<ApiMessage>
    ): Flow<ApiStreamEvent> = channelFlow {
        val call: okhttp3.Call
        try {
            val request = buildRequest(slot, model, messages)
            call = client.newCall(request)
        } catch (e: IllegalArgumentException) {
            send(ApiStreamEvent.Error(ProviderFailure("Base URL tidak valid: ${e.message ?: "periksa format URL"}", retryable = false)))
            return@channelFlow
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
                        val errorBody = runCatching { response.body?.string() }.getOrNull()
                        send(
                            ApiStreamEvent.Error(
                                OpenAiParser.failureForHttp(
                                    code = response.code,
                                    body = errorBody,
                                    retryAfterHeader = response.header("Retry-After")
                                )
                            )
                        )
                        return@withContext
                    }

                    val body = response.body
                    if (body == null) {
                        send(ApiStreamEvent.Error(ProviderFailure("Provider mengembalikan respons kosong.", retryable = true)))
                        return@withContext
                    }

                    val contentType = response.header("Content-Type").orEmpty().lowercase()
                    if (contentType.contains("application/json") && !contentType.contains("event-stream")) {
                        val raw = body.string()
                        val parsed = OpenAiParser.parseChunk(raw)
                        when {
                            parsed.failure != null -> send(ApiStreamEvent.Error(parsed.failure))
                            else -> {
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
                        val line = source.readUtf8Line() ?: break
                        val trimmed = line.trim()
                        when {
                            trimmed.isEmpty() -> Unit
                            trimmed.startsWith(":") -> Unit
                            trimmed.startsWith("event:") -> Unit
                            trimmed.startsWith("id:") -> Unit
                            trimmed.startsWith("retry:") -> Unit
                            trimmed.startsWith("data:") -> {
                                val payload = trimmed.substring(5).trim()
                                if (payload == "[DONE]") break
                                if (payload.isEmpty() || !payload.startsWith("{")) continue
                                val parsed = OpenAiParser.parseChunk(payload)
                                if (parsed.failure != null) {
                                    streamFailure = parsed.failure
                                    break
                                }
                                if (parsed.content.isNotEmpty()) send(ApiStreamEvent.Delta(parsed.content))
                                if (parsed.finishReason != null) finishReason = parsed.finishReason
                            }
                            trimmed.startsWith("{") -> {
                                // Tolerate gateways that ignore stream=true and send newline-delimited JSON.
                                val parsed = OpenAiParser.parseChunk(trimmed)
                                if (parsed.failure != null) {
                                    streamFailure = parsed.failure
                                    break
                                }
                                if (parsed.content.isNotEmpty()) send(ApiStreamEvent.Delta(parsed.content))
                                if (parsed.finishReason != null) finishReason = parsed.finishReason
                            }
                            else -> Unit
                        }
                    }

                    if (streamFailure != null) {
                        send(ApiStreamEvent.Error(streamFailure))
                    } else {
                        send(ApiStreamEvent.Completed(finishReason))
                    }
                }
            }
        } catch (e: CancellationException) {
            call.cancel()
            throw e
        } catch (e: SocketTimeoutException) {
            sendNetworkError("Waktu koneksi habis sebelum balasan selesai (timeout).", e)
        } catch (e: InterruptedIOException) {
            sendNetworkError("Waktu koneksi habis sebelum balasan selesai (timeout).", e)
        } catch (e: UnknownHostException) {
            sendNetworkError("Host provider tidak ditemukan. Periksa koneksi internet.", e)
        } catch (e: SSLException) {
            sendNetworkError("Koneksi aman (SSL) ke provider gagal.", e)
        } catch (e: ConnectException) {
            sendNetworkError("Tidak dapat terhubung ke server provider.", e)
        } catch (e: IOException) {
            if (!currentCoroutineContext().isActive) {
                call.cancel()
                throw CancellationException("Permintaan dibatalkan", e)
            }
            sendNetworkError("Koneksi ke provider gagal: ${e.message?.take(120) ?: "gangguan jaringan"}", e)
        } finally {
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

    private fun buildRequest(slot: ProviderSlot, model: String, messages: List<ApiMessage>): Request {
        val endpoint = endpointFor(slot.baseUrl)
        val json = buildRequestBody(model, messages)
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
        fun buildRequestBody(model: String, messages: List<ApiMessage>): String {
            val root = JSONObject()
            root.put("model", model)
            root.put("stream", true)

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
