package ai.bayurizki.oplosan.network

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class ProviderFailure(
    val message: String,
    val httpCode: Int? = null,
    val retryable: Boolean = true,
    val retryAfterSeconds: Long? = null,
    val timedOut: Boolean = false
)

data class ParsedChunk(
    val content: String = "",
    val reasoningContent: String = "",
    val finishReason: String? = null,
    val failure: ProviderFailure? = null,
    /** True when the chunk was a valid choices/event payload (even if content is still empty). */
    val validEvent: Boolean = false
)

/** Classification of one already UTF-8-decoded SSE line. */
sealed interface SseLine {
    data object Ignore : SseLine
    data object Done : SseLine
    data class Payload(val json: String) : SseLine
}

/** Pure parsing helpers for OpenAI-compatible responses and SSE chunks. */
object OpenAiParser {

    /** HTTP statuses that trigger a waterfall failover before the first token. */
    fun isRetryableHttp(code: Int): Boolean =
        code == 401 || code == 402 || code == 403 || code == 408 || code == 409 || code == 429 || code in 500..599

    /**
     * Classifies a line that was decoded as a complete UTF-8 line (for example via Okio
     * `BufferedSource.readUtf8Line()`), so multi-byte characters split across network chunks are
     * never turned into replacement characters before JSON parsing.
     */
    fun classifySseLine(line: String): SseLine {
        val trimmed = line.trim()
        if (trimmed.startsWith("data:")) {
            val payload = trimmed.substring(5).trim()
            return when {
                payload == "[DONE]" -> SseLine.Done
                payload.isEmpty() || !payload.startsWith("{") -> SseLine.Ignore
                else -> SseLine.Payload(payload)
            }
        }
        if (trimmed.startsWith("{")) return SseLine.Payload(trimmed)
        return SseLine.Ignore
    }

    /** Parses one `data:` payload (or a whole non-streaming response object). */
    fun parseChunk(payload: String): ParsedChunk {
        val json = try {
            JSONObject(payload)
        } catch (e: Exception) {
            return ParsedChunk(
                failure = ProviderFailure(
                    message = "Respons provider tidak dapat dibaca.",
                    retryable = true
                )
            )
        }

        val errorValue = json.opt("error")
        if (errorValue != null && errorValue != JSONObject.NULL) {
            val errorObj = errorValue as? JSONObject
            val detail = when (errorValue) {
                is JSONObject -> errorValue.optString("message").ifBlank { errorValue.toString() }
                is String -> errorValue
                else -> errorValue.toString()
            }
            val rawCode = errorObj?.opt("code") ?: errorObj?.opt("status")
            val code = when (rawCode) {
                is Number -> rawCode.toInt()
                is String -> rawCode.toIntOrNull()
                else -> null
            }?.takeIf { it in 400..599 }

            val message = when (code) {
                401 -> "API Key tidak valid atau tidak diizinkan (HTTP 401)"
                402 -> "Kredit atau kuota provider habis (HTTP 402)"
                403 -> "Akses ditolak oleh provider (HTTP 403)"
                429 -> "Batas permintaan tercapai (HTTP 429)"
                in 500..599 -> "Server provider sedang bermasalah (HTTP $code)"
                else -> detail.take(240).ifBlank { "Provider mengembalikan error." }
            }
            return ParsedChunk(
                failure = ProviderFailure(
                    message = message,
                    httpCode = code,
                    retryable = code?.let { isRetryableHttp(it) } ?: true
                )
            )
        }

        val choices = json.optJSONArray("choices") ?: return ParsedChunk()
        val choice = choices.optJSONObject(0) ?: return ParsedChunk()

        val delta = choice.optJSONObject("delta") ?: choice.optJSONObject("message")
        var content = extractContent(delta)
        if (content.isEmpty()) {
            val text = choice.opt("text")
            if (text is String) content = text
        }
        val reasoning = extractReasoning(delta)

        val rawFinish = choice.opt("finish_reason")
        val finishReason = if (rawFinish is String && rawFinish.isNotBlank()) rawFinish else null
        return ParsedChunk(
            content = content,
            reasoningContent = reasoning,
            finishReason = finishReason,
            validEvent = true
        )
    }

    private fun extractReasoning(container: JSONObject?): String {
        if (container == null) return ""
        for (key in listOf("reasoning_content", "reasoning", "thinking")) {
            val value = container.opt(key)
            if (value is String && value.isNotEmpty()) return value
        }
        return ""
    }

    private fun extractContent(container: JSONObject?): String {
        if (container == null) return ""
        return when (val content = container.opt("content")) {
            is String -> content
            is JSONArray -> buildString {
                for (i in 0 until content.length()) {
                    when (val part = content.opt(i)) {
                        is String -> append(part)
                        is JSONObject -> {
                            val type = part.optString("type")
                            if (type == "text" || type == "output_text" || part.has("text")) {
                                append(optText(part))
                            }
                        }
                    }
                }
            }
            else -> ""
        }
    }

    private fun optText(obj: JSONObject): String {
        val text = obj.opt("text")
        return if (text is String) text else ""
    }

    /** Extracts a server error message from common OpenAI/Gemini/OpenRouter error envelopes. */
    fun extractServerMessage(body: String?): String? {
        if (body.isNullOrBlank()) return null
        val trimmed = body.trim()
        return runCatching {
            val root: Any = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                JSONObject(trimmed)
            }
            val errorValue: Any? = when (root) {
                is JSONObject -> root.opt("error") ?: root.opt("message") ?: root.opt("detail")
                is JSONArray -> root.optJSONObject(0)?.opt("error")
                else -> null
            }
            when (errorValue) {
                is JSONObject -> errorValue.optString("message").ifBlank { null }
                is String -> errorValue.ifBlank { null }
                else -> null
            }
        }.getOrNull()?.trim()?.take(240)
    }

    fun friendlyHttpMessage(code: Int, serverMessage: String?): String = when (code) {
        401 -> "API Key tidak valid atau tidak diizinkan (HTTP 401)"
        402 -> "Kredit atau kuota provider habis (HTTP 402)"
        403 -> "Akses ditolak oleh provider (HTTP 403)"
        408 -> "Waktu permintaan habis (HTTP 408)"
        429 -> "Batas permintaan tercapai (HTTP 429)"
        in 500..599 -> "Server provider sedang bermasalah (HTTP $code)"
        else -> {
            val detail = serverMessage?.trim().orEmpty()
            if (detail.isNotEmpty()) "HTTP $code: $detail" else "Permintaan ditolak provider (HTTP $code)"
        }
    }

    fun failureForHttp(code: Int, body: String?, retryAfterHeader: String?, now: Long = System.currentTimeMillis()): ProviderFailure {
        return ProviderFailure(
            message = friendlyHttpMessage(code, extractServerMessage(body)),
            httpCode = code,
            retryable = isRetryableHttp(code),
            retryAfterSeconds = parseRetryAfter(retryAfterHeader, now)
        )
    }

    /** Parses Retry-After as delta-seconds or an HTTP-date. Returns null when absent/invalid. */
    fun parseRetryAfter(header: String?, now: Long = System.currentTimeMillis()): Long? {
        val value = header?.trim().orEmpty()
        if (value.isEmpty()) return null
        value.toLongOrNull()?.let { return it.coerceAtLeast(0L) }
        return runCatching {
            val format = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US)
            format.timeZone = TimeZone.getTimeZone("GMT")
            val date = format.parse(value) ?: return null
            ((date.time - now) / 1000L).coerceAtLeast(0L)
        }.getOrNull()
    }
}
