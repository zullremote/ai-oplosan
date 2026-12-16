package ai.bayurizki.oplosan.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ConsoleLevel { INFO, WARN, ERROR }

enum class ConsoleFilter(val label: String) {
    ALL("Semua"),
    ERROR("Error")
}

data class ConsoleLogEntry(
    val time: String,
    val level: ConsoleLevel,
    val tag: String,
    val message: String,
    val timestamp: Long
) {
    /** Single terminal line: `HH:mm:ss.SSS LEVEL [TAG] message`. */
    fun format(): String = "$time ${level.name.padEnd(5)} [$tag] $message"
}

/**
 * In-memory console ring buffer (max 300 lines) for diagnosing API, SSE, router, and Diskusi AI
 * activity. Secrets are always masked before a line is stored, so logs stay safe to copy/share.
 */
object AppConsoleLogger {
    const val MAX_ENTRIES = 300

    private val lock = Any()
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private val buffer = ArrayDeque<ConsoleLogEntry>()

    private val _entries = MutableStateFlow<List<ConsoleLogEntry>>(emptyList())
    val entries: StateFlow<List<ConsoleLogEntry>> = _entries.asStateFlow()

    private val bearerRegex = Regex("(?i)(Bearer\\s+)([A-Za-z0-9._~+/=-]+)")
    private val keyRegex = Regex("(?i)(?:sk-orca-[A-Za-z0-9._-]+|sk-[A-Za-z0-9._-]+|oc_sk_[A-Za-z0-9._-]+|AQ\\.[A-Za-z0-9._-]+)")

    fun info(tag: String, message: String, now: Long = System.currentTimeMillis()) =
        log(ConsoleLevel.INFO, tag, message, now)

    fun warn(tag: String, message: String, now: Long = System.currentTimeMillis()) =
        log(ConsoleLevel.WARN, tag, message, now)

    fun error(tag: String, message: String, now: Long = System.currentTimeMillis()) =
        log(ConsoleLevel.ERROR, tag, message, now)

    @Synchronized
    fun log(level: ConsoleLevel, tag: String, message: String, now: Long = System.currentTimeMillis()) {
        val safeMessage = sanitize(message)
        val entry = ConsoleLogEntry(
            time = timeFormat.format(Date(now)),
            level = level,
            tag = tag.uppercase(Locale.US),
            message = safeMessage,
            timestamp = now
        )
        buffer.addLast(entry)
        while (buffer.size > MAX_ENTRIES) {
            buffer.removeFirst()
        }
        _entries.value = buffer.toList()
    }

    @Synchronized
    fun clear() {
        buffer.clear()
        _entries.value = emptyList()
    }

    fun filtered(entries: List<ConsoleLogEntry>, filter: ConsoleFilter): List<ConsoleLogEntry> =
        when (filter) {
            ConsoleFilter.ALL -> entries
            ConsoleFilter.ERROR -> entries.filter {
                it.level == ConsoleLevel.ERROR || it.level == ConsoleLevel.WARN
            }
        }

    fun formatEntries(entries: List<ConsoleLogEntry>): String =
        entries.joinToString("\n") { it.format() }

    fun maskToken(token: String): String {
        val trimmed = token.trim()
        if (trimmed.length <= 4) return "***"
        val prefix = when {
            trimmed.startsWith("sk-orca-", ignoreCase = true) -> "sk-orca-"
            trimmed.startsWith("sk-", ignoreCase = true) -> "sk-"
            trimmed.startsWith("oc_sk_", ignoreCase = true) -> "oc_sk_"
            trimmed.startsWith("AQ.", ignoreCase = true) -> "AQ."
            else -> ""
        }
        return "$prefix***${trimmed.takeLast(4)}"
    }

    /** Masks Bearer tokens and common API key formats anywhere in a log line. */
    fun sanitize(text: String): String {
        val maskedBearer = bearerRegex.replace(text) { match ->
            val scheme = match.groupValues[1]
            val token = match.groupValues[2]
            "$scheme${maskToken(token)}"
        }
        return keyRegex.replace(maskedBearer) { match -> maskToken(match.value) }
    }
}
