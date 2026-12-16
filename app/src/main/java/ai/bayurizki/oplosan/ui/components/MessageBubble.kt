package ai.bayurizki.oplosan.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.bayurizki.oplosan.data.ChatRepository
import ai.bayurizki.oplosan.data.DiscussionFormat
import ai.bayurizki.oplosan.data.MessageEntity
import ai.bayurizki.oplosan.data.MessageRole
import ai.bayurizki.oplosan.data.MessageStatus
import ai.bayurizki.oplosan.data.ResponseMeta
import ai.bayurizki.oplosan.data.RoutingMode
import ai.bayurizki.oplosan.ui.ChatDraft
import ai.bayurizki.oplosan.ui.DraftPhase
import ai.bayurizki.oplosan.ui.theme.DiscussionParticipantStyle
import ai.bayurizki.oplosan.ui.theme.OplosanAmberBorder
import ai.bayurizki.oplosan.ui.theme.OplosanAmberSoft
import ai.bayurizki.oplosan.ui.theme.OplosanAmberText
import ai.bayurizki.oplosan.ui.theme.OplosanBlue
import ai.bayurizki.oplosan.ui.theme.OplosanBlueDark
import ai.bayurizki.oplosan.ui.theme.OplosanBlueSoft
import ai.bayurizki.oplosan.ui.theme.OplosanBorder
import ai.bayurizki.oplosan.ui.theme.OplosanRed
import ai.bayurizki.oplosan.ui.theme.OplosanRedBorder
import ai.bayurizki.oplosan.ui.theme.OplosanRedDark
import ai.bayurizki.oplosan.ui.theme.OplosanRedSoft
import ai.bayurizki.oplosan.ui.theme.OplosanTextPrimary
import ai.bayurizki.oplosan.ui.theme.OplosanTextSecondary
import ai.bayurizki.oplosan.ui.theme.OplosanSurface
import ai.bayurizki.oplosan.ui.theme.OplosanWhite

private val AiBubbleShape = RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp)
private val UserBubbleShape = RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomEnd = 18.dp, bottomStart = 18.dp)

@Composable
fun MessageBubble(
    message: MessageEntity,
    onCopy: (text: String, label: String) -> Unit,
    onReply: ((MessageEntity) -> Unit)? = null
) {
    if (message.role == MessageRole.USER) {
        UserMessageBubble(message = message, onCopy = onCopy, onReply = onReply)
    } else {
        val attachments = remember(message.attachments) { ChatRepository.parseAttachments(message.attachments) }
        val meta = remember(message.providerId, message.providerLabel, message.model, message.mode, message.discussionRole, message.fallback) {
            responseMetaFor(message)
        }
        if (message.status == MessageStatus.ERROR) {
            DiscussionErrorBubble(
                text = message.content,
                meta = meta
            )
        } else {
            AssistantBubble(
                text = message.content,
                meta = meta,
                status = message.status,
                attachments = attachments,
                onCopy = onCopy
            )
        }
    }
}

@Composable
private fun UserMessageBubble(
    message: MessageEntity,
    onCopy: (String, String) -> Unit,
    onReply: ((MessageEntity) -> Unit)? = null
) {
    val attachments = remember(message.attachments) { ChatRepository.parseAttachments(message.attachments) }
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(max = 316.dp)) {
            Surface(
                shape = UserBubbleShape,
                color = OplosanBlue
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    if (!message.replyToSnippet.isNullOrBlank()) {
                        ReplyQuoteBlock(
                            sender = message.replyToSender?.takeIf { it.isNotBlank() } ?: "Peserta",
                            snippet = message.replyToSnippet
                        )
                        Spacer(Modifier.height(7.dp))
                    }
                    if (attachments.isNotEmpty()) {
                        AttachmentGrid(paths = attachments)
                        if (message.content.isNotBlank()) Spacer(Modifier.height(8.dp))
                    }
                    if (message.content.isNotBlank()) {
                        Text(
                            text = message.content,
                            color = OplosanWhite,
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Default)
                        )
                    }
                }
            }
            if (message.content.isNotBlank() || onReply != null) {
                Row(
                    modifier = Modifier.padding(top = 1.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onReply != null) {
                        IconButton(
                            onClick = { onReply(message) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Reply,
                                contentDescription = "Balas pesan",
                                tint = OplosanTextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    if (message.content.isNotBlank()) {
                        IconButton(
                            onClick = { onCopy(message.content, "Pesan disalin") },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Salin pesan",
                                tint = OplosanTextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplyQuoteBlock(sender: String, snippet: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(OplosanWhite.copy(alpha = 0.16f))
            .padding(6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(OplosanWhite.copy(alpha = 0.85f))
        )
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = sender,
                color = OplosanWhite,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Default),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = snippet,
                color = OplosanWhite.copy(alpha = 0.86f),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Default),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AttachmentGrid(paths: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        paths.chunked(2).forEach { rowPaths ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowPaths.forEach { path ->
                    val width = if (paths.size == 1) 196.dp else 116.dp
                    FileImage(
                        path = path,
                        modifier = Modifier
                            .size(width = width, height = 96.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentDescription = "Gambar terlampir"
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantBubble(
    text: String,
    meta: ResponseMeta?,
    status: String,
    attachments: List<String>,
    onCopy: (String, String) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        BrandMark(size = 26.dp, modifier = Modifier.padding(top = 2.dp))
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Surface(
                shape = AiBubbleShape,
                color = OplosanSurface,
                border = BorderStroke(1.dp, OplosanBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    if (attachments.isNotEmpty()) {
                        AttachmentGrid(paths = attachments)
                        if (text.isNotBlank()) Spacer(Modifier.height(8.dp))
                    }
                    if (text.isNotBlank()) {
                        MarkdownText(
                            text = text,
                            onCopyCode = { code -> onCopy(code, "Blok kode disalin") }
                        )
                    }
                    if (meta != null && meta.showBadgeInChat()) {
                        if (text.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = OplosanBorder)
                            Spacer(Modifier.height(8.dp))
                        }
                        ProviderBadge(meta = meta)
                    }
                }
            }
            Row(
                modifier = Modifier.padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (text.isNotBlank()) {
                    IconButton(
                        onClick = { onCopy(text, "Pesan disalin") },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Salin pesan",
                            tint = OplosanTextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                if (status == MessageStatus.STOPPED) {
                    PillBadge(
                        text = "Dihentikan",
                        containerColor = OplosanAmberSoft,
                        contentColor = OplosanAmberText,
                        icon = Icons.Rounded.Stop
                    )
                } else if (status == MessageStatus.PARTIAL) {
                    PillBadge(
                        text = "Terputus",
                        containerColor = OplosanAmberSoft,
                        contentColor = OplosanAmberText,
                        icon = Icons.Rounded.WarningAmber
                    )
                }
            }
        }
    }
}

private fun ResponseMeta.showBadgeInChat(): Boolean =
    mode == RoutingMode.DISKUSI || showInChatBadge

/** Small badge inside an AI bubble showing which provider and model answered. */
@Composable
fun ProviderBadge(meta: ResponseMeta, modifier: Modifier = Modifier) {
    if (meta.mode == RoutingMode.DISKUSI) {
        // Every Diskusi AI reply, including Arena slots, shows `<Label Provider> - <Model ID>`.
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(9.dp))
                .background(OplosanBlueSoft)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Groups,
                contentDescription = null,
                tint = OplosanBlueDark,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = meta.badgeLabel(),
                color = OplosanBlueDark,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Default),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        return
    }
    // Arena Key 1-3 replies intentionally render without a badge to keep regular chat cleaner.
    if (!meta.showInChatBadge) return
    val arena = meta.mode == RoutingMode.ARENA_PRO
    val container = if (meta.fallback) OplosanAmberSoft else OplosanBlueSoft
    val content = if (meta.fallback) OplosanAmberText else OplosanBlueDark
    val icon = if (arena) Icons.Rounded.WorkspacePremium else Icons.AutoMirrored.Rounded.AltRoute
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(container)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                text = buildString {
                    append(meta.providerLabel)
                    if (meta.fallback) append("  ·  FALLBACK")
                },
                color = content,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Default),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = meta.model,
                color = content.copy(alpha = 0.85f),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun ResponseMeta.badgeLabel(): String = "$providerLabel - $model"

@Composable
private fun DiscussionErrorBubble(text: String, meta: ResponseMeta?) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        BrandMark(size = 26.dp, modifier = Modifier.padding(top = 2.dp))
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Surface(
                shape = AiBubbleShape,
                color = OplosanSurface,
                border = BorderStroke(1.dp, OplosanRedBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(OplosanRedSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = OplosanRed,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Giliran ini gagal",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Default),
                            color = OplosanTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = text.ifBlank { "Peserta mengalami gangguan saat menjawab." },
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Default),
                        color = OplosanTextPrimary
                    )
                    if (meta != null && meta.mode == RoutingMode.DISKUSI) {
                        Spacer(Modifier.height(8.dp))
                        ProviderBadge(meta = meta)
                    }
                }
            }
        }
    }
}

/** Assistant draft bubble for routing, streaming, completed-pending and error phases. */
@Composable
fun DraftBubble(
    draft: ChatDraft,
    onCopy: (String, String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        BrandMark(size = 26.dp, modifier = Modifier.padding(top = 2.dp))
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            when (draft.phase) {
                DraftPhase.ERROR -> ErrorBubble(draft = draft, onRetry = onRetry, onDismiss = onDismiss, onCopy = onCopy)

                DraftPhase.ROUTING -> Surface(
                    shape = AiBubbleShape,
                    color = OplosanSurface,
                    border = BorderStroke(1.dp, OplosanBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(17.dp),
                            color = OplosanRed,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    draft.discussion ->
                                        "Nungguin si ${draft.attemptLabel ?: "peserta"} berpendapat..."
                                    draft.attemptNumber > 1 ->
                                        "Beralih ke ${draft.attemptLabel ?: "provider berikutnya"}..."
                                    else ->
                                        "Nungguin si ${draft.attemptLabel ?: "provider"}..."
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Default),
                                fontWeight = FontWeight.SemiBold,
                                color = OplosanTextPrimary
                            )
                            val note = draft.lastFailure
                            if (note != null) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Setelah $note",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Default),
                                    color = OplosanAmberText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (draft.discussion) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Diskusi AI · Ronde ${draft.round}/${draft.totalRounds} · giliran ${draft.turnIndex}/${draft.totalTurns}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Default),
                                    color = OplosanTextSecondary
                                )
                            } else if (draft.totalCandidates > 1) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Mode Oplosan · slot ${draft.attemptNumber} dari ${draft.totalCandidates}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OplosanTextSecondary
                                )
                            }
                        }
                    }
                }

                DraftPhase.STREAMING, DraftPhase.COMPLETED -> Surface(
                    shape = AiBubbleShape,
                    color = OplosanSurface,
                    border = BorderStroke(1.dp, OplosanBorder)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        MarkdownText(
                            text = draft.text,
                            onCopyCode = { code -> onCopy(code, "Blok kode disalin") }
                        )
                        if (draft.phase == DraftPhase.STREAMING) {
                            Spacer(Modifier.height(4.dp))
                            StreamingCursor()
                        }
                        val meta = draft.meta
                        if (meta != null && meta.showBadgeInChat()) {
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = OplosanBorder)
                            Spacer(Modifier.height(8.dp))
                            ProviderBadge(meta = meta)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingCursor() {
    val transition = rememberInfiniteTransition(label = "streaming-cursor")
    val alpha by transition.animateFloat(
        initialValue = 0.15f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 520), repeatMode = RepeatMode.Reverse),
        label = "cursor-alpha"
    )
    Box(
        modifier = Modifier
            .width(8.dp)
            .height(16.dp)
            .alpha(alpha)
            .clip(RoundedCornerShape(2.dp))
            .background(OplosanRed)
    )
}

@Composable
private fun ErrorBubble(
    draft: ChatDraft,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onCopy: (String, String) -> Unit
) {
    Surface(
        shape = AiBubbleShape,
        color = OplosanSurface,
        border = BorderStroke(1.dp, OplosanRedBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(OplosanRedSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = OplosanRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Balasan gagal dimuat",
                        style = MaterialTheme.typography.titleSmall,
                        color = OplosanTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    if (draft.attemptLabel != null) {
                        Text(
                            text = "Provider terakhir: ${draft.attemptLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = OplosanTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.height(9.dp))
            if (draft.text.isNotBlank()) {
                MarkdownText(
                    text = draft.text,
                    onCopyCode = { code -> onCopy(code, "Blok kode disalin") }
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(
                text = draft.errorMessage ?: "Terjadi kesalahan yang tidak diketahui.",
                style = MaterialTheme.typography.bodyMedium,
                color = OplosanTextPrimary
            )
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = OplosanRed, contentColor = OplosanWhite),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Coba Lagi", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Tutup",
                        color = OplosanTextSecondary,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}


private fun responseMetaFor(message: MessageEntity): ResponseMeta? {
    val label = message.providerLabel
    val model = message.model
    return if (label != null && model != null) {
        ResponseMeta(
            providerId = message.providerId.orEmpty(),
            providerLabel = label,
            model = model,
            mode = runCatching { RoutingMode.valueOf(message.mode.orEmpty()) }.getOrDefault(RoutingMode.OPLOSAN),
            fallback = message.fallback,
            discussionRole = message.discussionRole
        )
    } else {
        null
    }
}

private val DiscussionBubbleShape = RoundedCornerShape(
    topStart = 4.dp,
    topEnd = 16.dp,
    bottomEnd = 16.dp,
    bottomStart = 16.dp
)

@Composable
private fun DiscussionParticipantHeader(meta: ResponseMeta?) {
    if (meta == null) return
    val key = DiscussionParticipantStyle.keyFor(meta.providerId, meta.providerLabel, meta.model)
    val accent = DiscussionParticipantStyle.colorFor(key)
    Text(
        text = DiscussionFormat.header(meta.providerLabel, meta.model, meta.discussionRole),
        color = accent,
        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Default),
        fontWeight = FontWeight.ExtraBold,
        fontSize = 12.sp,
        lineHeight = 15.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * WhatsApp-group style AI bubble for Diskusi AI: participant name/model is a colored header inside
 * the top of the bubble and there is no provider badge underneath.
 */
@Composable
fun DiscussionMessageBubble(
    message: MessageEntity,
    onCopy: (text: String, label: String) -> Unit,
    onReply: ((MessageEntity) -> Unit)? = null
) {
    val attachments = remember(message.attachments) { ChatRepository.parseAttachments(message.attachments) }
    val meta = remember(message.providerId, message.providerLabel, message.model, message.mode, message.discussionRole, message.fallback) {
        responseMetaFor(message)
    }
    if (message.status == MessageStatus.ERROR) {
        DiscussionErrorCard(text = message.content, meta = meta)
    } else {
        DiscussionAssistantBubble(
            text = message.content,
            meta = meta,
            status = message.status,
            attachments = attachments,
            onCopy = onCopy,
            onReply = onReply,
            message = message
        )
    }
}

@Composable
private fun DiscussionAssistantBubble(
    text: String,
    meta: ResponseMeta?,
    status: String,
    attachments: List<String>,
    onCopy: (String, String) -> Unit,
    onReply: ((MessageEntity) -> Unit)? = null,
    message: MessageEntity? = null
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Column(modifier = Modifier.fillMaxWidth(0.94f)) {
            Surface(
                shape = DiscussionBubbleShape,
                color = OplosanSurface,
                border = BorderStroke(1.dp, OplosanBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                    DiscussionParticipantHeader(meta)
                    if (meta != null) Spacer(Modifier.height(4.dp))
                    if (attachments.isNotEmpty()) {
                        AttachmentGrid(paths = attachments)
                        if (text.isNotBlank()) Spacer(Modifier.height(8.dp))
                    }
                    if (text.isNotBlank()) {
                        MarkdownText(
                            text = text,
                            onCopyCode = { code -> onCopy(code, "Blok kode disalin") }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onReply != null && message != null) {
                    IconButton(
                        onClick = { onReply(message) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = "Balas pesan",
                            tint = OplosanTextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                if (text.isNotBlank()) {
                    IconButton(
                        onClick = { onCopy(text, "Pesan disalin") },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Salin pesan",
                            tint = OplosanTextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                if (status == MessageStatus.STOPPED) {
                    PillBadge(
                        text = "Dihentikan",
                        containerColor = OplosanAmberSoft,
                        contentColor = OplosanAmberText,
                        icon = Icons.Rounded.Stop
                    )
                } else if (status == MessageStatus.PARTIAL) {
                    PillBadge(
                        text = "Terputus",
                        containerColor = OplosanAmberSoft,
                        contentColor = OplosanAmberText,
                        icon = Icons.Rounded.WarningAmber
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscussionErrorCard(text: String, meta: ResponseMeta?) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f),
            shape = DiscussionBubbleShape,
            color = OplosanSurface,
            border = BorderStroke(1.dp, OplosanRedBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                DiscussionParticipantHeader(meta)
                if (meta != null) Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(OplosanRedSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = OplosanRed,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Giliran ini gagal",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Default),
                        color = OplosanTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    text = text.ifBlank { "Peserta mengalami gangguan saat menjawab." },
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Default),
                    color = OplosanTextPrimary
                )
            }
        }
    }
}

/** WhatsApp-group style streaming / typing draft bubble for the dedicated Diskusi AI screen. */
@Composable
fun DiscussionDraftBubble(
    draft: ChatDraft,
    onCopy: (String, String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    if (draft.phase == DraftPhase.ERROR) {
        ErrorBubble(draft = draft, onRetry = onRetry, onDismiss = onDismiss, onCopy = onCopy)
        return
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f),
            shape = DiscussionBubbleShape,
            color = OplosanSurface,
            border = BorderStroke(1.dp, OplosanBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                DiscussionParticipantHeader(draft.meta)
                if (draft.meta != null) Spacer(Modifier.height(5.dp))
                if (draft.phase == DraftPhase.ROUTING) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(17.dp),
                            color = OplosanRed,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Nungguin si ${draft.attemptLabel ?: "peserta"} berpendapat...",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Default),
                                fontWeight = FontWeight.SemiBold,
                                color = OplosanTextPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Diskusi AI · Ronde ${draft.round}/${draft.totalRounds} · giliran ${draft.turnIndex}/${draft.totalTurns}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Default),
                                color = OplosanTextSecondary
                            )
                        }
                    }
                } else {
                    MarkdownText(
                        text = draft.text,
                        onCopyCode = { code -> onCopy(code, "Blok kode disalin") }
                    )
                    if (draft.phase == DraftPhase.STREAMING) {
                        Spacer(Modifier.height(4.dp))
                        StreamingCursor()
                    }
                }
            }
        }
    }
}


/** Compact centered system note used when a Diskusi AI participant is skipped because it is busy. */
@Composable
fun SystemNoticeBubble(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(100.dp),
            color = OplosanAmberSoft,
            border = BorderStroke(1.dp, OplosanAmberBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = OplosanAmberText,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Default),
                    fontWeight = FontWeight.SemiBold,
                    color = OplosanAmberText,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}
