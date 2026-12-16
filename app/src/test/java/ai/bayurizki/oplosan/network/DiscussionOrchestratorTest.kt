package ai.bayurizki.oplosan.network

import ai.bayurizki.oplosan.data.AppSettings
import ai.bayurizki.oplosan.data.DiscussionFormat
import ai.bayurizki.oplosan.data.DiscussionParticipant
import ai.bayurizki.oplosan.data.DiscussionStyle
import ai.bayurizki.oplosan.data.HealthKind
import ai.bayurizki.oplosan.data.MessageRole
import ai.bayurizki.oplosan.data.Persona
import ai.bayurizki.oplosan.data.ProviderDefaults
import ai.bayurizki.oplosan.data.ProviderSlot
import ai.bayurizki.oplosan.data.RoutingMode
import ai.bayurizki.oplosan.data.SlotHealth
import ai.bayurizki.oplosan.data.TongkronganRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscussionOrchestratorTest {

    private fun slot(
        id: String,
        label: String,
        apiKey: String = "key",
        model: String = "model-$id",
        enabled: Boolean = true,
        builtIn: Boolean = false
    ) = ProviderSlot(
        id = id,
        label = label,
        baseUrl = "https://example.test/v1",
        apiKey = apiKey,
        model = model,
        enabled = enabled,
        builtIn = builtIn
    )

    private fun participant(id: String, label: String = "Provider $id", model: String = "m-$id") =
        DiscussionParticipant(slot = slot(id, label), model = model)

    @Test
    fun `ready participants include only verified configured enabled slots in order`() {
        val now = 1_000_000L
        val arena = ProviderSlot(
            id = ProviderDefaults.ARENA_1_ID,
            label = "Arena Key 1",
            baseUrl = ProviderDefaults.ARENA_BASE_URL,
            apiKey = "arena-key",
            model = ProviderDefaults.ARENA_MODEL,
            enabled = true,
            builtIn = true,
            group = ai.bayurizki.oplosan.data.ProviderGroup.ARENA
        )
        val settings = AppSettings(
            providers = listOf(
                slot("gemini", "Google Gemini", apiKey = "g-key", model = "gemini-3.8-flash"),
                slot("blank", "Tanpa Key", apiKey = ""),
                slot("disabled", "Nonaktif", enabled = false),
                slot("unverified", "Belum Uji"),
                slot("cooldown_future", "Cooldown"),
                slot("cooldown_past", "Pulih"),
                arena
            ),
            routingMode = RoutingMode.OPLOSAN,
            arenaModel = "claude-sonnet-5-5"
        )
        val health = mapOf(
            "unverified" to SlotHealth(HealthKind.UNVERIFIED),
            "cooldown_future" to SlotHealth(HealthKind.COOLDOWN_429, untilMillis = now + 10_000L),
            "cooldown_past" to SlotHealth(HealthKind.COOLDOWN_429, untilMillis = now - 1_000L)
        )

        val ready = DiscussionOrchestrator.readyParticipants(settings, health, now)

        assertEquals(listOf("gemini", "cooldown_past", ProviderDefaults.ARENA_1_ID), ready.map { it.slot.id })
        assertEquals("gemini-3.8-flash", ready[0].model)
        assertEquals("claude-sonnet-5-5", ready.last().model)
        assertEquals("Arena Key 1 - claude-sonnet-5-5", ready.last().badgeLabel)
        assertEquals("Arena Key 1 \u2022 claude-sonnet-5-5", ready.last().headerLabel)
    }

    @Test
    fun `discussion bubble header uses bullet while payload keeps dash label`() {
        val current = participant("x", "Mock Alpha", "mock-alpha")
        assertEquals("Mock Alpha - mock-alpha", current.badgeLabel)
        assertEquals("Mock Alpha \u2022 mock-alpha", current.headerLabel)
    }

    @Test
    fun `turn queue orders speakers sequentially for each selected round`() {
        val speakers = listOf(
            participant("a"),
            participant("b"),
            participant("c")
        )
        val turns = DiscussionOrchestrator.buildQueue(speakers, rounds = 2)

        assertEquals(6, turns.size)
        assertEquals(
            listOf("a", "b", "c", "a", "b", "c"),
            turns.map { it.participant.slot.id }
        )
        assertEquals(listOf(1, 1, 1, 2, 2, 2), turns.map { it.round })
        assertTrue(DiscussionOrchestrator.buildQueue(emptyList(), 2).isEmpty())
        assertTrue(DiscussionOrchestrator.buildQueue(speakers, 0).isEmpty())
    }

    @Test
    fun `payload combines moderator prompt persona and labeled history`() {
        val persona = Persona(
            id = "custom_1",
            name = "Analis Kritis",
            description = "Kritis",
            systemPrompt = "Selalu sebutkan asumsi penting."
        )
        val current = participant("c", "OpenCode Free", "deepseek-v4.1-flash-free")
        val history = listOf(
            DiscussionHistoryEntry(MessageRole.USER, "Apakah SQLite cocok untuk aplikasi ini?"),
            DiscussionHistoryEntry(
                role = MessageRole.ASSISTANT,
                content = "Cocok untuk data lokal.",
                providerLabel = "Google Gemini",
                model = "gemini-3.8-flash"
            ),
            DiscussionHistoryEntry(
                role = MessageRole.ASSISTANT,
                content = "Tapi perlu perhatikan migrasi.",
                providerLabel = "Arena Key 1",
                model = "claude-sonnet-5-5"
            )
        )

        val messages = DiscussionOrchestrator.buildMessages(
            history = history,
            current = current,
            persona = persona,
            instruction = DiscussionOrchestrator.CONCLUSION_INSTRUCTION,
            style = DiscussionStyle.PANEL_SERIUS
        )

        assertEquals(2, messages.size)
        assertEquals("system", messages[0].role)
        assertTrue(messages[0].content.contains(DiscussionOrchestrator.MODERATOR_SYSTEM_PROMPT))
        assertTrue(messages[0].content.contains("Analis Kritis"))
        assertTrue(messages[0].content.contains("Selalu sebutkan asumsi penting."))
        assertEquals("user", messages[1].role)
        val prompt = messages[1].content
        assertTrue(prompt.contains("Pengguna: Apakah SQLite cocok untuk aplikasi ini?"))
        assertTrue(prompt.contains("[Google Gemini - gemini-3.8-flash]: Cocok untuk data lokal."))
        assertTrue(prompt.contains("[Arena Key 1 - claude-sonnet-5-5]: Tapi perlu perhatikan migrasi."))
        assertTrue(prompt.contains("OpenCode Free - deepseek-v4.1-flash-free"))
        assertTrue(prompt.contains(DiscussionOrchestrator.CONCLUSION_INSTRUCTION))
    }

    @Test
    fun `payload without persona keeps moderator prompt only`() {
        val defaultPersona = Persona("default", "Default (Netral)", "", "", builtIn = true)
        val messages = DiscussionOrchestrator.buildMessages(
            history = emptyList(),
            current = participant("a"),
            persona = defaultPersona,
            style = DiscussionStyle.PANEL_SERIUS
        )
        assertEquals(DiscussionOrchestrator.MODERATOR_SYSTEM_PROMPT, messages[0].content)
        assertFalse(messages[0].content.contains("Karakter aktif"))
    }

    @Test
    fun `tongkrongan assigns distinct roles by active participant order and panel serius has none`() {
        val participants = (1..6).map { index -> participant("p$index", "Provider $index") }
        val roles = DiscussionOrchestrator.tongkronganRoles(participants)
        assertEquals(
            listOf(
                TongkronganRole.SI_RECEH,
                TongkronganRole.TIM_GAS,
                TongkronganRole.TIM_MENDING_ENGGAK,
                TongkronganRole.TUKANG_ROAST,
                TongkronganRole.SI_KOMPOR,
                TongkronganRole.SI_KOMPOR
            ),
            participants.map { roles[it.slot.id] }
        )
        val tongkronganTurns = DiscussionOrchestrator.buildQueue(participants.take(4), rounds = 2, style = DiscussionStyle.TONGKRONGAN)
        assertEquals(
            listOf(
                TongkronganRole.SI_RECEH,
                TongkronganRole.TIM_GAS,
                TongkronganRole.TIM_MENDING_ENGGAK,
                TongkronganRole.TUKANG_ROAST,
                TongkronganRole.SI_RECEH,
                TongkronganRole.TIM_GAS,
                TongkronganRole.TIM_MENDING_ENGGAK,
                TongkronganRole.TUKANG_ROAST
            ),
            tongkronganTurns.map { it.role }
        )
        val seriousTurns = DiscussionOrchestrator.buildQueue(participants.take(3), rounds = 1, style = DiscussionStyle.PANEL_SERIUS)
        assertTrue(seriousTurns.all { it.role == null })
    }

    @Test
    fun `tongkrongan system prompt enforces casual short replies for the assigned role`() {
        val persona = Persona(
            id = "custom_1",
            name = "Analis Kritis",
            description = "Kritis",
            systemPrompt = "Tetap objektif."
        )
        val current = participant("gemini", "Google Gemini", "gemini-3.8-flash")
        val messages = DiscussionOrchestrator.buildMessages(
            history = emptyList(),
            current = current,
            persona = persona,
            style = DiscussionStyle.TONGKRONGAN,
            role = TongkronganRole.SI_RECEH
        )
        assertEquals(2, messages.size)
        val system = messages[0].content
        assertTrue(system.contains(DiscussionOrchestrator.TONGKRONGAN_SYSTEM_PROMPT))
        assertTrue(system.contains("gaes"))
        assertTrue(system.contains("maksimal 1 sampai 2 kalimat"))
        assertTrue(system.contains("di bawah 30 kata"))
        assertTrue(system.contains("Dilarang keras"))
        assertTrue(system.contains("Si Receh"))
        assertTrue(system.contains(TongkronganRole.SI_RECEH.description))
        assertTrue(system.contains("Karakter aktif (Analis Kritis): Tetap objektif."))
        assertFalse(system.contains(DiscussionOrchestrator.MODERATOR_SYSTEM_PROMPT))
        assertEquals(800, DiscussionOrchestrator.TONGKRONGAN_MAX_TOKENS)
    }

    @Test
    fun `bubble header includes role only when provided`() {
        assertEquals(
            "Google Gemini (Si Receh) \u2022 gemini-3.8-flash",
            DiscussionFormat.header("Google Gemini", "gemini-3.8-flash", "Si Receh")
        )
        assertEquals(
            "Google Gemini \u2022 gemini-3.8-flash",
            DiscussionFormat.header("Google Gemini", "gemini-3.8-flash", null)
        )
        assertEquals(
            "Google Gemini \u2022 gemini-3.8-flash",
            DiscussionFormat.header("Google Gemini", "gemini-3.8-flash", "   ")
        )
    }

    @Test
    fun `mention query options and insertion autocomplete active participants with roles`() {
        val speakers = listOf(
            participant("gemini", "Google Gemini", "gemini-3.8-flash"),
            participant("arena_1", "Arena Key 1", "deepseek-v4p1-flash-1214"),
            participant("opencode", "OpenCode Free", "deepseek-v4.1-flash-free")
        )
        val roles = DiscussionOrchestrator.tongkronganRoles(speakers)
        assertEquals("Si Receh", roles["gemini"]?.label)
        assertEquals("Tim Gas", roles["arena_1"]?.label)
        assertEquals("Tim Mending Enggak", roles["opencode"]?.label)

        assertEquals("", DiscussionOrchestrator.mentionQuery("halo @"))
        assertEquals("Arena", DiscussionOrchestrator.mentionQuery("cek @Arena"))
        assertTrue(DiscussionOrchestrator.mentionQuery("tanpa mention") == null)

        val allOptions = DiscussionOrchestrator.mentionOptions("@", speakers, roles)
        assertEquals(3, allOptions.size)
        assertTrue(allOptions.any { it.mentionText == "@Arena Key 1 (Tim Gas)" })
        val filtered = DiscussionOrchestrator.mentionOptions("mending @Mending", speakers, roles)
        assertEquals(1, filtered.size)
        assertEquals("@OpenCode Free (Tim Mending Enggak)", filtered.single().mentionText)
        assertEquals(
            "halo @Arena Key 1 (Tim Gas) ",
            DiscussionOrchestrator.insertMention("halo @Aren", "@Arena Key 1 (Tim Gas)")
        )
    }

    @Test
    fun `mentions and reply targets prioritize or narrow the discussion queue`() {
        val speakers = listOf(
            participant("gemini", "Google Gemini"),
            participant("arena_1", "Arena Key 1"),
            participant("opencode", "OpenCode Free")
        )
        val roles = DiscussionOrchestrator.tongkronganRoles(speakers)

        val mentioned = DiscussionOrchestrator.prioritizeParticipants(
            participants = speakers,
            text = "halo @Arena Key 1 gimana menurut lu?",
            replyProviderId = null,
            replyProviderLabel = null,
            roles = roles
        )
        assertEquals(listOf("arena_1"), mentioned.map { it.slot.id })
        assertTrue(
            DiscussionOrchestrator.mentionedParticipants(
                "@Arena Key 10 bukan target",
                speakers,
                roles
            ).isEmpty()
        )

        val replied = DiscussionOrchestrator.prioritizeParticipants(
            participants = speakers,
            text = "balas ini dong",
            replyProviderId = "opencode",
            replyProviderLabel = "OpenCode Free",
            roles = roles
        )
        assertEquals(listOf("opencode", "gemini", "arena_1"), replied.map { it.slot.id })
        val queue = DiscussionOrchestrator.buildQueue(replied, 1, DiscussionStyle.TONGKRONGAN, roles)
        assertEquals("Tim Mending Enggak", queue.first().role?.label)
        assertEquals(listOf("opencode", "gemini", "arena_1"), queue.map { it.participant.slot.id })
    }

    @Test
    fun `reply quote context and images are included in discussion payload`() {
        val persona = Persona("default", "Default (Netral)", "", "", builtIn = true)
        val image = "data:image/jpeg;base64,AAAA"
        val messages = DiscussionOrchestrator.buildMessages(
            history = listOf(
                DiscussionHistoryEntry(
                    role = MessageRole.USER,
                    content = "gambar apa ini?",
                    replyToSender = "Google Gemini (Si Receh)",
                    replyToSnippet = "ini gambar kucing",
                    imageDataUrls = listOf(image)
                )
            ),
            current = participant("arena_1", "Arena Key 1", "deepseek-v4p1-flash-1214"),
            persona = persona,
            style = DiscussionStyle.TONGKRONGAN,
            role = TongkronganRole.TIM_GAS
        )
        val userPrompt = messages[1]
        assertTrue(userPrompt.content.contains("membalas Google Gemini (Si Receh): \"ini gambar kucing\""))
        assertTrue(userPrompt.content.contains("[Gambar terlampir]"))
        assertEquals(listOf(image), userPrompt.imageDataUrls)
        val body = ChatApiClient.buildRequestBody(
            model = "deepseek-v4p1-flash-1214",
            messages = messages,
            maxTokens = 800
        )
        val root = org.json.JSONObject(body)
        assertEquals(800, root.getInt("max_tokens"))
        val imagePart = root.getJSONArray("messages")
            .getJSONObject(1)
            .getJSONArray("content")
            .getJSONObject(1)
        assertEquals("image_url", imagePart.getString("type"))
        assertEquals(image, imagePart.getJSONObject("image_url").getString("url"))
    }

    @Test
    fun `busy skip notice and original failure causes are formatted correctly`() {
        assertEquals(5_000L, DiscussionOrchestrator.FIRST_TOKEN_TIMEOUT_MS)
        assertEquals(
            "Lanjut dulu, Google Gemini sedang sibuk",
            DiscussionOrchestrator.busyNotice("Google Gemini")
        )
        assertEquals(
            "HTTP 429 Rate Limit",
            DiscussionOrchestrator.busyFailureCause(ProviderFailure("Batas permintaan (HTTP 429)", httpCode = 429))
        )
        assertEquals(
            "HTTP 402 Quota Habis",
            DiscussionOrchestrator.busyFailureCause(ProviderFailure("Kredit habis (HTTP 402)", httpCode = 402))
        )
        assertEquals(
            "Timeout > 5000ms",
            DiscussionOrchestrator.busyFailureCause(ProviderFailure("Timeout > 5000ms", timedOut = true))
        )
        assertEquals(
            "Koneksi ke provider gagal: reset",
            DiscussionOrchestrator.busyFailureCause(ProviderFailure("Koneksi ke provider gagal: reset"))
        )
    }

    @Test
    fun `busy participant skips without additional delay before next speaker`() = runBlocking {
        val turns = DiscussionOrchestrator.buildQueue(listOf(participant("a"), participant("b")), 1)
        val startedAt = System.currentTimeMillis()
        val outcomes = ArrayList<DiscussionTurnOutcome>()
        DiscussionOrchestrator.runQueue(
            turns = turns,
            delayMillis = 1_000L,
            onTurnResult = { _, outcome -> outcomes += outcome },
            performTurn = { turn ->
                if (turn.participant.slot.id == "a") {
                    DiscussionTurnOutcome.Busy("HTTP 429 Rate Limit")
                } else {
                    DiscussionTurnOutcome.Completed("ok")
                }
            }
        )
        val elapsed = System.currentTimeMillis() - startedAt
        assertTrue("no extra pause after busy skip (elapsed=${elapsed}ms)", elapsed < 500)
        assertTrue(outcomes[0] is DiscussionTurnOutcome.Busy)
        assertTrue(outcomes[1] is DiscussionTurnOutcome.Completed)
    }

    @Test
    fun `queue execution continues to next participant after an error`() = runBlocking {
        val turns = DiscussionOrchestrator.buildQueue(listOf(participant("a"), participant("b"), participant("c")), 1)
        val started = ArrayList<String>()
        val outcomes = ArrayList<Pair<String, String>>()

        DiscussionOrchestrator.runQueue(
            turns = turns,
            delayMillis = 0,
            onTurnStart = { turn -> started += turn.participant.slot.id },
            onTurnResult = { turn, outcome ->
                val summary = when (outcome) {
                    is DiscussionTurnOutcome.Completed -> "ok:${outcome.content}"
                    is DiscussionTurnOutcome.Failed -> "fail:${outcome.message}"
                    is DiscussionTurnOutcome.Busy -> "busy:${outcome.cause}"
                }
                outcomes += turn.participant.slot.id to summary
            },
            performTurn = { turn ->
                when (turn.participant.slot.id) {
                    "b" -> DiscussionTurnOutcome.Failed("Batas permintaan tercapai (HTTP 429)", 429)
                    else -> DiscussionTurnOutcome.Completed("jawaban ${turn.participant.slot.id}")
                }
            }
        )

        assertEquals(listOf("a", "b", "c"), started)
        assertEquals(
            listOf(
                "a" to "ok:jawaban a",
                "b" to "fail:Batas permintaan tercapai (HTTP 429)",
                "c" to "ok:jawaban c"
            ),
            outcomes
        )
    }

    @Test
    fun `queue waits between speakers and converts thrown errors to failed outcomes`() = runBlocking {
        val turns = DiscussionOrchestrator.buildQueue(listOf(participant("a"), participant("b")), 1)
        var calls = 0
        val startedAt = System.currentTimeMillis()
        val outcomes = ArrayList<DiscussionTurnOutcome>()

        DiscussionOrchestrator.runQueue(
            turns = turns,
            delayMillis = 25,
            onTurnResult = { _, outcome -> outcomes += outcome },
            performTurn = {
                calls++
                if (calls == 2) error("jaringan putus") else DiscussionTurnOutcome.Completed("ok")
            }
        )

        val elapsed = System.currentTimeMillis() - startedAt
        assertEquals(2, calls)
        assertTrue("delay between speakers should be applied", elapsed >= 15)
        assertTrue(outcomes[0] is DiscussionTurnOutcome.Completed)
        assertTrue(outcomes[1] is DiscussionTurnOutcome.Failed)
        assertEquals("jaringan putus", (outcomes[1] as DiscussionTurnOutcome.Failed).message)
    }

    @Test
    fun `cancellation stops remaining queue immediately`() = runBlocking {
        val turns = DiscussionOrchestrator.buildQueue(listOf(participant("a"), participant("b"), participant("c")), 1)
        var performed = 0
        val firstDone = CompletableDeferred<Unit>()
        val startedAll = CompletableDeferred<Unit>()

        val job = launch {
            DiscussionOrchestrator.runQueue(
                turns = turns,
                delayMillis = 10_000,
                onTurnResult = { _, _ ->
                    if (!firstDone.isCompleted) firstDone.complete(Unit)
                },
                performTurn = {
                    performed++
                    startedAll.complete(Unit)
                    DiscussionTurnOutcome.Completed("ok")
                }
            )
        }

        startedAll.await()
        firstDone.await()
        job.cancelAndJoin()

        assertEquals(1, performed)
    }
}
