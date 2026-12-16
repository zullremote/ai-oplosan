package ai.bayurizki.oplosan.ui.screens

import ai.bayurizki.oplosan.data.SessionEntity
import ai.bayurizki.oplosan.data.SessionType

/** One primary navigation destination in the history drawer. */
data class DrawerDestination(
    val sessionType: String,
    val label: String,
    val subtitle: String
)

/** Pure navigation model for the two dedicated screens: Chat AI and Diskusi AI. */
object DrawerNavigation {
    val DESTINATIONS: List<DrawerDestination> = listOf(
        DrawerDestination(
            sessionType = SessionType.CHAT,
            label = "Chat AI",
            subtitle = "Oplosan & Arena Pro"
        ),
        DrawerDestination(
            sessionType = SessionType.DISKUSI,
            label = "Diskusi AI",
            subtitle = "Panel Multi-Agent"
        )
    )

    fun destinations(): List<DrawerDestination> = DESTINATIONS

    fun selected(currentSessionType: String): String = SessionType.normalize(currentSessionType)

    /** Returns only the history that belongs to the active screen. */
    fun sessionsFor(
        screenType: String,
        chatSessions: List<SessionEntity>,
        discussionSessions: List<SessionEntity>
    ): List<SessionEntity> = if (SessionType.normalize(screenType) == SessionType.DISKUSI) {
        discussionSessions.filter { it.sessionType == SessionType.DISKUSI }
    } else {
        chatSessions.filter { it.sessionType == SessionType.CHAT }
    }

    fun historyTitle(screenType: String): String =
        if (SessionType.normalize(screenType) == SessionType.DISKUSI) "RIWAYAT DISKUSI" else "RIWAYAT CHAT"

    fun newSessionLabel(screenType: String): String =
        if (SessionType.normalize(screenType) == SessionType.DISKUSI) "Diskusi Baru" else "Percakapan Baru"
}
