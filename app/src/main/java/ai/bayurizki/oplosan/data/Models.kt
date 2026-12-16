package ai.bayurizki.oplosan.data

/** Routing modes exposed in the top toolbar. */
enum class RoutingMode {
    OPLOSAN,
    ARENA_PRO,
    DISKUSI
}

/** Session kinds shown separately in the history drawer. */
object SessionType {
    const val CHAT = "CHAT"
    const val DISKUSI = "DISKUSI"

    val ALL: List<String> = listOf(CHAT, DISKUSI)

    /** Unknown or legacy values safely fall back to a regular chat session. */
    fun normalize(type: String?): String = if (type == DISKUSI) DISKUSI else CHAT

    fun isDiscussion(type: String?): Boolean = normalize(type) == DISKUSI
}

/** Shared formatting helpers for Diskusi AI participant labels. */
object DiscussionFormat {
    const val HEADER_SEPARATOR = "\u2022"

    /**
     * WhatsApp-style in-bubble header. In Tongkrongan mode the participant role is included:
     * `<Label Provider> (Si Receh) • <Model ID>`; Panel Serius uses `<Label Provider> • <Model ID>`.
     */
    fun header(label: String, model: String, roleLabel: String? = null): String {
        val speaker = if (roleLabel.isNullOrBlank()) label else "$label ($roleLabel)"
        return "$speaker $HEADER_SEPARATOR $model"
    }
}

/** Diskusi AI conversation style. Tongkrongan is the default casual group-chat mode. */
enum class DiscussionStyle(val label: String) {
    TONGKRONGAN("Tongkrongan"),
    PANEL_SERIUS("Panel Serius")
}

/** Automatic casual roles assigned by active participant order in Tongkrongan mode. */
enum class TongkronganRole(val label: String, val description: String) {
    SI_RECEH("Si Receh", "suka bercanda, plesetan ringan, santai"),
    TIM_GAS("Tim Gas", "selalu dukung ide, antusias, optimis"),
    TIM_MENDING_ENGGAK("Tim Mending Enggak", "skeptis, kontra, cari celah malasnya"),
    TUKANG_ROAST("Tukang Roast", "nyelekit, sarkas halus, suka meledek pendapat sebelumnya"),
    SI_KOMPOR("Si Kompor", "suka manas-manasin dan ngadu argumen antar-peserta lain");

    companion object {
        /** 1: Si Receh, 2: Tim Gas, 3: Tim Mending Enggak, 4: Tukang Roast, 5+: Si Kompor. */
        fun forParticipantIndex(index: Int): TongkronganRole = when (index.coerceAtLeast(0)) {
            0 -> SI_RECEH
            1 -> TIM_GAS
            2 -> TIM_MENDING_ENGGAK
            3 -> TUKANG_ROAST
            else -> SI_KOMPOR
        }
    }
}

/** Pure UI/ViewModel state for the Diskusi AI settings sheet. */
data class DiscussionSettingsState(
    val style: DiscussionStyle = DiscussionStyle.TONGKRONGAN,
    val rounds: Int = DEFAULT_ROUNDS,
    val excludedParticipantIds: Set<String> = emptySet()
) {
    fun withStyle(style: DiscussionStyle): DiscussionSettingsState = copy(style = style)

    fun withRounds(rounds: Int): DiscussionSettingsState =
        if (rounds in ROUND_OPTIONS) copy(rounds = rounds) else this

    fun toggleParticipant(id: String): DiscussionSettingsState = copy(
        excludedParticipantIds = if (id in excludedParticipantIds) {
            excludedParticipantIds - id
        } else {
            excludedParticipantIds + id
        }
    )

    fun isSelected(id: String): Boolean = id !in excludedParticipantIds

    fun activeCount(totalReady: Int): Int =
        (totalReady - excludedParticipantIds.size).coerceAtLeast(0)

    /** TopBar subtitle summary, e.g. `Tongkrongan • 4 Peserta • 1 Ronde`. */
    fun summary(activeCount: Int): String =
        "${style.label} $SUMMARY_SEPARATOR $activeCount Peserta $SUMMARY_SEPARATOR $rounds Ronde"

    companion object {
        const val DEFAULT_ROUNDS = 1
        val ROUND_OPTIONS: List<Int> = listOf(1, 2, 3)
        private const val SUMMARY_SEPARATOR = "\u2022"
    }
}

/** Theme preference persisted in [SettingsStore]. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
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
/** One active participant in a group discussion, using a verified provider slot. */
data class DiscussionParticipant(
    val slot: ProviderSlot,
    val model: String
) {
    /** Transcript label used in payload history: `<Label Provider> - <Model ID>`. */
    val badgeLabel: String get() = "${slot.label} - $model"

    /** WhatsApp-style bubble header: `<Label Provider> • <Model ID>`. */
    val headerLabel: String get() = DiscussionFormat.header(slot.label, model)
}

/** One quoted message target for the Diskusi AI reply preview and targeted turn. */
data class DiscussionReplyTarget(
    val messageId: String,
    val senderName: String,
    val snippet: String,
    val providerId: String? = null,
    val providerLabel: String? = null,
    val model: String? = null
)

/** Auto-complete option shown when the user types `@` in the Diskusi AI input. */
data class DiscussionMentionOption(
    val label: String,
    val roleLabel: String?,
    val model: String,
    val mentionText: String
)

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
    val arenaModel: String = ArenaModels.DEFAULT_ID,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val updateEndpoint: String = UpdateDefaults.DEFAULT_ENDPOINT,
    val personas: List<Persona> = PersonaDefaults.builtIns(),
    val activePersonaId: String = PersonaDefaults.DEFAULT_ID,
    val chatBackgroundPreset: String = ChatBackgrounds.DEFAULT_ID,
    val chatBackgroundImagePath: String? = null
) {
    /** Returns the active persona, falling back to Default (Netral) if it was removed. */
    fun activePersona(): Persona =
        personas.firstOrNull { it.id == activePersonaId }
            ?: personas.firstOrNull { it.id == PersonaDefaults.DEFAULT_ID }
            ?: PersonaDefaults.defaultPersona()
}

/** AI character / persona with optional system instruction. */
data class Persona(
    val id: String,
    val name: String,
    val description: String,
    val systemPrompt: String,
    val builtIn: Boolean = false
)

data class PersonaDraft(
    val name: String,
    val description: String,
    val systemPrompt: String
)

object PersonaDefaults {
    const val DEFAULT_ID = "default"
    const val TECHNICAL_ID = "technical"
    const val CONCISE_ID = "concise"

    val BUILT_IN_IDS: Set<String> = setOf(DEFAULT_ID, TECHNICAL_ID, CONCISE_ID)

    fun defaultPersona(): Persona = builtIns().first()

    fun builtIns(): List<Persona> = listOf(
        Persona(
            id = DEFAULT_ID,
            name = "Default (Netral)",
            description = "Tanpa instruksi tambahan.",
            systemPrompt = "",
            builtIn = true
        ),
        Persona(
            id = TECHNICAL_ID,
            name = "Teknisi & Kode",
            description = "Jawaban langsung ke inti teknis, kode bersih, tanpa basa-basi.",
            systemPrompt = "Anda adalah teknisi perangkat lunak senior. Jawab langsung ke inti teknis, " +
                "berikan kode yang bersih, idiomatis, dan siap pakai. Hindari basa-basi, pengulangan, " +
                "dan kalimat pembuka yang tidak perlu. Jika ada risiko atau asumsi penting, sebutkan " +
                "secara singkat bersama solusinya.",
            builtIn = true
        ),
        Persona(
            id = CONCISE_ID,
            name = "Ringkas & Padat",
            description = "Jawaban singkat terstruktur dalam poin-poin inti.",
            systemPrompt = "Berikan jawaban yang singkat dan padat. Susun dalam poin-poin inti yang " +
                "terstruktur, hindari paragraf panjang dan pengulangan. Langsung sampaikan informasi " +
                "paling penting terlebih dahulu.",
            builtIn = true
        )
    )
}

object UpdateDefaults {
    const val GITHUB_OWNER = "zullremote"
    const val GITHUB_REPO = "ai-oplosan"
    const val DEFAULT_ENDPOINT = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val APK_ASSET_SUFFIX = "-release.apk"
}

data class ChatBackgroundPreset(val id: String, val label: String)

/** Built-in chat wallpaper presets. A custom image (if set) overrides the active preset. */
object ChatBackgrounds {
    const val DEFAULT_ID = "default"
    const val BLUE_ID = "blue"
    const val RED_ID = "red"
    const val AMBER_ID = "amber"
    const val DOTS_ID = "dots"

    val PRESETS: List<ChatBackgroundPreset> = listOf(
        ChatBackgroundPreset(DEFAULT_ID, "Default"),
        ChatBackgroundPreset(BLUE_ID, "Biru"),
        ChatBackgroundPreset(RED_ID, "Merah"),
        ChatBackgroundPreset(AMBER_ID, "Amber"),
        ChatBackgroundPreset(DOTS_ID, "Titik Biru")
    )

    fun isValid(id: String): Boolean = PRESETS.any { it.id == id }

    fun find(id: String): ChatBackgroundPreset = PRESETS.firstOrNull { it.id == id } ?: PRESETS.first()
}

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
