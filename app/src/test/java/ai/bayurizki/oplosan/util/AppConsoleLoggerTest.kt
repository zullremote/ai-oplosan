package ai.bayurizki.oplosan.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppConsoleLoggerTest {

    @Before
    fun setUp() {
        AppConsoleLogger.clear()
    }

    @Test
    fun `api keys and bearer tokens are masked before storage`() {
        val fullKeys = listOf(
            "sk-or-v1-fake0000000000000000000000000000000000000000000000000000001234",
            "oc_sk_fake_00000000000000000000000000000000000000000000000000005678",
            "AQ.Ab8RN6FakeKey0000000000000000000000000000000000000000000000009999",
            "sk-arena-fake00000000000000000000000000000000000000000000000000002222",
            "sk-orca-fake00000000000000000000000000000000000000000000000000003333"
        )
        AppConsoleLogger.log(
            ConsoleLevel.INFO,
            "API",
            "Authorization: Bearer ${fullKeys[0]} key=${fullKeys[1]} aistudio=${fullKeys[2]} " +
                "arena=${fullKeys[3]} orca=${fullKeys[4]}"
        )
        val message = AppConsoleLogger.entries.value.single().message
        fullKeys.forEach { key ->
            assertFalse("full key must never appear: $key", message.contains(key))
        }
        assertTrue(message.contains("sk-***1234"))
        assertTrue(message.contains("oc_sk_***5678"))
        assertTrue(message.contains("AQ.***9999"))
        assertTrue(message.contains("sk-***2222"))
        assertTrue(message.contains("sk-orca-***3333"))
        assertTrue(message.contains("***"))
    }

    @Test
    fun `ring buffer keeps only the latest three hundred lines with timestamp level and tag`() {
        repeat(305) { index ->
            AppConsoleLogger.error("DISKUSI", "line-$index", now = 1_700_000_000_000L + index)
        }
        val entries = AppConsoleLogger.entries.value
        assertEquals(300, entries.size)
        assertEquals("line-5", entries.first().message)
        assertEquals("line-304", entries.last().message)
        assertEquals(ConsoleLevel.ERROR, entries.last().level)
        assertEquals("DISKUSI", entries.last().tag)
        assertTrue(Regex("^\\d{2}:\\d{2}:\\d{2}\\.\\d{3} ERROR \\[DISKUSI\\] line-304$").matches(entries.last().format()))

        AppConsoleLogger.clear()
        assertTrue(AppConsoleLogger.entries.value.isEmpty())
    }

    @Test
    fun `level filter separates all lines from warning and error lines`() {
        AppConsoleLogger.info("SSE", "info line")
        AppConsoleLogger.warn("ROUTER", "warn line")
        AppConsoleLogger.error("API", "error line")
        val all = AppConsoleLogger.entries.value
        assertEquals(3, AppConsoleLogger.filtered(all, ConsoleFilter.ALL).size)
        val errors = AppConsoleLogger.filtered(all, ConsoleFilter.ERROR)
        assertEquals(2, errors.size)
        assertTrue(errors.none { it.level == ConsoleLevel.INFO })
        assertTrue(errors.any { it.level == ConsoleLevel.WARN })
        assertTrue(errors.any { it.level == ConsoleLevel.ERROR })
    }
}
