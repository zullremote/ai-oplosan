package ai.bayurizki.oplosan.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    /** CHAT (Oplosan/Arena Pro) or DISKUSI (group discussion). */
    val sessionType: String = SessionType.CHAT
)

@Entity(
    tableName = "messages",
    indices = [Index(value = ["sessionId"])]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val role: String,
    val content: String,
    /** JSON array of absolute paths to compressed JPEG files in filesDir/attachments. */
    val attachments: String = "[]",
    val providerId: String? = null,
    val providerLabel: String? = null,
    val model: String? = null,
    val mode: String? = null,
    /** Automatic Tongkrongan role label for Diskusi AI replies, e.g. `Si Receh`. */
    val discussionRole: String? = null,
    /** Quoted target metadata for a Diskusi AI reply message. */
    val replyToMessageId: String? = null,
    val replyToSender: String? = null,
    val replyToSnippet: String? = null,
    val fallback: Boolean = false,
    /** COMPLETED, STOPPED or PARTIAL. */
    val status: String = "COMPLETED",
    val createdAt: Long = System.currentTimeMillis()
)

object MessageRole {
    const val USER = "user"
    const val ASSISTANT = "assistant"
    const val SYSTEM = "system"
}

object MessageStatus {
    const val COMPLETED = "COMPLETED"
    const val STOPPED = "STOPPED"
    const val PARTIAL = "PARTIAL"
    const val ERROR = "ERROR"
}
