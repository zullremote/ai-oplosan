package ai.bayurizki.oplosan.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Consistent accent choices for Diskusi AI participant names in message bubbles. */
enum class ParticipantAccent(val displayName: String) {
    BLUE("Biru"),
    AMBER("Amber"),
    RED("Merah"),
    EMERALD("Emerald"),
    PURPLE("Ungu")
}

object DiscussionParticipantStyle {
    val ACCENTS: List<ParticipantAccent> = ParticipantAccent.entries

    fun keyFor(providerId: String?, providerLabel: String?, model: String?): String =
        listOf(providerId, providerLabel, model)
            .firstOrNull { !it.isNullOrBlank() }
            ?.trim()
            ?: "participant"

    /** Deterministic mapping so the same participant keeps the same color across messages. */
    fun accentFor(key: String): ParticipantAccent =
        ACCENTS[Math.floorMod(key.hashCode(), ACCENTS.size)]

    @Composable
    fun colorFor(key: String): Color {
        val dark = LocalOplosanPalette.current.background.luminance() < 0.5f
        return when (accentFor(key)) {
            ParticipantAccent.BLUE -> if (dark) Color(0xFF60A5FA) else Color(0xFF1565C0)
            ParticipantAccent.AMBER -> if (dark) Color(0xFFFBBF24) else Color(0xFFB45309)
            ParticipantAccent.RED -> if (dark) Color(0xFFF87171) else Color(0xFFD32F2F)
            ParticipantAccent.EMERALD -> if (dark) Color(0xFF34D399) else Color(0xFF047857)
            ParticipantAccent.PURPLE -> if (dark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
        }
    }
}
