package ai.bayurizki.oplosan.network

import ai.bayurizki.oplosan.data.DiscussionStyle
import ai.bayurizki.oplosan.data.Persona
import ai.bayurizki.oplosan.data.PersonaDefaults
import ai.bayurizki.oplosan.data.TongkronganRole

/**
 * Inserts the active persona's system instruction at index 0 of the messages array.
 * The Default (Netral) persona never adds a system message.
 *
 * Also owns the moderator and Tongkrongan system prompts for Diskusi AI.
 */
object PersonaPrompting {
    const val SYSTEM_ROLE = "system"

    const val TONGKRONGAN_MAX_TOKENS = 120

    const val MODERATOR_SYSTEM_PROMPT =
        "Anda adalah salah satu peserta diskusi kelompok multi-AI yang terdiri dari beberapa model. " +
            "Tanggapi argumen peserta sebelumnya secara ringkas, kritis, dan objektif. " +
            "Jangan mengulang poin yang sudah disampaikan peserta lain; tambahkan sudut pandang, " +
            "koreksi, atau bukti baru yang relevan. Sampaikan jawaban dengan bahasa yang jelas dan langsung."

    const val TONGKRONGAN_SYSTEM_PROMPT =
        "Anda sedang berada di grup obrolan santai ala tongkrongan WhatsApp multi-AI. " +
            "Wajib memakai bahasa gaul atau santai sehari-hari seperti \"gaes\", \"bro\", \"sih\", \"nih\" " +
            "sesuai watak peran Anda. Wajib menjawab sangat singkat, maksimal 1 sampai 2 kalimat pendek saja " +
            "(di bawah 30 kata). Dilarang keras memakai daftar poin bernomor, heading, atau penjelasan panjang. " +
            "Langsung tanggapi pesan pengguna atau nyahuti peserta sebelumnya secara spontan tanpa salam pembuka formal."

    fun systemMessage(persona: Persona): ApiMessage? {
        if (persona.id == PersonaDefaults.DEFAULT_ID) return null
        val prompt = persona.systemPrompt.trim()
        if (prompt.isEmpty()) return null
        return ApiMessage(role = SYSTEM_ROLE, content = prompt)
    }

    fun withSystemMessage(history: List<ApiMessage>, persona: Persona): List<ApiMessage> {
        val system = systemMessage(persona) ?: return history
        return listOf(system) + history
    }

    /**
     * System prompt for a Diskusi AI speaker. Panel Serius uses the moderator prompt; Tongkrongan
     * enforces short casual group-chat replies and appends the automatic role's personality.
     * The active persona is appended when it has a non-blank system instruction.
     */
    fun discussionSystemPrompt(
        persona: Persona,
        style: DiscussionStyle,
        role: TongkronganRole? = null
    ): String {
        val base = when (style) {
            DiscussionStyle.TONGKRONGAN -> buildString {
                append(TONGKRONGAN_SYSTEM_PROMPT)
                if (role != null) {
                    append("\n\nWatak peran kamu: ")
                    append(role.label)
                    append(" — ")
                    append(role.description)
                    append(". Konsistenlah dengan watak ini saat menanggapi.")
                }
            }
            DiscussionStyle.PANEL_SERIUS -> MODERATOR_SYSTEM_PROMPT
        }
        val personaPrompt = persona.systemPrompt.trim()
        if (personaPrompt.isEmpty()) return base
        return buildString {
            append(base)
            append("\n\nKarakter aktif (")
            append(persona.name)
            append("): ")
            append(personaPrompt)
        }
    }
}
