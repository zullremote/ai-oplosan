package ai.bayurizki.oplosan.network

import ai.bayurizki.oplosan.data.Persona
import ai.bayurizki.oplosan.data.PersonaDefaults

/**
 * Inserts the active persona's system instruction at index 0 of the messages array.
 * The Default (Netral) persona never adds a system message.
 */
object PersonaPrompting {
    const val SYSTEM_ROLE = "system"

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
}
