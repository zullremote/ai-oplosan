package ai.bayurizki.oplosan.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ai.bayurizki.oplosan.OplosanApp
import ai.bayurizki.oplosan.data.ChatRepository
import ai.bayurizki.oplosan.data.DiscussionParticipant
import ai.bayurizki.oplosan.data.DiscussionReplyTarget
import ai.bayurizki.oplosan.data.DiscussionSettingsState
import ai.bayurizki.oplosan.data.DiscussionStyle
import ai.bayurizki.oplosan.data.MessageEntity
import ai.bayurizki.oplosan.data.MessageRole
import ai.bayurizki.oplosan.data.MessageStatus
import ai.bayurizki.oplosan.data.Persona
import ai.bayurizki.oplosan.data.ResponseMeta
import ai.bayurizki.oplosan.data.RoutingMode
import ai.bayurizki.oplosan.data.SessionEntity
import ai.bayurizki.oplosan.data.SessionType
import ai.bayurizki.oplosan.data.TongkronganRole
import ai.bayurizki.oplosan.media.ImageUtils
import ai.bayurizki.oplosan.network.ApiMessage
import ai.bayurizki.oplosan.network.ApiStreamEvent
import ai.bayurizki.oplosan.network.DiscussionHistoryEntry
import ai.bayurizki.oplosan.network.DiscussionOrchestrator
import ai.bayurizki.oplosan.network.DiscussionTurn
import ai.bayurizki.oplosan.network.DiscussionTurnOutcome
import ai.bayurizki.oplosan.network.PersonaPrompting
import ai.bayurizki.oplosan.network.ProviderFailure
import ai.bayurizki.oplosan.network.RouteEvent
import ai.bayurizki.oplosan.network.WaterfallRouter
import ai.bayurizki.oplosan.util.AppConsoleLogger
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
    val finalMessageId: String? = null,
    /** True while a Diskusi AI participant is preparing or streaming its turn. */
    val discussion: Boolean = false,
    val round: Int = 1,
    val totalRounds: Int = 1,
    val turnIndex: Int = 1,
    val totalTurns: Int = 1
) {
    val isGenerating: Boolean get() = phase == DraftPhase.ROUTING || phase == DraftPhase.STREAMING
}

data class PendingAttachment(val path: String, val sizeBytes: Long)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as OplosanApp).container
    private val repository = container.chatRepository

    /** Main Chat AI screen history: only sessions with sessionType = CHAT. */
    val chatSessions: StateFlow<List<SessionEntity>> = repository.observeChatSessions()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Dedicated Diskusi AI screen history: only sessions with sessionType = DISKUSI. */
    val discussionSessions: StateFlow<List<SessionEntity>> = repository.observeDiscussionSessions()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _currentSessionId = MutableStateFlow<String?>(null)
    val currentSessionId: StateFlow<String?> = _currentSessionId.asStateFlow()

    private val _currentSessionType = MutableStateFlow(SessionType.CHAT)
    val currentSessionType: StateFlow<String> = _currentSessionType.asStateFlow()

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

    /** Diskusi AI settings sheet state: style, rounds, and temporary participant exclusions. */
    private val _discussionSettings = MutableStateFlow(DiscussionSettingsState())
    val discussionSettings: StateFlow<DiscussionSettingsState> = _discussionSettings.asStateFlow()

    /** Message being quoted/replied to on the Diskusi AI screen. */
    private val _discussionReplyTarget = MutableStateFlow<DiscussionReplyTarget?>(null)
    val discussionReplyTarget: StateFlow<DiscussionReplyTarget?> = _discussionReplyTarget.asStateFlow()

    private var streamJob: Job? = null

    init {
        // Open the most recent CHAT conversation on cold start; Diskusi AI has its own screen.
        viewModelScope.launch {
            _currentSessionId.value = repository.latestSessionId(SessionType.CHAT)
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

    fun toggleDiscussionParticipant(id: String) {
        _discussionSettings.update { it.toggleParticipant(id) }
    }

    fun setDiscussionRounds(rounds: Int) {
        _discussionSettings.update { it.withRounds(rounds) }
    }

    fun setDiscussionStyle(style: DiscussionStyle) {
        _discussionSettings.update { it.withStyle(style) }
    }

    fun insertMention(mentionText: String) {
        _input.value = DiscussionOrchestrator.insertMention(_input.value, mentionText)
    }

    fun setReplyTarget(message: MessageEntity) {
        val sender = when (message.role) {
            MessageRole.USER -> "Anda"
            MessageRole.SYSTEM -> "Sistem"
            else -> buildString {
                append(message.providerLabel ?: "Peserta")
                message.discussionRole?.takeIf { it.isNotBlank() }?.let {
                    append(" (")
                    append(it)
                    append(")")
                }
            }
        }
        val normalized = message.content.replace(Regex("\\s+"), " ").trim()
        val rawSnippet = normalized.ifBlank {
            if (ChatRepository.hasAttachments(message.attachments)) "Gambar terlampir" else ""
        }
        val snippet = if (rawSnippet.length > 90) {
            rawSnippet.take(90).trimEnd() + "..."
        } else {
            rawSnippet
        }
        _discussionReplyTarget.value = DiscussionReplyTarget(
            messageId = message.id,
            senderName = sender,
            snippet = snippet,
            providerId = message.providerId,
            providerLabel = message.providerLabel,
            model = message.model
        )
    }

    fun clearReplyTarget() {
        _discussionReplyTarget.value = null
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

    /** Sends a regular chat turn (Oplosan / Arena Pro) into a CHAT session. */
    fun sendMessage() = sendUserMessage(SessionType.CHAT)

    /** Sends a discussion topic into a DISKUSI session on the dedicated screen. */
    fun sendDiscussionMessage() = sendUserMessage(SessionType.DISKUSI)

    private fun sendUserMessage(sessionType: String) {
        val normalizedType = SessionType.normalize(sessionType)
        val existingDraft = _draft.value
        if (existingDraft != null && existingDraft.sessionId == _currentSessionId.value && existingDraft.isGenerating) return

        if (_attachingCount.value > 0) {
            emitEvent("Tunggu pemrosesan gambar selesai.")
            return
        }
        val text = _input.value.trim()
        val attachments = _pendingAttachments.value.map { it.path }
        if (text.isEmpty() && attachments.isEmpty()) return
        val replyTarget = if (normalizedType == SessionType.DISKUSI) _discussionReplyTarget.value else null

        _input.value = ""
        _pendingAttachments.value = emptyList()
        if (normalizedType == SessionType.DISKUSI) {
            _discussionReplyTarget.value = null
        }

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val currentId = _currentSessionId.value
            val currentSession = currentId?.let { repository.getSession(it) }
            _currentSessionType.value = normalizedType
            val targetSessionId: String
            if (currentSession == null || currentSession.sessionType != normalizedType) {
                // A session of the other type must never receive messages from this screen.
                val newId = UUID.randomUUID().toString()
                val userMessage = MessageEntity(
                    id = UUID.randomUUID().toString(),
                    sessionId = newId,
                    role = MessageRole.USER,
                    content = text,
                    attachments = ChatRepository.encodeAttachments(attachments),
                    replyToMessageId = replyTarget?.messageId,
                    replyToSender = replyTarget?.senderName,
                    replyToSnippet = replyTarget?.snippet,
                    createdAt = now
                )
                repository.createSessionWithFirstMessage(
                    sessionId = newId,
                    title = ChatRepository.buildTitle(text, attachments.isNotEmpty()),
                    userMessage = userMessage,
                    sessionType = normalizedType,
                    now = now
                )
                _currentSessionId.value = newId
                targetSessionId = newId
            } else {
                val userMessage = MessageEntity(
                    id = UUID.randomUUID().toString(),
                    sessionId = currentId,
                    role = MessageRole.USER,
                    content = text,
                    attachments = ChatRepository.encodeAttachments(attachments),
                    replyToMessageId = replyTarget?.messageId,
                    replyToSender = replyTarget?.senderName,
                    replyToSnippet = replyTarget?.snippet,
                    createdAt = now
                )
                repository.addMessage(userMessage, now)
                targetSessionId = currentId
            }
            if (normalizedType == SessionType.DISKUSI) {
                launchDiscussion(
                    sessionId = targetSessionId,
                    rounds = _discussionSettings.value.rounds,
                    userText = text,
                    replyTarget = replyTarget
                )
            } else {
                launchGeneration(targetSessionId)
            }
        }
    }

    /** Retries the last turn after an error that happened before any assistant answer was saved. */
    fun retryLast() {
        val sessionId = _currentSessionId.value ?: return
        val current = _draft.value
        if (current != null && current.sessionId == sessionId && current.isGenerating) return
        if (_currentSessionType.value == SessionType.DISKUSI) {
            launchDiscussion(sessionId, rounds = _discussionSettings.value.rounds)
        } else {
            launchGeneration(sessionId)
        }
    }

    /** Runs one more full round of the current discussion without needing a new user prompt. */
    fun continueDiscussionRound() {
        if (_currentSessionType.value != SessionType.DISKUSI) return
        val sessionId = _currentSessionId.value ?: return
        val current = _draft.value
        if (current != null && current.sessionId == sessionId && current.isGenerating) return
        launchDiscussion(
            sessionId = sessionId,
            rounds = 1,
            instruction = DiscussionOrchestrator.FOLLOW_UP_INSTRUCTION
        )
    }

    /** Asks the first active discussion participant to summarize the main points. */
    fun makeDiscussionConclusion() {
        if (_currentSessionType.value != SessionType.DISKUSI) return
        val sessionId = _currentSessionId.value ?: return
        val current = _draft.value
        if (current != null && current.sessionId == sessionId && current.isGenerating) return
        val first = activeDiscussionParticipants().firstOrNull()
        if (first == null) {
            emitEvent("Belum ada peserta Diskusi AI yang siap.")
            return
        }
        launchDiscussion(
            sessionId = sessionId,
            rounds = 1,
            instruction = DiscussionOrchestrator.CONCLUSION_INSTRUCTION,
            participantsOverride = listOf(first)
        )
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

    fun newConversation(type: String = _currentSessionType.value) {
        val normalizedType = SessionType.normalize(type)
        streamJob?.cancel()
        _draft.value = null
        _currentSessionType.value = normalizedType
        _currentSessionId.value = null
        _input.value = ""
        _pendingAttachments.value.forEach { runCatching { File(it.path).delete() } }
        _pendingAttachments.value = emptyList()
        _discussionSettings.value = DiscussionSettingsState()
        _discussionReplyTarget.value = null
    }

    /** Switches between the dedicated Chat AI and Diskusi AI screens and loads matching history. */
    fun switchSessionType(type: String) {
        val normalizedType = SessionType.normalize(type)
        val sameType = _currentSessionType.value == normalizedType
        if (sameType && _currentSessionId.value != null) return

        if (!sameType) {
            streamJob?.cancel()
            _draft.value = null
            _input.value = ""
            _pendingAttachments.value.forEach { runCatching { File(it.path).delete() } }
            _pendingAttachments.value = emptyList()
            _discussionSettings.value = DiscussionSettingsState()
            _discussionReplyTarget.value = null
        }
        _currentSessionType.value = normalizedType
        val cached = if (normalizedType == SessionType.DISKUSI) {
            discussionSessions.value
        } else {
            chatSessions.value
        }
        _currentSessionId.value = cached.firstOrNull()?.id
        if (_currentSessionId.value == null) {
            viewModelScope.launch {
                val latest = repository.latestSessionId(normalizedType)
                if (_currentSessionType.value == normalizedType && _currentSessionId.value == null) {
                    _currentSessionId.value = latest
                }
            }
        }
    }

    fun selectSession(sessionId: String) {
        val targetType = when {
            chatSessions.value.any { it.id == sessionId } -> SessionType.CHAT
            discussionSessions.value.any { it.id == sessionId } -> SessionType.DISKUSI
            else -> _currentSessionType.value
        }
        if (sessionId == _currentSessionId.value && targetType == _currentSessionType.value) return
        streamJob?.cancel()
        _draft.value = null
        _currentSessionType.value = targetType
        _currentSessionId.value = sessionId
        _discussionReplyTarget.value = null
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
                _currentSessionId.value = repository.latestSessionId(_currentSessionType.value)
            }
            emitEvent("Percakapan dihapus.")
        }
    }

    private fun activeDiscussionParticipants(): List<DiscussionParticipant> {
        val settings = container.settingsStore.settings.value
        val health = container.healthStore.health.value
        val excluded = _discussionSettings.value.excludedParticipantIds
        return DiscussionOrchestrator.readyParticipants(settings, health)
            .filterNot { it.slot.id in excluded }
    }

    private fun participantMeta(
        participant: DiscussionParticipant,
        role: TongkronganRole? = null
    ): ResponseMeta = ResponseMeta(
        providerId = participant.slot.id,
        providerLabel = participant.slot.label,
        model = participant.model,
        mode = RoutingMode.DISKUSI,
        fallback = false,
        discussionRole = role?.label
    )

    private fun launchDiscussion(
        sessionId: String,
        rounds: Int,
        instruction: String? = null,
        participantsOverride: List<DiscussionParticipant>? = null,
        userText: String? = null,
        replyTarget: DiscussionReplyTarget? = null
    ) {
        val previous = sessionJobOrNull()
        previous?.cancel()

        val participants = participantsOverride ?: activeDiscussionParticipants()
        if (participants.isEmpty()) {
            emitEvent("Belum ada peserta Diskusi AI yang siap. Uji koneksi provider di Pengaturan.")
            _draft.value = ChatDraft(
                streamId = UUID.randomUUID().toString(),
                sessionId = sessionId,
                phase = DraftPhase.ERROR,
                errorMessage = "Belum ada peserta Diskusi AI yang aktif. Pastikan slot provider berstatus Siap dan minimal satu peserta dicentang.",
                attemptLabel = "Diskusi AI",
                discussion = true
            )
            return
        }

        val style = _discussionSettings.value.style
        val roles = if (style == DiscussionStyle.TONGKRONGAN) {
            DiscussionOrchestrator.tongkronganRoles(participants)
        } else {
            emptyMap()
        }
        val targeted = if (participantsOverride != null) {
            participants
        } else {
            DiscussionOrchestrator.prioritizeParticipants(
                participants = participants,
                text = userText,
                replyProviderId = replyTarget?.providerId,
                replyProviderLabel = replyTarget?.providerLabel,
                roles = roles
            )
        }
        if (targeted.size != participants.size || targeted.firstOrNull()?.slot?.id != participants.firstOrNull()?.slot?.id) {
            AppConsoleLogger.info(
                "DISKUSI",
                "Prioritas giliran: ${targeted.joinToString { it.slot.label }}"
            )
        }
        val turns = DiscussionOrchestrator.buildQueue(
            participants = targeted,
            rounds = rounds,
            style = style,
            roleOverrides = roles
        )
        if (turns.isEmpty()) return
        val totalTurns = turns.size
        val totalRounds = turns.maxOf { it.round }

        val job = viewModelScope.launch {
            previous?.cancelAndJoin()

            val settingsSnapshot = container.settingsStore.settings.value
            val persona = settingsSnapshot.activePersona()
            var turnCounter = 0
            var activeStreamId = ""

            try {
                DiscussionOrchestrator.runQueue(
                    turns = turns,
                    onTurnStart = { turn ->
                        turnCounter += 1
                        activeStreamId = UUID.randomUUID().toString()
                        AppConsoleLogger.info(
                            "DISKUSI",
                            "Giliran ${turnCounter}/${totalTurns} ronde ${turn.round}/${totalRounds}: " +
                                "${turn.participant.slot.label} (${turn.participant.model})" +
                                (turn.role?.let { " role=${it.label}" } ?: "")
                        )
                        _draft.value = ChatDraft(
                            streamId = activeStreamId,
                            sessionId = sessionId,
                            phase = DraftPhase.ROUTING,
                            meta = participantMeta(turn.participant, turn.role),
                            attemptLabel = turn.participant.slot.label,
                            discussion = true,
                            round = turn.round,
                            totalRounds = totalRounds,
                            turnIndex = turnCounter,
                            totalTurns = totalTurns
                        )
                    },
                    performTurn = { turn ->
                        runDiscussionTurn(
                            sessionId = sessionId,
                            streamId = activeStreamId,
                            turn = turn,
                            persona = persona,
                            instruction = instruction,
                            style = style
                        )
                    },
                    onTurnResult = { turn, outcome ->
                        val meta = participantMeta(turn.participant, turn.role)
                        when (outcome) {
                            is DiscussionTurnOutcome.Completed -> repository.addAssistantMessage(
                                sessionId = sessionId,
                                content = outcome.content,
                                meta = meta,
                                status = if (outcome.partial) MessageStatus.PARTIAL else MessageStatus.COMPLETED
                            )
                            is DiscussionTurnOutcome.Busy -> repository.addSystemNotice(
                                sessionId = sessionId,
                                content = DiscussionOrchestrator.busyNotice(turn.participant.slot.label)
                            )
                            is DiscussionTurnOutcome.Failed -> {
                                AppConsoleLogger.warn(
                                    "DISKUSI",
                                    "Giliran ${turn.participant.slot.label} gagal: ${outcome.message}; skip peserta berikutnya."
                                )
                                repository.addSystemNotice(
                                    sessionId = sessionId,
                                    content = DiscussionOrchestrator.busyNotice(turn.participant.slot.label)
                                )
                            }
                        }
                    }
                )
                _draft.update { current ->
                    if (current?.sessionId == sessionId && current.discussion) null else current
                }
            } catch (ce: CancellationException) {
                _draft.update { current ->
                    if (current?.sessionId == sessionId && current.discussion) null else current
                }
                throw ce
            } catch (t: Throwable) {
                _draft.update { current ->
                    if (current?.sessionId != sessionId || !current.discussion) current
                    else current.copy(
                        phase = DraftPhase.ERROR,
                        errorMessage = t.message ?: "Terjadi kesalahan tak terduga."
                    )
                }
            }
        }
        streamJob = job
    }

    private fun sessionJobOrNull(): Job? = streamJob

    private suspend fun buildDiscussionHistory(sessionId: String): List<DiscussionHistoryEntry> =
        withContext(Dispatchers.IO) {
            val history = repository.getMessages(sessionId)
            var imageBudget = MAX_HISTORY_IMAGES
            val reversed = ArrayList<DiscussionHistoryEntry>(history.size)
            for (message in history.asReversed()) {
                when (message.role) {
                    MessageRole.USER -> {
                        val dataUrls = ArrayList<String>()
                        ChatRepository.parseAttachments(message.attachments).forEach { path ->
                            if (imageBudget > 0) {
                                val dataUrl = ImageUtils.toDataUrl(File(path))
                                if (dataUrl != null) {
                                    dataUrls += dataUrl
                                    imageBudget -= 1
                                }
                            }
                        }
                        val content = message.content.trim().ifBlank {
                            if (dataUrls.isNotEmpty()) "Analisis gambar terlampir." else ""
                        }
                        if (content.isNotEmpty() || dataUrls.isNotEmpty()) {
                            reversed += DiscussionHistoryEntry(
                                role = MessageRole.USER,
                                content = content,
                                replyToSender = message.replyToSender,
                                replyToSnippet = message.replyToSnippet,
                                imageDataUrls = dataUrls
                            )
                        }
                    }
                    MessageRole.ASSISTANT -> {
                        if (message.status != MessageStatus.ERROR && message.content.isNotBlank()) {
                            reversed += DiscussionHistoryEntry(
                                role = MessageRole.ASSISTANT,
                                content = message.content,
                                providerLabel = message.providerLabel,
                                model = message.model
                            )
                        }
                    }
                }
            }
            reversed.reverse()
            reversed
        }

    private suspend fun runDiscussionTurn(
        sessionId: String,
        streamId: String,
        turn: DiscussionTurn,
        persona: Persona,
        instruction: String?,
        style: DiscussionStyle
    ): DiscussionTurnOutcome {
        val participant = turn.participant
        val slot = participant.slot
        val meta = participantMeta(participant, turn.role)
        val entries = buildDiscussionHistory(sessionId)
        val request = DiscussionOrchestrator.buildMessages(
            history = entries,
            current = participant,
            persona = persona,
            instruction = instruction,
            style = style,
            role = turn.role
        )

        val accumulated = StringBuilder()
        var failure: ProviderFailure? = null
        try {
            val maxTokens = if (style == DiscussionStyle.TONGKRONGAN) {
                DiscussionOrchestrator.TONGKRONGAN_MAX_TOKENS
            } else {
                null
            }
            container.apiClient.stream(
                slot = slot,
                model = participant.model,
                messages = request,
                maxTokens = maxTokens,
                firstTokenTimeoutMs = DiscussionOrchestrator.FIRST_TOKEN_TIMEOUT_MS
            ).collect { event ->
                when (event) {
                    is ApiStreamEvent.Delta -> {
                        if (accumulated.isEmpty()) container.healthStore.markReady(slot.id)
                        accumulated.append(event.text)
                        val snapshot = accumulated.toString()
                        _draft.update { current ->
                            if (current?.streamId != streamId) current
                            else current.copy(
                                phase = DraftPhase.STREAMING,
                                text = snapshot,
                                meta = meta,
                                attemptLabel = slot.label,
                                errorMessage = null
                            )
                        }
                    }
                    is ApiStreamEvent.Completed -> Unit
                    is ApiStreamEvent.Error -> failure = event.failure
                }
            }
        } catch (ce: CancellationException) {
            val partial = accumulated.toString()
            if (partial.isNotBlank()) {
                withContext(NonCancellable) {
                    repository.addAssistantMessage(
                        sessionId = sessionId,
                        content = partial,
                        meta = meta,
                        status = MessageStatus.STOPPED
                    )
                }
            }
            throw ce
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            failure = ProviderFailure(
                message = t.message?.take(200).orEmpty().ifBlank { "Terjadi kesalahan tak terduga." },
                retryable = true
            )
        }

        val error = failure
        val text = accumulated.toString()
        if (error != null) {
            applyDiscussionHealthFailure(slot, error)
            val cause = DiscussionOrchestrator.busyFailureCause(error)
            if (text.isNotBlank()) {
                AppConsoleLogger.warn(
                    "DISKUSI",
                    "Aliran ${slot.label} (${participant.model}) terputus setelah token pertama: $cause"
                )
                return DiscussionTurnOutcome.Completed(text, partial = true)
            }
            AppConsoleLogger.warn(
                "DISKUSI",
                "Skip ${slot.label} (${participant.model}): $cause; lanjut peserta berikutnya tanpa jeda."
            )
            return DiscussionTurnOutcome.Busy(cause)
        }
        if (text.isBlank()) {
            AppConsoleLogger.warn(
                "DISKUSI",
                "Skip ${slot.label} (${participant.model}): Respons kosong; lanjut peserta berikutnya tanpa jeda."
            )
            return DiscussionTurnOutcome.Busy("Respons kosong")
        }
        container.healthStore.markReady(slot.id)
        return DiscussionTurnOutcome.Completed(text)
    }

    private fun applyDiscussionHealthFailure(
        slot: ai.bayurizki.oplosan.data.ProviderSlot,
        failure: ProviderFailure
    ) {
        when (failure.httpCode) {
            429 -> container.healthStore.markCooldown(
                id = slot.id,
                retryAfterSeconds = failure.retryAfterSeconds ?: WaterfallRouter.DEFAULT_COOLDOWN_SECONDS,
                message = failure.message
            )
            401, 402, 403 -> container.healthStore.markQuotaExhausted(slot.id, failure.message)
            else -> Unit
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
