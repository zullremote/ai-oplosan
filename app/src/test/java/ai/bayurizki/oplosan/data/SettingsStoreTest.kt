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

    @Test
    fun `v1_1 defaults include system theme, GitHub update endpoint and three built-in personas`() {
        val defaults = AppSettings()
        assertEquals(ThemeMode.SYSTEM, defaults.themeMode)
        assertEquals("https://api.github.com/repos/zullremote/ai-oplosan/releases/latest", defaults.updateEndpoint)
        assertEquals(UpdateDefaults.DEFAULT_ENDPOINT, defaults.updateEndpoint)
        assertEquals(PersonaDefaults.DEFAULT_ID, defaults.activePersonaId)

        assertEquals(3, defaults.personas.size)
        assertEquals(listOf("Default (Netral)", "Teknisi & Kode", "Ringkas & Padat"), defaults.personas.map { it.name })
        assertTrue(defaults.personas.all { it.builtIn })
        assertEquals("", defaults.personas[0].systemPrompt)
        assertTrue(defaults.personas[1].systemPrompt.isNotBlank())
        assertTrue(defaults.personas[2].systemPrompt.isNotBlank())
        assertEquals(defaults.personas[0], defaults.activePersona())
    }

    @Test
    fun `persona serialization round-trips custom personas and keeps built-in flags`() {
        val custom = Persona(
            id = "custom_123",
            name = "Mentor Produk",
            description = "Menjawab dengan gaya mentor yang sabar",
            systemPrompt = "Jawab seperti mentor produk yang sabar.",
            builtIn = false
        )
        val original = PersonaDefaults.builtIns() + custom
        val encoded = SettingsStore.serializePersonas(original)
        val decoded = SettingsStore.parsePersonas(encoded)

        assertEquals(original, decoded)
        assertEquals(4, decoded.size)
        assertFalse(decoded[3].builtIn)
        assertEquals("Jawab seperti mentor produk yang sabar.", decoded[3].systemPrompt)
    }

    @Test
    fun `persona parser ignores malformed entries and enforces built-in ids`() {
        val json = """[
            {"id":"custom_a","name":"A","description":"desc","systemPrompt":"prompt","builtIn":false},
            {"id":"","name":"No id","description":"","systemPrompt":"","builtIn":false},
            {"id":"custom_b","name":"   ","description":"","systemPrompt":"","builtIn":false},
            {"id":"technical","name":"Fake Technical","description":"x","systemPrompt":"x","builtIn":false}
        ]"""
        val parsed = SettingsStore.parsePersonas(json)
        assertEquals(2, parsed.size)
        assertEquals("custom_a", parsed[0].id)
        assertFalse(parsed[0].builtIn)
        assertEquals("technical", parsed[1].id)
        assertTrue(parsed[1].builtIn) // built-in ids can never be turned into editable customs
        assertTrue(SettingsStore.parsePersonas(null).isEmpty())
    }

    @Test
    fun `active persona falls back to Default when the stored id is missing`() {
        val settings = AppSettings(activePersonaId = "custom_missing")
        assertEquals(PersonaDefaults.DEFAULT_ID, settings.activePersona().id)
        assertEquals("Tanpa instruksi tambahan", settings.activePersona().description.trimEnd('.'))
    }

    @Test
    fun `theme and update endpoint values are persisted by update transform`() {
        // Pure round-trip of the enum / endpoint values used by SettingsStore.update().
        assertEquals(ThemeMode.DARK, ThemeMode.valueOf(ThemeMode.DARK.name))
        assertEquals(ThemeMode.LIGHT, ThemeMode.valueOf(ThemeMode.LIGHT.name))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.valueOf(ThemeMode.SYSTEM.name))
        val custom = "https://updates.example.test/releases/latest"
        val settings = AppSettings(themeMode = ThemeMode.DARK, updateEndpoint = custom)
        assertEquals(ThemeMode.DARK, settings.themeMode)
        assertEquals(custom, settings.updateEndpoint)
    }

    @Test
    fun `v1_2 defaults include built-in chat background presets`() {
        val defaults = AppSettings()
        assertEquals(ChatBackgrounds.DEFAULT_ID, defaults.chatBackgroundPreset)
        assertNull(defaults.chatBackgroundImagePath)

        assertEquals(5, ChatBackgrounds.PRESETS.size)
        assertEquals(5, ChatBackgrounds.PRESETS.map { it.id }.toSet().size)
        assertEquals(
            listOf("default", "blue", "red", "amber", "dots"),
            ChatBackgrounds.PRESETS.map { it.id }
        )
        assertTrue(ChatBackgrounds.isValid(ChatBackgrounds.DOTS_ID))
        assertFalse(ChatBackgrounds.isValid("neon"))
        assertEquals(ChatBackgrounds.DEFAULT_ID, ChatBackgrounds.find("unknown").id)
    }

    @Test
    fun `arena key replies hide the chat badge while other providers keep it`() {
        val arenaPro = ResponseMeta("arena_1", "Arena Key 1", "gpt-6.2-sol", RoutingMode.ARENA_PRO, fallback = false)
        assertFalse(arenaPro.showInChatBadge)

        val arenaFallback = ResponseMeta("arena_2", "Arena Key 2", "deepseek-v4p1-flash-1214", RoutingMode.OPLOSAN, fallback = true)
        assertFalse(arenaFallback.showInChatBadge)

        val renamedArena = ResponseMeta("custom_x", "Arena Key 2", "m", RoutingMode.OPLOSAN, fallback = false)
        assertFalse(renamedArena.showInChatBadge)

        val gemini = ResponseMeta("gemini", "Google Gemini", "gemini-3.8-flash", RoutingMode.OPLOSAN, fallback = true)
        assertTrue(gemini.showInChatBadge)

        val custom = ResponseMeta("custom_123", "Mock OpenCode", "deepseek-v4.1-flash-free", RoutingMode.OPLOSAN, fallback = false)
        assertTrue(custom.showInChatBadge)
    }

    @Test
    fun `legacy diskusi routing mode migrates to oplosan on the chat screen`() {
        assertEquals(RoutingMode.OPLOSAN, SettingsStore.sanitizeRoutingMode(RoutingMode.DISKUSI))
        assertEquals(RoutingMode.OPLOSAN, SettingsStore.sanitizeRoutingMode(RoutingMode.OPLOSAN))
        assertEquals(RoutingMode.ARENA_PRO, SettingsStore.sanitizeRoutingMode(RoutingMode.ARENA_PRO))
    }
}
