package ai.bayurizki.oplosan.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ai.bayurizki.oplosan.OplosanApp
import ai.bayurizki.oplosan.data.ChatRepository
import ai.bayurizki.oplosan.data.MessageEntity
import ai.bayurizki.oplosan.data.MessageRole
import ai.bayurizki.oplosan.data.MessageStatus
import ai.bayurizki.oplosan.data.Persona
import ai.bayurizki.oplosan.data.ResponseMeta
import ai.bayurizki.oplosan.data.SessionEntity
import ai.bayurizki.oplosan.media.ImageUtils
import ai.bayurizki.oplosan.network.ApiMessage
import ai.bayurizki.oplosan.network.PersonaPrompting
import ai.bayurizki.oplosan.network.RouteEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class DraftPhase { ROUTING, STREAMING, ERROR, COMPLETED }

/** In-memory assistant draft shown while a reply is routing, streaming, or failed. */
data class ChatDraft(
    val streamId: String,
    val sessionId: String,
    val phase: DraftPhase = DraftPhase.ROUTING,
    val text: String = "",
    val meta: ResponseMeta? = null,
    val attemptLabel: String? = null,
    val attemptNumber: Int = 1,
    val totalCandidates: Int = 1,
    val lastFailure: String? = null,
    val errorMessage: String? = null,
    /** Set once the reply has been persisted, so the draft hides when Room emits the row. */
    val finalMessageId: String? = null
) {
    val isGenerating: Boolean get() = phase == DraftPhase.ROUTING || phase == DraftPhase.STREAMING
}

data class PendingAttachment(val path: String, val sizeBytes: Long)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as OplosanApp).container
    private val repository = container.chatRepository

    val sessions: StateFlow<List<SessionEntity>> = repository.observeSessions()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _currentSessionId = MutableStateFlow<String?>(null)
    val currentSessionId: StateFlow<String?> = _currentSessionId.asStateFlow()

    private val _initialized = MutableStateFlow(false)
    val initialized: StateFlow<Boolean> = _initialized.asStateFlow()

    private val _messages: StateFlow<List<MessageEntity>> = _currentSessionId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeMessages(id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val messages: StateFlow<List<MessageEntity>> = _messages

    private val _draft = MutableStateFlow<ChatDraft?>(null)
    val draft: StateFlow<ChatDraft?> = _draft.asStateFlow()

    private val _input = MutableStateFlow("")
    val input: StateFlow<String> = _input.asStateFlow()

    private val _pendingAttachments = MutableStateFlow<List<PendingAttachment>>(emptyList())
    val pendingAttachments: StateFlow<List<PendingAttachment>> = _pendingAttachments.asStateFlow()

    private val _attachingCount = MutableStateFlow(0)
    val attachingCount: StateFlow<Int> = _attachingCount.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var streamJob: Job? = null

    init {
        // Open the most recent conversation on cold start.
        viewModelScope.launch {
            _currentSessionId.value = repository.latestSessionId()
            _initialized.value = true
        }
        // Once a finalized draft has landed in Room, remove the temporary draft bubble.
        viewModelScope.launch {
            _messages.collect { list ->
                val current = _draft.value ?: return@collect
                val finalId = current.finalMessageId ?: return@collect
                if (list.any { it.id == finalId }) {
                    _draft.compareAndSet(current, null)
                }
            }
        }
    }

    fun setInput(value: String) {
        _input.value = value
    }

    fun attachImage(uri: Uri, cleanupFile: File? = null) {
        val pendingCount = _pendingAttachments.value.size
        val inFlight = _attachingCount.value
        if (pendingCount + inFlight >= MAX_ATTACHMENTS) {
            cleanupFile?.delete()
            emitEvent("Maksimal $MAX_ATTACHMENTS gambar per pesan.")
            return
        }
        _attachingCount.update { it + 1 }
        viewModelScope.launch {
            val result = ImageUtils.compressToAttachment(getApplication(), uri)
            result.onSuccess { file ->
                val accepted = _pendingAttachments.updateAndGet { current ->
                    if (current.size >= MAX_ATTACHMENTS) {
                        file.delete()
                        current
                    } else {
                        current + PendingAttachment(file.absolutePath, file.length())
                    }
                }
                if (accepted.none { it.path == file.absolutePath }) {
                    emitEvent("Maksimal $MAX_ATTACHMENTS gambar per pesan.")
                }
            }.onFailure {
                emitEvent("Gambar tidak dapat diproses. Coba pilih gambar lain.")
            }
            cleanupFile?.delete()
            _attachingCount.update { (it - 1).coerceAtLeast(0) }
        }
    }

    fun removePendingAttachment(path: String) {
        _pendingAttachments.update { list -> list.filterNot { it.path == path } }
        runCatching { File(path).delete() }
    }

    fun sendMessage() {
        val existingDraft = _draft.value
        if (existingDraft != null && existingDraft.sessionId == _currentSessionId.value && existingDraft.isGenerating) return
        if (_attachingCount.value > 0) {
            emitEvent("Tunggu pemrosesan gambar selesai.")
            return
        }
        val text = _input.value.trim()
        val attachments = _pendingAttachments.value.map { it.path }
        if (text.isEmpty() && attachments.isEmpty()) return

        _input.value = ""
        _pendingAttachments.value = emptyList()

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val currentId = _currentSessionId.value
            if (currentId == null) {
                val newId = UUID.randomUUID().toString()
                val userMessage = MessageEntity(
                    id = UUID.randomUUID().toString(),
                    sessionId = newId,
                    role = MessageRole.USER,
                    content = text,
                    attachments = ChatRepository.encodeAttachments(attachments),
                    createdAt = now
                )
                repository.createSessionWithFirstMessage(
                    sessionId = newId,
                    title = ChatRepository.buildTitle(text, attachments.isNotEmpty()),
                    userMessage = userMessage,
                    now = now
                )
                _currentSessionId.value = newId
                launchGeneration(newId)
            } else {
                val userMessage = MessageEntity(
                    id = UUID.randomUUID().toString(),
                    sessionId = currentId,
                    role = MessageRole.USER,
                    content = text,
                    attachments = ChatRepository.encodeAttachments(attachments),
                    createdAt = now
                )
                repository.addMessage(userMessage, now)
                launchGeneration(currentId)
            }
        }
    }

    /** Retries the last turn after an error that happened before any assistant answer was saved. */
    fun retryLast() {
        val sessionId = _currentSessionId.value ?: return
        val current = _draft.value
        if (current != null && current.sessionId == sessionId && current.isGenerating) return
        launchGeneration(sessionId)
    }

    fun dismissError() {
        val sessionId = _currentSessionId.value ?: return
        _draft.update { current ->
            if (current != null && current.sessionId == sessionId && current.phase == DraftPhase.ERROR) null else current
        }
    }

    fun stopGeneration() {
        streamJob?.cancel()
    }

    fun newConversation() {
        streamJob?.cancel()
        _draft.value = null
        _currentSessionId.value = null
        _input.value = ""
        _pendingAttachments.value.forEach { runCatching { File(it.path).delete() } }
        _pendingAttachments.value = emptyList()
    }

    fun selectSession(sessionId: String) {
        if (sessionId == _currentSessionId.value) return
        streamJob?.cancel()
        _currentSessionId.value = sessionId
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            val wasCurrent = _currentSessionId.value == sessionId
            if (wasCurrent) {
                streamJob?.cancel()
                _draft.value = null
            }
            repository.deleteSession(sessionId)
            if (wasCurrent) {
                _currentSessionId.value = repository.latestSessionId()
            }
            emitEvent("Percakapan dihapus.")
        }
    }

    private fun launchGeneration(sessionId: String) {
        val previous = streamJob
        previous?.cancel()
        val streamId = UUID.randomUUID().toString()

        val job = viewModelScope.launch {
            previous?.cancelAndJoin()

            val history = repository.getMessages(sessionId)
            val settingsSnapshot = container.settingsStore.settings.value
            val activePersona = settingsSnapshot.activePersona()
            val apiMessages = buildApiMessages(history, activePersona)

            _draft.value = ChatDraft(streamId = streamId, sessionId = sessionId, phase = DraftPhase.ROUTING)

            val accumulated = StringBuilder()
            var activeMeta: ResponseMeta? = null

            try {
                container.waterfallRouter.route(settingsSnapshot, apiMessages).collect { event ->
                    when (event) {
                        is RouteEvent.AttemptStarted -> {
                            activeMeta = event.meta
                            _draft.update { current ->
                                if (current?.streamId != streamId) current
                                else current.copy(
                                    phase = DraftPhase.ROUTING,
                                    meta = event.meta,
                                    attemptLabel = event.meta.providerLabel,
                                    attemptNumber = event.attemptNumber,
                                    totalCandidates = event.totalCandidates
                                )
                            }
                        }

                        is RouteEvent.AttemptFailed -> {
                            _draft.update { current ->
                                if (current?.streamId != streamId) current
                                else current.copy(lastFailure = "${event.meta.providerLabel}: ${event.reason}")
                            }
                        }

                        is RouteEvent.Delta -> {
                            activeMeta = event.meta
                            accumulated.append(event.text)
                            val snapshot = accumulated.toString()
                            _draft.update { current ->
                                if (current?.streamId != streamId) current
                                else current.copy(
                                    phase = DraftPhase.STREAMING,
                                    text = snapshot,
                                    meta = event.meta,
                                    attemptLabel = event.meta.providerLabel,
                                    errorMessage = null
                                )
                            }
                        }

                        is RouteEvent.Completed -> {
                            activeMeta = event.meta
                        }

                        is RouteEvent.Failed -> {
                            if (event.afterFirstToken && event.partialText.isNotBlank() && event.meta != null) {
                                val savedId = repository.addAssistantMessage(
                                    sessionId = sessionId,
                                    content = event.partialText,
                                    meta = event.meta,
                                    status = MessageStatus.PARTIAL
                                )
                                if (savedId != null) {
                                    _draft.update { current ->
                                        if (current?.streamId != streamId) current
                                        else current.copy(
                                            phase = DraftPhase.COMPLETED,
                                            text = event.partialText,
                                            meta = event.meta,
                                            finalMessageId = savedId
                                        )
                                    }
                                    emitEvent("Koneksi terputus. Jawaban sebagian telah disimpan.")
                                } else {
                                    _draft.update { current -> if (current?.streamId == streamId) null else current }
                                }
                            } else {
                                _draft.update { current ->
                                    if (current?.streamId != streamId) current
                                    else current.copy(
                                        phase = DraftPhase.ERROR,
                                        errorMessage = event.message,
                                        meta = event.meta ?: current.meta,
                                        attemptLabel = event.meta?.providerLabel ?: current.attemptLabel
                                    )
                                }
                            }
                        }
                    }
                }

                // Finalize a successful stream (failed drafts were already marked ERROR above).
                val current = _draft.value
                if (current != null && current.streamId == streamId && current.phase != DraftPhase.ERROR && current.finalMessageId == null) {
                    val finalMeta = activeMeta ?: current.meta
                    val finalText = accumulated.toString()
                    if (finalMeta != null && finalText.isNotBlank()) {
                        val savedId = repository.addAssistantMessage(
                            sessionId = sessionId,
                            content = finalText,
                            meta = finalMeta,
                            status = MessageStatus.COMPLETED
                        )
                        if (savedId != null) {
                            _draft.update { latest ->
                                if (latest?.streamId != streamId) latest
                                else latest.copy(
                                    phase = DraftPhase.COMPLETED,
                                    text = finalText,
                                    meta = finalMeta,
                                    finalMessageId = savedId
                                )
                            }
                        } else {
                            _draft.update { latest -> if (latest?.streamId == streamId) null else latest }
                        }
                    } else if (current.phase == DraftPhase.ROUTING) {
                        _draft.update { latest ->
                            if (latest?.streamId != streamId) latest
                            else latest.copy(
                                phase = DraftPhase.ERROR,
                                errorMessage = latest.errorMessage ?: "Provider mengembalikan respons kosong."
                            )
                        }
                    }
                }
            } catch (ce: CancellationException) {
                // Stop Generate or session switch: persist whatever was already streamed.
                val partial = accumulated.toString()
                val finalMeta = activeMeta ?: _draft.value?.takeIf { it.streamId == streamId }?.meta
                if (partial.isNotBlank() && finalMeta != null) {
                    withContext(NonCancellable) {
                        repository.addAssistantMessage(
                            sessionId = sessionId,
                            content = partial,
                            meta = finalMeta,
                            status = MessageStatus.STOPPED
                        )
                    }
                }
                _draft.update { current -> if (current?.streamId == streamId) null else current }
                throw ce
            } catch (t: Throwable) {
                _draft.update { current ->
                    if (current?.streamId != streamId) current
                    else current.copy(
                        phase = DraftPhase.ERROR,
                        errorMessage = t.message ?: "Terjadi kesalahan tak terduga."
                    )
                }
            }
        }
        streamJob = job
    }

    /**
     * Builds the API history, including Base64 images for the newest user turns (up to 6 images)
     * and the active persona's system instruction at index 0 when it is not Default (Netral).
     */
    private suspend fun buildApiMessages(
        history: List<MessageEntity>,
        persona: Persona
    ): List<ApiMessage> = withContext(Dispatchers.IO) {
        val window = history
            .filter { message ->
                message.role == MessageRole.USER ||
                    (message.role == MessageRole.ASSISTANT && message.content.isNotBlank())
            }
            .takeLast(MAX_HISTORY_MESSAGES)

        var imageBudget = MAX_HISTORY_IMAGES
        val newestFirst = ArrayList<ApiMessage>(window.size)
        for (message in window.asReversed()) {
            if (message.role == MessageRole.USER) {
                val paths = ChatRepository.parseAttachments(message.attachments)
                val dataUrls = ArrayList<String>()
                for (path in paths) {
                    if (imageBudget <= 0) break
                    val dataUrl = ImageUtils.toDataUrl(File(path))
                    if (dataUrl != null) {
                        dataUrls += dataUrl
                        imageBudget -= 1
                    }
                }
                val content = message.content.trim()
                if (content.isNotEmpty() || dataUrls.isNotEmpty()) {
                    newestFirst += ApiMessage(role = MessageRole.USER, content = content, imageDataUrls = dataUrls)
                }
            } else {
                newestFirst += ApiMessage(role = MessageRole.ASSISTANT, content = message.content)
            }
        }
        newestFirst.reverse()
        PersonaPrompting.withSystemMessage(newestFirst, persona)
    }

    private fun emitEvent(message: String) {
        _events.tryEmit(message)
    }

    private inline fun <T> MutableStateFlow<T>.updateAndGet(transform: (T) -> T): T {
        while (true) {
            val prev = value
            val next = transform(prev)
            if (compareAndSet(prev, next)) return next
        }
    }

    companion object {
        const val MAX_ATTACHMENTS = 4
        private const val MAX_HISTORY_MESSAGES = 40
        private const val MAX_HISTORY_IMAGES = 6
    }
}
