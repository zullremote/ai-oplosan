package ai.bayurizki.oplosan.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatScrollStateTest {

    @Test
    fun `isAtBottom requires last item fully visible and no upward scroll`() {
        assertTrue(ChatScrollState.computeIsAtBottom(4, 5, 980, 1000, false))
        assertTrue(ChatScrollState.computeIsAtBottom(4, 5, 1004, 1000, false))
        assertFalse(ChatScrollState.computeIsAtBottom(3, 5, 900, 1000, false))
        assertFalse(ChatScrollState.computeIsAtBottom(4, 5, 1005, 1000, false))
        assertFalse(ChatScrollState.computeIsAtBottom(4, 5, 980, 1000, userScrollingUp = true))
        assertTrue(ChatScrollState.computeIsAtBottom(-1, 0, 0, 1000, false))
    }

    @Test
    fun `unread replies only increment while reading above the latest message`() {
        var state = ChatScrollState()
        assertTrue(state.isAtBottom)
        assertEquals(0, state.unreadNewMessages)

        state = state.onNewReplies(1, atBottom = true)
        assertEquals(0, state.unreadNewMessages)

        state = state.withAtBottom(false)
        assertFalse(state.isAtBottom)
        state = state.onNewReplies(2, atBottom = false)
        assertEquals(2, state.unreadNewMessages)
        state = state.onNewReplies(1, atBottom = false)
        assertEquals(3, state.unreadNewMessages)
        // Further scrolling up keeps the unread counter intact.
        state = state.withAtBottom(false)
        assertEquals(3, state.unreadNewMessages)

        // Returning to bottom or tapping the floating badge clears the counter.
        state = state.withAtBottom(true)
        assertEquals(0, state.unreadNewMessages)
        assertEquals(0, state.onNewReplies(5, atBottom = false).onJumpToBottom().unreadNewMessages)
    }

    @Test
    fun `sending own message resets unread and forces follow to bottom`() {
        val away = ChatScrollState(isAtBottom = false, unreadNewMessages = 4)
        val afterSend = away.onOwnMessageSent()
        assertTrue(afterSend.isAtBottom)
        assertEquals(0, afterSend.unreadNewMessages)
    }
}
