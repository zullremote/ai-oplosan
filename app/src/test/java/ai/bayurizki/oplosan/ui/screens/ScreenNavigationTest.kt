package ai.bayurizki.oplosan.ui.screens

import ai.bayurizki.oplosan.data.DiscussionSettingsState
import ai.bayurizki.oplosan.data.DiscussionStyle
import ai.bayurizki.oplosan.data.SessionEntity
import ai.bayurizki.oplosan.data.SessionType
import ai.bayurizki.oplosan.ui.theme.DiscussionParticipantStyle
import ai.bayurizki.oplosan.ui.theme.ParticipantAccent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenNavigationTest {

    private fun session(id: String, type: String) = SessionEntity(
        id = id,
        title = "Title $id",
        createdAt = 1L,
        updatedAt = 2L,
        sessionType = type
    )

    @Test
    fun `drawer exposes exactly two dedicated navigation destinations`() {
        val destinations = DrawerNavigation.destinations()
        assertEquals(2, destinations.size)
        assertEquals(listOf("Chat AI", "Diskusi AI"), destinations.map { it.label })
        assertEquals(
            listOf(SessionType.CHAT, SessionType.DISKUSI),
            destinations.map { it.sessionType }
        )
        assertEquals("Oplosan & Arena Pro", destinations[0].subtitle)
        assertEquals("Panel Multi-Agent", destinations[1].subtitle)
    }

    @Test
    fun `history queries are separated by session type for each screen`() {
        val chatA = session("c1", SessionType.CHAT)
        val chatB = session("c2", SessionType.CHAT)
        val discussion = session("d1", SessionType.DISKUSI)

        assertEquals(
            listOf(chatA, chatB),
            DrawerNavigation.sessionsFor(SessionType.CHAT, listOf(chatA, chatB), listOf(discussion))
        )
        assertEquals(
            listOf(discussion),
            DrawerNavigation.sessionsFor(SessionType.DISKUSI, listOf(chatA, chatB), listOf(discussion))
        )
        // Even if a caller passes mixed lists, only the matching type survives.
        assertEquals(
            listOf(chatA),
            DrawerNavigation.sessionsFor(SessionType.CHAT, listOf(chatA, discussion), listOf(chatB))
        )
        assertEquals(
            listOf(discussion),
            DrawerNavigation.sessionsFor(SessionType.DISKUSI, listOf(discussion), listOf(discussion, chatA))
        )
    }

    @Test
    fun `screen titles and legacy session type fall back consistently`() {
        assertEquals("RIWAYAT CHAT", DrawerNavigation.historyTitle(SessionType.CHAT))
        assertEquals("RIWAYAT DISKUSI", DrawerNavigation.historyTitle(SessionType.DISKUSI))
        assertEquals("Percakapan Baru", DrawerNavigation.newSessionLabel(SessionType.CHAT))
        assertEquals("Diskusi Baru", DrawerNavigation.newSessionLabel(SessionType.DISKUSI))

        assertEquals(SessionType.CHAT, SessionType.normalize(null))
        assertEquals(SessionType.CHAT, SessionType.normalize("unknown"))
        assertEquals(SessionType.CHAT, SessionType.normalize("CHAT"))
        assertEquals(SessionType.DISKUSI, SessionType.normalize("DISKUSI"))
        assertTrue(SessionType.isDiscussion("DISKUSI"))
        assertEquals(SessionType.CHAT, DrawerNavigation.selected("legacy"))
    }

    @Test
    fun `participant palette keeps five consistent named accents`() {
        assertEquals(
            listOf("Biru", "Amber", "Merah", "Emerald", "Ungu"),
            ParticipantAccent.entries.map { it.displayName }
        )
        val key = DiscussionParticipantStyle.keyFor("gemini", "Google Gemini", "gemini-3.8-flash")
        assertEquals("gemini", key)
        assertEquals(
            DiscussionParticipantStyle.accentFor(key),
            DiscussionParticipantStyle.accentFor(key)
        )
        assertEquals(
            "Google Gemini",
            DiscussionParticipantStyle.keyFor("", "Google Gemini", "gemini-3.8-flash")
        )
        assertNotEquals(
            DiscussionParticipantStyle.accentFor("provider-key-a"),
            DiscussionParticipantStyle.accentFor("provider-key-b").takeIf {
                DiscussionParticipantStyle.accentFor("provider-key-a") == it
            } ?: ParticipantAccent.entries.first { it != DiscussionParticipantStyle.accentFor("provider-key-a") }
        )
        // Ensure all accent entries are reachable deterministically.
        val reached = (0 until 200).map { DiscussionParticipantStyle.accentFor("participant-$it") }.toSet()
        assertEquals(ParticipantAccent.entries.toSet(), reached)
    }

    @Test
    fun `discussion settings state defaults to tongkrongan and updates style rounds participants`() {
        val initial = DiscussionSettingsState()
        assertEquals(DiscussionStyle.TONGKRONGAN, initial.style)
        assertEquals(1, initial.rounds)
        assertTrue(initial.excludedParticipantIds.isEmpty())
        assertEquals("Tongkrongan \u2022 4 Peserta \u2022 1 Ronde", initial.summary(4))

        val serious = initial.withStyle(DiscussionStyle.PANEL_SERIUS).withRounds(2)
        assertEquals(DiscussionStyle.PANEL_SERIUS, serious.style)
        assertEquals(2, serious.rounds)
        assertEquals("Panel Serius \u2022 3 Peserta \u2022 2 Ronde", serious.summary(3))

        // Invalid round options are ignored.
        assertEquals(1, initial.withRounds(0).rounds)
        assertEquals(1, initial.withRounds(4).rounds)
        assertEquals(3, initial.withRounds(3).rounds)

        val toggled = initial.toggleParticipant("gemini").toggleParticipant("arena_2")
        assertTrue(toggled.excludedParticipantIds.containsAll(listOf("gemini", "arena_2")))
        assertTrue(toggled.isSelected("opencode"))
        assertEquals(4, toggled.activeCount(6))
        assertEquals("Tongkrongan \u2022 4 Peserta \u2022 1 Ronde", toggled.withStyle(DiscussionStyle.TONGKRONGAN).summary(toggled.activeCount(6)))
        val restored = toggled.toggleParticipant("gemini").toggleParticipant("arena_2")
        assertTrue(restored.excludedParticipantIds.isEmpty())
        assertTrue(restored.isSelected("gemini"))
    }
}
