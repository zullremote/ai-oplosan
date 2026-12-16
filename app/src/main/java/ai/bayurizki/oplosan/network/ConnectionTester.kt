package ai.bayurizki.oplosan.network

import ai.bayurizki.oplosan.data.ProviderSlot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

data class ConnectionTestResult(
    val success: Boolean,
    val httpCode: Int? = null,
    val message: String,
    val retryAfterSeconds: Long? = null,
    val usedChatFallback: Boolean = false
)

/**
 * Lightweight connection/API-key validation used before a provider slot becomes "Siap".
 *
 * Strategy:
 * 1. GET `{baseUrl}/models` with the Authorization header. A 2xx JSON response proves the endpoint
 *    and key are accepted without spending generation tokens or waiting on a busy model.
 * 2. If the provider does not implement `/models` (400/404/405/406/501), fall back to a minimal
 *    non-streaming `POST {baseUrl}/chat/completions` (`stream:false`, `max_tokens:8`).
 *
 * HTTP 401/402/403/429/5xx and network failures are returned as failed results; the caller decides
 * whether that becomes Cooldown 429 or Belum Terverifikasi.
 */
class ConnectionTester(
    private val client: OkHttpClient = defaultClient()
) {
    suspend fun test(slot: ProviderSlot, modelOverride: String? = null): ConnectionTestResult =
        withContext(Dispatchers.IO) {
            if (slot.builtIn && slot.apiKey.isBlank()) {
                return@withContext ConnectionTestResult(false, message = "API Key belum diisi.")
            }
            val modelsResult = testModelsEndpoint(slot)
            if (modelsResult.success) return@withContext modelsResult
            if (modelsResult.httpCode in MODELS_FALLBACK_CODES) {
                return@withContext testChatCompletion(slot, modelOverride ?: slot.model)
            }
            modelsResult
        }

    private suspend fun testModelsEndpoint(slot: ProviderSlot): ConnectionTestResult {
        val endpoint = try {
            modelsEndpointFor(slot.baseUrl)
        } catch (e: IllegalArgumentException) {
            return ConnectionTestResult(false, message = "Base URL tidak valid.")
        }
        val request = try {
            Request.Builder()
                .url(endpoint)
                .get()
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .applyAuth(slot)
                .build()
        } catch (e: IllegalArgumentException) {
            return ConnectionTestResult(false, message = "Base URL tidak valid.")
        }

        return try {
            val call = client.newCall(request)
            awaitCall(call) { response ->
                response.use {
                    val body = it.body?.string().orEmpty()
                    if (!it.isSuccessful) {
                        val failure = OpenAiParser.failureForHttp(it.code, body, it.header("Retry-After"))
                        ConnectionTestResult(
                            success = false,
                            httpCode = it.code,
                            message = failure.message,
                            retryAfterSeconds = failure.retryAfterSeconds
                        )
                    } else {
                        val trimmed = body.trim()
                        val looksLikeJson = trimmed.startsWith("{") || trimmed.startsWith("[")
                        if (looksLikeJson) {
                            ConnectionTestResult(
                                success = true,
                                httpCode = it.code,
                                message = "Koneksi berhasil. API Key valid."
                            )
                        } else {
                            ConnectionTestResult(
                                success = false,
                                httpCode = it.code,
                                message = "Respons uji koneksi tidak dikenali (bukan JSON)."
                            )
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            networkFailure(e)
        }
    }

    private suspend fun testChatCompletion(slot: ProviderSlot, model: String): ConnectionTestResult {
        val endpoint = try {
            ChatApiClient.endpointFor(slot.baseUrl)
        } catch (e: IllegalArgumentException) {
            return ConnectionTestResult(false, message = "Base URL tidak valid.")
        }
        val payload = JSONObject()
            .put("model", model)
            .put("stream", false)
            .put("max_tokens", 8)
            .put(
                "messages",
                org.json.JSONArray().put(
                    JSONObject().put("role", "user").put("content", "ping")
                )
            )
            .toString()

        val request = try {
            Request.Builder()
                .url(endpoint)
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .header("User-Agent", USER_AGENT)
                .applyAuth(slot)
                .build()
        } catch (e: IllegalArgumentException) {
            return ConnectionTestResult(false, message = "Base URL tidak valid.")
        }

        return try {
            val call = client.newCall(request)
            awaitCall(call) { response ->
                response.use {
                    val body = it.body?.string().orEmpty()
                    if (!it.isSuccessful) {
                        val failure = OpenAiParser.failureForHttp(it.code, body, it.header("Retry-After"))
                        ConnectionTestResult(
                            success = false,
                            httpCode = it.code,
                            message = failure.message,
                            retryAfterSeconds = failure.retryAfterSeconds,
                            usedChatFallback = true
                        )
                    } else {
                        val parsed = OpenAiParser.parseChunk(body)
                        val failure = parsed.failure
                        if (failure != null) {
                            ConnectionTestResult(
                                success = false,
                                httpCode = failure.httpCode,
                                message = failure.message,
                                retryAfterSeconds = failure.retryAfterSeconds,
                                usedChatFallback = true
                            )
                        } else {
                            ConnectionTestResult(
                                success = true,
                                httpCode = it.code,
                                message = "Koneksi berhasil. API Key valid.",
                                usedChatFallback = true
                            )
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            networkFailure(e).copy(usedChatFallback = true)
        }
    }

    private suspend fun <T> awaitCall(call: okhttp3.Call, block: (Response) -> T): T = coroutineScope {
        val watcher = launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                call.cancel()
            }
        }
        try {
            block(call.execute())
        } finally {
            watcher.cancel()
        }
    }

    private fun Request.Builder.applyAuth(slot: ProviderSlot): Request.Builder = apply {
        if (slot.apiKey.isNotBlank()) header("Authorization", "Bearer ${slot.apiKey.trim()}")
    }

    private suspend fun networkFailure(error: Throwable): ConnectionTestResult {
        if (error is CancellationException) throw error
        if (!currentCoroutineContext().isActive && error is IOException) {
            throw CancellationException("Uji koneksi dibatalkan", error)
        }
        val message = when (error) {
            is SocketTimeoutException, is InterruptedIOException -> "Waktu koneksi habis saat uji koneksi."
            is UnknownHostException -> "Host provider tidak ditemukan. Periksa koneksi internet."
            is SSLException -> "Koneksi aman (SSL) ke provider gagal."
            is ConnectException -> "Tidak dapat terhubung ke server provider."
            is IOException -> "Uji koneksi gagal: ${error.message?.take(120) ?: "gangguan jaringan"}"
            else -> "Uji koneksi gagal: ${error.message?.take(120) ?: "kesalahan tidak diketahui"}"
        }
        return ConnectionTestResult(success = false, httpCode = null, message = message)
    }

    companion object {
        private const val USER_AGENT = "AI-Oplosan (Android)"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val MODELS_FALLBACK_CODES = setOf(400, 404, 405, 406, 501)

        /** Derives `{base}/models` from provider base URLs such as `.../v1` or `.../v1/chat/completions`. */
        fun modelsEndpointFor(baseUrl: String): String {
            var url = baseUrl.trim().trimEnd('/')
            if (url.endsWith("/chat/completions")) {
                url = url.removeSuffix("/chat/completions")
            }
            return if (url.endsWith("/models")) url else "$url/models"
        }

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
