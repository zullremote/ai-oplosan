package ai.bayurizki.oplosan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ai.bayurizki.oplosan.ui.theme.OplosanBlue
import ai.bayurizki.oplosan.ui.theme.OplosanWhite

/**
 * Pure scroll-follow state used by both chat screens. Auto-follow only happens when the reader is
 * already at the bottom (or immediately after sending their own message); otherwise new AI replies
 * accumulate in [unreadNewMessages].
 */
data class ChatScrollState(
    val isAtBottom: Boolean = true,
    val unreadNewMessages: Int = 0
) {
    fun withAtBottom(atBottom: Boolean): ChatScrollState =
        if (atBottom) {
            copy(isAtBottom = true, unreadNewMessages = 0)
        } else {
            copy(isAtBottom = false)
        }

    fun onNewReplies(count: Int, atBottom: Boolean): ChatScrollState {
        val safeCount = count.coerceAtLeast(0)
        if (atBottom) return copy(isAtBottom = true, unreadNewMessages = 0)
        return copy(
            isAtBottom = false,
            unreadNewMessages = unreadNewMessages + safeCount
        )
    }

    fun onOwnMessageSent(): ChatScrollState = copy(isAtBottom = true, unreadNewMessages = 0)

    fun onJumpToBottom(): ChatScrollState = ChatScrollState(isAtBottom = true, unreadNewMessages = 0)

    companion object {
        /** `true` only when the final item is fully visible and the user is not scrolling upward. */
        fun computeIsAtBottom(
            lastVisibleIndex: Int,
            totalItems: Int,
            lastVisibleEndOffset: Int,
            viewportEndOffset: Int,
            userScrollingUp: Boolean
        ): Boolean {
            if (totalItems <= 0) return true
            if (userScrollingUp) return false
            return lastVisibleIndex == totalItems - 1 &&
                lastVisibleEndOffset <= viewportEndOffset + 4
        }
    }
}

/**
 * Observes a [LazyListState] with `derivedStateOf` and also tracks whether the user is currently
 * scrolling upward so manual reading upward disables auto-scroll immediately.
 */
@Composable
fun rememberIsAtBottom(listState: LazyListState): State<Boolean> {
    var userScrollingUp by remember(listState) { mutableStateOf(false) }
    LaunchedEffect(listState) {
        var previousIndex = listState.firstVisibleItemIndex
        var previousOffset = listState.firstVisibleItemScrollOffset
        snapshotFlow {
            Triple(
                listState.isScrollInProgress,
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset
            )
        }.collect { (scrolling, index, offset) ->
            if (scrolling) {
                val movedUp = index < previousIndex || (index == previousIndex && offset < previousOffset)
                val movedDown = index > previousIndex || (index == previousIndex && offset > previousOffset)
                if (movedUp) userScrollingUp = true
                if (movedDown) userScrollingUp = false
            } else {
                userScrollingUp = false
            }
            previousIndex = index
            previousOffset = offset
        }
    }
    return remember(listState) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()
            ChatScrollState.computeIsAtBottom(
                lastVisibleIndex = lastVisible?.index ?: -1,
                totalItems = layoutInfo.totalItemsCount,
                lastVisibleEndOffset = lastVisible?.let { it.offset + it.size } ?: 0,
                viewportEndOffset = layoutInfo.viewportEndOffset,
                userScrollingUp = userScrollingUp
            )
        }
    }
}

/** Floating blue pill shown above the input bar while new replies arrive off-screen. */
@Composable
fun NewRepliesBadge(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(100.dp),
        color = OplosanBlue,
        contentColor = OplosanWhite,
        border = BorderStroke(1.dp, OplosanWhite.copy(alpha = 0.22f)),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Gulir ke balasan baru",
                tint = OplosanWhite,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Balasan baru ($count)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = OplosanWhite,
                maxLines = 1
            )
        }
    }
}
