package ai.bayurizki.oplosan.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsStoreTest {

    @Test
    fun `default waterfall matches the six specified slots in priority order`() {
        val defaults = ProviderDefaults.defaultProviders()
        assertEquals(6, defaults.size)

        assertEquals(
            listOf(
                "Google Gemini",
                "OpenRouter Free",
                "OpenCode Free",
                "Arena Key 1",
                "Arena Key 2",
                "Arena Key 3"
            ),
            defaults.map { it.label }
        )
        assertEquals(
            listOf(
                "https://generativelanguage.googleapis.com/v1beta/openai",
                "https://openrouter.ai/api/v1",
                "https://opencode.ai/zen/v1",
                "https://api.arena.ai/v1",
                "https://api.arena.ai/v1",
                "https://api.arena.ai/v1"
            ),
            defaults.map { it.baseUrl }
        )
        assertEquals(
            listOf(
                "gemini-3.8-flash",
                "openrouter/free",
                "deepseek-v4.1-flash-free",
                "deepseek-v4p1-flash-1214",
                "deepseek-v4p1-flash-1214",
                "deepseek-v4p1-flash-1214"
            ),
            defaults.map { it.model }
        )
        assertTrue(defaults.take(3).all { it.group == ProviderGroup.FREE && it.builtIn })
        assertTrue(defaults.drop(3).all { it.group == ProviderGroup.ARENA && it.builtIn })
        assertTrue(defaults.none { it.isEligible }) // no API keys on a fresh install
    }

    @Test
    fun `serialization round-trips order, keys, enabled flag and custom slots`() {
        val original = ProviderDefaults.defaultProviders().mapIndexed { index, slot ->
            when (index) {
                0 -> slot.copy(apiKey = "secret-gemini", enabled = false)
                1 -> slot.copy(label = "OpenRouter Edited", baseUrl = "http://127.0.0.1:8080/v1")
                else -> slot
            }
        } + ProviderSlot(
            id = "custom_abc",
            label = "Server Lokal",
            baseUrl = "http://127.0.0.1:11434/v1",
            apiKey = "",
            model = "llama-local",
            enabled = true,
            builtIn = false,
            group = ProviderGroup.CUSTOM
        )

        val encoded = SettingsStore.serializeProviders(original)
        val decoded = SettingsStore.parseProviders(encoded)

        assertEquals(original, decoded)
        assertEquals(7, decoded.size)
        assertFalse(decoded[0].enabled)
        assertEquals("secret-gemini", decoded[0].apiKey)
        assertEquals("Server Lokal", decoded[6].label)
        assertFalse(decoded[6].builtIn)
        assertTrue(decoded[6].isEligible) // custom keyless slots are allowed
    }

    @Test
    fun `missing or blank JSON yields empty list`() {
        assertTrue(SettingsStore.parseProviders(null).isEmpty())
        assertTrue(SettingsStore.parseProviders("").isEmpty())
        assertTrue(SettingsStore.parseProviders("[]").isEmpty())
    }

    @Test
    fun `custom slot group is always forced to CUSTOM even if stored otherwise`() {
        val json = """[{"id":"custom_x","label":"X","baseUrl":"https://x.test/v1","apiKey":"k","model":"m","enabled":true,"builtIn":false,"group":"ARENA"}]"""
        val parsed = SettingsStore.parseProviders(json).single()
        assertEquals(ProviderGroup.CUSTOM, parsed.group)
    }

    @Test
    fun `Arena model pool contains the four specified model ids`() {
        assertEquals(
            listOf("deepseek-v4p1-flash-1214", "claude-sonnet-5-5", "gpt-6.2-sol", "gemini-4-neon"),
            ArenaModels.IDS
        )
        assertEquals(ArenaModels.DEFAULT_ID, ArenaModels.find("unknown-model").id)
    }

    @Test
    fun `session titles are derived from first message or attachments`() {
        assertEquals("Analisis Gambar", ChatRepository.buildTitle("   ", hasAttachments = true))
        assertEquals("Percakapan Baru", ChatRepository.buildTitle("", hasAttachments = false))
        assertEquals("Halo dunia", ChatRepository.buildTitle("  Halo \n  dunia ", hasAttachments = false))

        val longTitle = ChatRepository.buildTitle("a".repeat(80), hasAttachments = false)
        assertEquals(47, longTitle.length) // 44 characters + "..."
        assertTrue(longTitle.endsWith("..."))
    }

    @Test
    fun `attachment JSON helpers ignore blank paths and survive bad input`() {
        val encoded = ChatRepository.encodeAttachments(listOf("/a.jpg", "/b.jpg"))
        assertEquals(listOf("/a.jpg", "/b.jpg"), ChatRepository.parseAttachments(encoded))
        assertTrue(ChatRepository.parseAttachments("not-json").isEmpty())
        assertTrue(ChatRepository.parseAttachments(null).isEmpty())
        assertNull(ChatRepository.parseAttachments("[]").firstOrNull())
    }
}
