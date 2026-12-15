package ai.bayurizki.oplosan.data

/** Routing modes exposed in the top toolbar. */
enum class RoutingMode {
    OPLOSAN,
    ARENA_PRO
}

/** Provider groups. Priority is always defined by the order of [AppSettings.providers]. */
enum class ProviderGroup {
    FREE,
    ARENA,
    CUSTOM
}

/**
 * One provider slot in the waterfall.
 *
 * @param builtIn built-in slots (Google Gemini, OpenRouter, OpenCode, Arena 1-3) cannot be deleted.
 * @param group FREE for the first three free slots, ARENA for the three Arena keys, CUSTOM otherwise.
 */
data class ProviderSlot(
    val id: String,
    val label: String,
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val enabled: Boolean = true,
    val builtIn: Boolean = true,
    val group: ProviderGroup = ProviderGroup.CUSTOM
) {
    /** Built-in slots need a key; custom slots may point at a local keyless server. */
    val needsApiKey: Boolean get() = builtIn

    val isConfigured: Boolean get() = apiKey.isNotBlank() || !needsApiKey

    val isEligible: Boolean get() = enabled && isConfigured
}

data class AppSettings(
    val providers: List<ProviderSlot> = ProviderDefaults.defaultProviders(),
    val routingMode: RoutingMode = RoutingMode.OPLOSAN,
    val arenaModel: String = ArenaModels.DEFAULT_ID
)

/** Editable fields from the provider editor dialog. */
data class ProviderDraft(
    val label: String,
    val baseUrl: String,
    val apiKey: String,
    val model: String
)

object ArenaModels {
    const val DEFAULT_ID = "deepseek-v4p1-flash-1214"

    val ALL: List<ArenaModelOption> = listOf(
        ArenaModelOption(
            id = "deepseek-v4p1-flash-1214",
            name = "DeepSeek V4.1 Flash",
            description = "Cepat dan hemat untuk tugas harian"
        ),
        ArenaModelOption(
            id = "claude-sonnet-5-5",
            name = "Claude Sonnet 5.5",
            description = "Penalaran panjang dan penulisan"
        ),
        ArenaModelOption(
            id = "gpt-6.2-sol",
            name = "GPT-6.2 Sol",
            description = "Serbaguna untuk analisis kompleks"
        ),
        ArenaModelOption(
            id = "gemini-4-neon",
            name = "Gemini 4 Neon",
            description = "Multimodal dan konteks besar"
        )
    )

    val IDS: List<String> = ALL.map { it.id }

    fun find(id: String): ArenaModelOption = ALL.firstOrNull { it.id == id } ?: ALL.first()
}

data class ArenaModelOption(
    val id: String,
    val name: String,
    val description: String
)

object ProviderDefaults {
    const val GEMINI_ID = "gemini"
    const val OPENROUTER_ID = "openrouter"
    const val OPENCODE_ID = "opencode"
    const val ARENA_1_ID = "arena_1"
    const val ARENA_2_ID = "arena_2"
    const val ARENA_3_ID = "arena_3"

    const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/openai"
    const val OPENROUTER_BASE_URL = "https://openrouter.ai/api/v1"
    const val OPENCODE_BASE_URL = "https://opencode.ai/zen/v1"
    const val ARENA_BASE_URL = "https://api.arena.ai/v1"

    const val GEMINI_MODEL = "gemini-3.8-flash"
    const val OPENROUTER_MODEL = "openrouter/free"
    const val OPENCODE_MODEL = "deepseek-v4.1-flash-free"
    const val ARENA_MODEL = "deepseek-v4p1-flash-1214"

    val ARENA_IDS: Set<String> = setOf(ARENA_1_ID, ARENA_2_ID, ARENA_3_ID)

    fun defaultProviders(): List<ProviderSlot> = listOf(
        ProviderSlot(
            id = GEMINI_ID,
            label = "Google Gemini",
            baseUrl = GEMINI_BASE_URL,
            apiKey = "",
            model = GEMINI_MODEL,
            group = ProviderGroup.FREE
        ),
        ProviderSlot(
            id = OPENROUTER_ID,
            label = "OpenRouter Free",
            baseUrl = OPENROUTER_BASE_URL,
            apiKey = "",
            model = OPENROUTER_MODEL,
            group = ProviderGroup.FREE
        ),
        ProviderSlot(
            id = OPENCODE_ID,
            label = "OpenCode Free",
            baseUrl = OPENCODE_BASE_URL,
            apiKey = "",
            model = OPENCODE_MODEL,
            group = ProviderGroup.FREE
        ),
        ProviderSlot(
            id = ARENA_1_ID,
            label = "Arena Key 1",
            baseUrl = ARENA_BASE_URL,
            apiKey = "",
            model = ARENA_MODEL,
            group = ProviderGroup.ARENA
        ),
        ProviderSlot(
            id = ARENA_2_ID,
            label = "Arena Key 2",
            baseUrl = ARENA_BASE_URL,
            apiKey = "",
            model = ARENA_MODEL,
            group = ProviderGroup.ARENA
        ),
        ProviderSlot(
            id = ARENA_3_ID,
            label = "Arena Key 3",
            baseUrl = ARENA_BASE_URL,
            apiKey = "",
            model = ARENA_MODEL,
            group = ProviderGroup.ARENA
        )
    )

    fun isArenaSlot(slot: ProviderSlot): Boolean = slot.builtIn && slot.group == ProviderGroup.ARENA
}
