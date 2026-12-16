package ai.bayurizki.oplosan.network

import ai.bayurizki.oplosan.data.AppSettings
import ai.bayurizki.oplosan.data.ArenaModels
import ai.bayurizki.oplosan.data.DiscussionParticipant
import ai.bayurizki.oplosan.data.DiscussionSettingsState
import ai.bayurizki.oplosan.data.DiscussionStyle
import ai.bayurizki.oplosan.data.HealthKind
import ai.bayurizki.oplosan.data.MessageRole
import ai.bayurizki.oplosan.data.Persona
import ai.bayurizki.oplosan.data.ProviderDefaults
import ai.bayurizki.oplosan.data.SlotHealth
import ai.bayurizki.oplosan.data.TongkronganRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** One message of the discussion transcript used to build each speaker's payload. */
data class DiscussionHistoryEntry(
    val role: String,
    val content: String,
    val providerLabel: String? = null,
    val model: String? = null
)

/** One scheduled speaker turn in a group discussion round. */
data class DiscussionTurn(
    val round: Int,
    val participant: DiscussionParticipant,
    /** Assigned casual role in Tongkrongan mode; null in Panel Serius mode. */
    val role: TongkronganRole? = null
)

sealed interface DiscussionTurnOutcome {
    data class Completed(val content: String, val partial: Boolean = false) : DiscussionTurnOutcome
    data class Failed(val message: String, val httpCode: Int? = null) : DiscussionTurnOutcome

    /** Participant timed out / got HTTP 429/402 / had a network issue; skip casually to the next. */
    data class Busy(val cause: String) : DiscussionTurnOutcome
}

/**
 * Pure turn-queue builder and payload composer for the Diskusi AI group mode.
 *
 * Participants are taken from verified ("Siap") provider slots in their configured order. Each
 * turn gets the discussion moderator prompt combined with the active persona, plus the transcript
 * of previous speakers formatted as `[<Label Provider> - <Model ID>]: <content>`.
 */
object DiscussionOrchestrator {
    const val INTER_TURN_DELAY_MS = 1500L
    const val FIRST_TOKEN_TIMEOUT_MS = 5_000L
    const val DEFAULT_ROUNDS = DiscussionSettingsState.DEFAULT_ROUNDS
    val ROUND_OPTIONS: List<Int> = DiscussionSettingsState.ROUND_OPTIONS
    const val TONGKRONGAN_MAX_TOKENS = PersonaPrompting.TONGKRONGAN_MAX_TOKENS
    const val MODERATOR_SYSTEM_PROMPT = PersonaPrompting.MODERATOR_SYSTEM_PROMPT
    const val TONGKRONGAN_SYSTEM_PROMPT = PersonaPrompting.TONGKRONGAN_SYSTEM_PROMPT

    const val DEFAULT_TURN_INSTRUCTION =
        "Berikan tanggapan Anda untuk topik diskusi di atas. Tanggapi argumen peserta sebelumnya " +
            "secara ringkas, kritis, dan objektif, dan jangan mengulang poin yang sama."

    const val FOLLOW_UP_INSTRUCTION =
        "Ini putaran lanjutan diskusi. Tanggapi perkembangan argumen terbaru dari peserta lain " +
            "secara ringkas, kritis, dan objektif tanpa mengulang poin yang sudah disampaikan."

    const val CONCLUSION_INSTRUCTION =
        "Rangkum poin-poin utama hasil diskusi di atas: temukan titik temu, perbedaan pendapat " +
            "yang masih terbuka, dan kesimpulan yang bisa diambil. Susun secara ringkas, objektif, " +
            "dan terstruktur dalam poin-poin."

    private const val MAX_TRANSCRIPT_ENTRIES = 40

    /** Lists enabled, configured and health-ready ("Siap") provider slots in priority order. */
    fun readyParticipants(
        settings: AppSettings,
        health: Map<String, SlotHealth>,
        now: Long = System.currentTimeMillis()
    ): List<DiscussionParticipant> = settings.providers.mapNotNull { slot ->
        if (!slot.enabled || slot.apiKey.isBlank()) return@mapNotNull null
        if (!isReady(health[slot.id], now)) return@mapNotNull null
        val model = if (ProviderDefaults.isArenaSlot(slot)) {
            settings.arenaModel.trim().ifBlank { ArenaModels.DEFAULT_ID }
        } else {
            slot.model.trim()
        }
        if (model.isEmpty()) return@mapNotNull null
        DiscussionParticipant(slot = slot, model = model)
    }

    private fun isReady(entry: SlotHealth?, now: Long): Boolean {
        if (entry == null) return true
        return when (entry.kind) {
            HealthKind.READY -> true
            HealthKind.COOLDOWN_429 -> now >= entry.untilMillis
            HealthKind.QUOTA_EXHAUSTED, HealthKind.UNVERIFIED -> false
        }
    }

    /** Casual skip note stored as a system bubble when a participant is busy or fails fast. */
    fun busyNotice(providerLabel: String): String = "Lanjut dulu, $providerLabel sedang sibuk"

    /** Human-readable original failure reason for App Console Log. */
    fun busyFailureCause(failure: ProviderFailure): String = when {
        failure.timedOut || failure.message.startsWith("Timeout > ") ->
            "Timeout > ${FIRST_TOKEN_TIMEOUT_MS}ms"
        failure.httpCode == 429 -> "HTTP 429 Rate Limit"
        failure.httpCode == 402 -> "HTTP 402 Quota Habis"
        failure.httpCode != null -> "HTTP ${failure.httpCode} ${failure.message}"
        else -> failure.message
    }

    /** Assigns Tongkrongan roles automatically by the active participants' checked order. */
    fun tongkronganRoles(participants: List<DiscussionParticipant>): Map<String, TongkronganRole> =
        participants.mapIndexed { index, participant ->
            participant.slot.id to TongkronganRole.forParticipantIndex(index)
        }.toMap()

    /**
     * Builds the sequential queue: round 1 speakers in order, then round 2, up to [rounds].
     * In Tongkrongan mode each speaker carries its role according to active participant order.
     */
    fun buildQueue(
        participants: List<DiscussionParticipant>,
        rounds: Int,
        style: DiscussionStyle = DiscussionStyle.TONGKRONGAN
    ): List<DiscussionTurn> {
        val safeRounds = rounds.coerceAtLeast(0)
        if (participants.isEmpty() || safeRounds == 0) return emptyList()
        val roles = if (style == DiscussionStyle.TONGKRONGAN) {
            tongkronganRoles(participants)
        } else {
            emptyMap()
        }
        return buildList {
            for (round in 1..safeRounds) {
                participants.forEach { participant ->
                    add(
                        DiscussionTurn(
                            round = round,
                            participant = participant,
                            role = roles[participant.slot.id]
                        )
                    )
                }
            }
        }
    }

    fun formatHistoryEntry(label: String, model: String, content: String): String =
        "[$label - $model]: ${content.trim()}"

    /** Moderator or Tongkrongan prompt combined with the active persona's instruction when present. */
    fun combinedSystemPrompt(
        persona: Persona,
        style: DiscussionStyle = DiscussionStyle.PANEL_SERIUS,
        role: TongkronganRole? = null
    ): String = PersonaPrompting.discussionSystemPrompt(persona, style, role)

    /** Composes the request payload for [current]'s turn from the persisted discussion history. */
    fun buildMessages(
        history: List<DiscussionHistoryEntry>,
        current: DiscussionParticipant,
        persona: Persona,
        instruction: String? = null,
        style: DiscussionStyle = DiscussionStyle.TONGKRONGAN,
        role: TongkronganRole? = null
    ): List<ApiMessage> {
        val transcript = history.mapNotNull { entry ->
            val content = entry.content.trim()
            if (content.isEmpty()) return@mapNotNull null
            when (entry.role) {
                MessageRole.USER -> "Pengguna: $content"
                MessageRole.ASSISTANT -> formatHistoryEntry(
                    label = entry.providerLabel?.takeIf { it.isNotBlank() } ?: "Peserta",
                    model = entry.model?.takeIf { it.isNotBlank() } ?: "model",
                    content = content
                )
                else -> null
            }
        }.takeLast(MAX_TRANSCRIPT_ENTRIES)

        val turnInstruction = instruction?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_TURN_INSTRUCTION
        val prompt = buildString {
            append("Topik dan riwayat diskusi:\n\n")
            if (transcript.isEmpty()) {
                append("Belum ada riwayat diskusi.")
            } else {
                append(transcript.joinToString("\n\n"))
            }
            append("\n\nSekarang giliran Anda sebagai ")
            append(current.badgeLabel)
            append(". ")
            append(turnInstruction)
        }

        return listOf(
            ApiMessage(
                role = PersonaPrompting.SYSTEM_ROLE,
                content = PersonaPrompting.discussionSystemPrompt(persona, style, role)
            ),
            ApiMessage(role = MessageRole.USER, content = prompt)
        )
    }

    /**
     * Runs turns strictly in order with an optional pause between speakers. A failed turn is
     * reported through [onTurnResult] and never cancels the remaining queue; cancellation still
     * propagates immediately so Stop Generate halts the whole discussion.
     */
    suspend fun runQueue(
        turns: List<DiscussionTurn>,
        delayMillis: Long = INTER_TURN_DELAY_MS,
        onTurnStart: suspend (DiscussionTurn) -> Unit = {},
        onTurnResult: suspend (DiscussionTurn, DiscussionTurnOutcome) -> Unit = { _, _ -> },
        performTurn: suspend (DiscussionTurn) -> DiscussionTurnOutcome
    ) {
        var skipDelayForNext = false
        turns.forEachIndexed { index, turn ->
            onTurnStart(turn)
            if (index > 0 && delayMillis > 0 && !skipDelayForNext) delay(delayMillis)
            val outcome = try {
                performTurn(turn)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                DiscussionTurnOutcome.Failed(
                    message = t.message?.take(240).orEmpty().ifBlank { "Terjadi kesalahan tak terduga." }
                )
            }
            onTurnResult(turn, outcome)
            // Busy/failed participants are skipped without adding another inter-speaker pause.
            skipDelayForNext = outcome is DiscussionTurnOutcome.Busy ||
                outcome is DiscussionTurnOutcome.Failed
        }
    }
}
