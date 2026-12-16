package ai.bayurizki.oplosan.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import java.io.File
import java.util.UUID

/** Local conversation storage backed by Room/SQLite, plus attachment file cleanup. */
class ChatRepository(private val db: OplosanDatabase) {
    private val dao = db.chatDao()

    /** Dedicated filtered history for the main Chat AI screen. */
    fun observeChatSessions(): Flow<List<SessionEntity>> = dao.observeSessionsByType(SessionType.CHAT)

    /** Dedicated filtered history for the Diskusi AI screen. */
    fun observeDiscussionSessions(): Flow<List<SessionEntity>> = dao.observeSessionsByType(SessionType.DISKUSI)

    fun observeSessionsByType(sessionType: String): Flow<List<SessionEntity>> =
        dao.observeSessionsByType(SessionType.normalize(sessionType))

    fun observeMessages(sessionId: String): Flow<List<MessageEntity>> = dao.observeMessages(sessionId)

    suspend fun latestSessionId(sessionType: String): String? =
        dao.latestSessionByType(SessionType.normalize(sessionType))?.id

    suspend fun getSession(sessionId: String): SessionEntity? = dao.getSession(sessionId)

    suspend fun getMessages(sessionId: String): List<MessageEntity> = dao.getMessages(sessionId)

    suspend fun sessionExists(sessionId: String): Boolean = dao.sessionExists(sessionId)

    /** Creates a session and inserts its first user message atomically. Returns the new session id. */
    suspend fun createSessionWithFirstMessage(
        sessionId: String,
        title: String,
        userMessage: MessageEntity,
        sessionType: String = SessionType.CHAT,
        now: Long = System.currentTimeMillis()
    ) {
        db.withTransaction {
            dao.insertSession(
                SessionEntity(
                    id = sessionId,
                    title = title,
                    createdAt = now,
                    updatedAt = now,
                    sessionType = sessionType
                )
            )
            dao.insertMessage(userMessage.copy(sessionId = sessionId, createdAt = now))
        }
    }

    suspend fun addMessage(message: MessageEntity, now: Long = System.currentTimeMillis()) {
        db.withTransaction {
            dao.insertMessage(message)
            val session = dao.getSession(message.sessionId)
            if (session != null) {
                val title = if (session.title == DEFAULT_TITLE && message.role == MessageRole.USER) {
                    buildTitle(message.content, hasAttachments(message.attachments))
                } else {
                    session.title
                }
                dao.updateSessionTitle(session.id, title, now)
            }
        }
    }

    suspend fun addAssistantMessage(
        sessionId: String,
        content: String,
        meta: ResponseMeta,
        status: String
    ): String? {
        val id = UUID.randomUUID().toString()
        val message = MessageEntity(
            id = id,
            sessionId = sessionId,
            role = MessageRole.ASSISTANT,
            content = content,
            providerId = meta.providerId,
            providerLabel = meta.providerLabel,
            model = meta.model,
            mode = meta.mode.name,
            discussionRole = meta.discussionRole,
            fallback = meta.fallback,
            status = status,
            createdAt = System.currentTimeMillis() + 1
        )
        var inserted = false
        db.withTransaction {
            if (dao.sessionExists(sessionId)) {
                dao.insertMessage(message)
                dao.updateSessionTitle(sessionId, dao.getSession(sessionId)?.title ?: DEFAULT_TITLE, System.currentTimeMillis())
                inserted = true
            }
        }
        return if (inserted) id else null
    }

    /** Inserts a compact centered system notice (for example a busy-skip note) into a session. */
    suspend fun addSystemNotice(sessionId: String, content: String): String? {
        val id = UUID.randomUUID().toString()
        val message = MessageEntity(
            id = id,
            sessionId = sessionId,
            role = MessageRole.SYSTEM,
            content = content,
            status = MessageStatus.COMPLETED,
            createdAt = System.currentTimeMillis() + 1
        )
        var inserted = false
        db.withTransaction {
            if (dao.sessionExists(sessionId)) {
                dao.insertMessage(message)
                dao.updateSessionTitle(
                    sessionId,
                    dao.getSession(sessionId)?.title ?: DEFAULT_TITLE,
                    System.currentTimeMillis()
                )
                inserted = true
            }
        }
        return if (inserted) id else null
    }

    /** Deletes a session and every attachment file that no other message references. */
    suspend fun deleteSession(sessionId: String) {
        val remainingPaths = HashSet<String>()
        val removedPaths = HashSet<String>()
        db.withTransaction {
            dao.getMessages(sessionId).forEach { message ->
                parseAttachments(message.attachments).forEach { removedPaths += it }
            }
            dao.deleteMessagesForSession(sessionId)
            dao.deleteSessionRow(sessionId)
            dao.getAllMessages().forEach { message ->
                remainingPaths += parseAttachments(message.attachments)
            }
        }
        // Only delete files that belonged exclusively to the removed session.
        (removedPaths - remainingPaths).forEach { path ->
            runCatching { File(path).delete() }
        }
    }

    companion object {
        const val DEFAULT_TITLE = "Percakapan Baru"
        const val IMAGE_ONLY_TITLE = "Analisis Gambar"
        private const val MAX_TITLE_LENGTH = 44

        fun buildTitle(text: String, hasAttachments: Boolean): String {
            val normalized = text.replace(Regex("\\s+"), " ").trim()
            if (normalized.isEmpty()) return if (hasAttachments) IMAGE_ONLY_TITLE else DEFAULT_TITLE
            return if (normalized.length <= MAX_TITLE_LENGTH) normalized else normalized.take(MAX_TITLE_LENGTH).trimEnd() + "..."
        }

        fun parseAttachments(json: String?): List<String> {
            if (json.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(json)
                buildList {
                    for (i in 0 until array.length()) {
                        val path = array.optString(i)
                        if (path.isNotBlank()) add(path)
                    }
                }
            }.getOrDefault(emptyList())
        }

        fun encodeAttachments(paths: List<String>): String {
            val array = JSONArray()
            paths.forEach { array.put(it) }
            return array.toString()
        }

        fun hasAttachments(json: String?): Boolean = parseAttachments(json).isNotEmpty()
    }
}

/** Metadata of the provider that produced an assistant reply. */
data class ResponseMeta(
    val providerId: String,
    val providerLabel: String,
    val model: String,
    val mode: RoutingMode,
    val fallback: Boolean,
    /** Automatic Tongkrongan role label, e.g. `Si Receh`; null in Panel Serius mode. */
    val discussionRole: String? = null
) {
    /** Arena Key 1-3 replies stay clean: no provider/key badge is rendered in the chat bubble. */
    val showInChatBadge: Boolean
        get() = providerId !in ProviderDefaults.ARENA_IDS &&
            !providerLabel.startsWith("Arena Key ", ignoreCase = true)
}
