package ai.bayurizki.oplosan.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Human-friendly Indonesian relative time without java.time (keeps minSdk 24 happy). */
fun formatRelativeTime(timestamp: Long, now: Long = System.currentTimeMillis()): String {
    val diff = (now - timestamp).coerceAtLeast(0L)
    val minutes = diff / 60_000L
    if (minutes < 1L) return "Baru saja"
    if (minutes < 60L) return "$minutes mnt lalu"
    val hours = minutes / 60L
    if (hours < 24L) return "$hours jam lalu"

    val then = Calendar.getInstance().apply { timeInMillis = timestamp }
    val current = Calendar.getInstance().apply { timeInMillis = now }
    val sameYear = then.get(Calendar.YEAR) == current.get(Calendar.YEAR)
    val dayDiff = if (sameYear) {
        current.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR)
    } else {
        365
    }
    if (dayDiff == 1) return "Kemarin"
    if (dayDiff in 2..6) return "$dayDiff hari lalu"

    val pattern = if (sameYear) "d MMM" else "d MMM yyyy"
    return SimpleDateFormat(pattern, Locale.forLanguageTag("id-ID")).format(Date(timestamp))
}

/** Formats a byte count for the update dialog and asset list. */
fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val locale = Locale.forLanguageTag("id-ID")
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(locale, "%.0f KB", bytes / 1024.0)
        else -> String.format(locale, "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
