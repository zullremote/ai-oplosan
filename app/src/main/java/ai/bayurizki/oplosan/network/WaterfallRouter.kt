package ai.bayurizki.oplosan.network

import ai.bayurizki.oplosan.data.AppSettings
import ai.bayurizki.oplosan.data.ArenaModels
import ai.bayurizki.oplosan.data.HealthStore
import ai.bayurizki.oplosan.data.ProviderDefaults
import ai.bayurizki.oplosan.data.ProviderSlot
import ai.bayurizki.oplosan.data.ResponseMeta
import ai.bayurizki.oplosan.data.RoutingMode
import ai.bayurizki.oplosan.util.AppConsoleLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import java.util.concurrent.atomic.AtomicInteger

sealed interface RouteEvent {
    /** A slot is about to be contacted. [attemptNumber] is 1-based among usable candidates. */
    data class AttemptStarted(
        val meta: ResponseMeta,
        val attemptNumber: Int,
        val totalCandidates: Int
    ) : RouteEvent

    /** A slot failed before producing any token. [willRetry] is true when another slot follows. */
    data class AttemptFailed(
        val meta: ResponseMeta,
        val reason: String,
        val willRetry: Boolean
    ) : RouteEvent

    data class Delta(val text: String, val meta: ResponseMeta) : RouteEvent

    data class Completed(val meta: ResponseMeta) : RouteEvent

    data class Failed(
        val message: String,
        val providerLabel: String?,
        val meta: ResponseMeta? = null,
        val afterFirstToken: Boolean = false,
        val partialText: String = ""
    ) : RouteEvent
}

/**
 * Multi-provider waterfall.
 *
 * OPLOSAN: tries every enabled, configured and healthy slot in priority order. HTTP 401/402/403/
 * 429/5xx, timeouts and network errors before the first token automatically move to the next slot.
 *
 * ARENA_PRO: uses only the three built-in Arena slots with the selected Arena model. The healthy
 * pool is rotated round-robin so quota is spread across keys; failures still fall back to the next
 * healthy Arena key.
 */
class WaterfallRouter(
    private val apiClient: ChatApiClient,
    private val healthStore: HealthStore
) {
    private val arenaCursor = AtomicInteger(0)

    fun route(settings: AppSettings, messages: List<ApiMessage>): Flow<RouteEvent> = channelFlow {
        val now = System.currentTimeMillis()
        val mode = settings.routingMode
        val prepared = when (mode) {
            RoutingMode.OPLOSAN -> prepareOplosan(settings, now)
            RoutingMode.ARENA_PRO -> prepareArena(settings, now)
            RoutingMode.DISKUSI -> Prepared(
                emptyList(),
                "Mode Diskusi AI dijalankan lewat antrean peserta, bukan Waterfall Router."
            )
        }
        val candidates = prepared.candidates
        if (candidates.isEmpty()) {
            val message = prepared.error ?: "Tidak ada provider yang dapat digunakan."
            AppConsoleLogger.warn("ROUTER", "Tidak ada kandidat provider (${mode.name}): $message")
            send(RouteEvent.Failed(message = message, providerLabel = null))
            return@channelFlow
        }

        var attempt = 0
        var lastFailure: Pair<String, String>? = null

        for (candidate in candidates) {
            attempt += 1
            val slot = candidate.slot
            val meta = ResponseMeta(
                providerId = slot.id,
                providerLabel = slot.label,
                model = candidate.model,
                mode = mode,
                fallback = attempt > 1
            )
            AppConsoleLogger.info(
                "ROUTER",
                "Attempt $attempt/${candidates.size} mode=${mode.name}: ${slot.label} (${candidate.model})"
            )
            send(RouteEvent.AttemptStarted(meta = meta, attemptNumber = attempt, totalCandidates = candidates.size))

            var gotFirstToken = false
            val accumulated = StringBuilder()
            var failure: ProviderFailure? = null

            try {
                apiClient.stream(slot, candidate.model, messages).collect { event ->
                    when (event) {
                        is ApiStreamEvent.Delta -> {
                            if (!gotFirstToken) {
                                gotFirstToken = true
                                healthStore.markReady(slot.id)
                            }
                            accumulated.append(event.text)
                            send(RouteEvent.Delta(event.text, meta))
                        }
                        is ApiStreamEvent.Completed -> Unit
                        is ApiStreamEvent.Error -> failure = event.failure
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                failure = ProviderFailure(
                    message = "Terjadi kesalahan tak terduga: ${e.message ?: e.javaClass.simpleName}",
                    retryable = true
                )
            }

            val error = failure
            if (error == null && gotFirstToken) {
                healthStore.markReady(slot.id)
                AppConsoleLogger.info(
                    "ROUTER",
                    "Berhasil ${slot.label} (${candidate.model}) chars=${accumulated.length}"
                )
                send(RouteEvent.Completed(meta))
                return@channelFlow
            }

            // A 200 response without a single token counts as an empty reply and may fail over.
            val effectiveFailure = error ?: ProviderFailure(
                message = "Provider mengembalikan respons kosong.",
                retryable = true
            )

            if (gotFirstToken) {
                // Never switch providers mid-answer: keep the partial reply and report the break.
                AppConsoleLogger.warn(
                    "ROUTER",
                    "Aliran ${slot.label} terputus setelah token pertama: ${effectiveFailure.message}"
                )
                applyHealthFailure(slot, effectiveFailure)
                send(
                    RouteEvent.Failed(
                        message = "Aliran balasan terputus: ${effectiveFailure.message}",
                        providerLabel = slot.label,
                        meta = meta,
                        afterFirstToken = true,
                        partialText = accumulated.toString()
                    )
                )
                return@channelFlow
            }

            applyHealthFailure(slot, effectiveFailure)
            val willRetry = effectiveFailure.retryable && attempt < candidates.size
            AppConsoleLogger.warn(
                "ROUTER",
                "${slot.label} gagal: ${effectiveFailure.message} (${if (willRetry) "lanjut kandidat berikutnya" else "berhenti"})"
            )
            send(RouteEvent.AttemptFailed(meta = meta, reason = effectiveFailure.message, willRetry = willRetry))

            if (!effectiveFailure.retryable) {
                AppConsoleLogger.error(
                    "ROUTER",
                    "Gagal non-retryable ${slot.label}: ${effectiveFailure.message}"
                )
                send(
                    RouteEvent.Failed(
                        message = "${slot.label}: ${effectiveFailure.message}",
                        providerLabel = slot.label,
                        meta = meta,
                        afterFirstToken = false
                    )
                )
                return@channelFlow
            }
            lastFailure = slot.label to effectiveFailure.message
        }

        val last = lastFailure
        val summary = if (last != null) {
            "Semua provider yang dicoba gagal. Kegagalan terakhir dari ${last.first}: ${last.second}"
        } else {
            "Semua provider gagal memberikan balasan."
        }
        AppConsoleLogger.error("ROUTER", summary)
        send(RouteEvent.Failed(message = summary, providerLabel = null))
    }

    private fun applyHealthFailure(slot: ProviderSlot, failure: ProviderFailure) {
        when (failure.httpCode) {
            429 -> healthStore.markCooldown(
                id = slot.id,
                retryAfterSeconds = failure.retryAfterSeconds ?: DEFAULT_COOLDOWN_SECONDS,
                message = failure.message
            )
            401, 402, 403 -> healthStore.markQuotaExhausted(slot.id, failure.message)
            else -> Unit
        }
    }

    private fun prepareOplosan(settings: AppSettings, now: Long): Prepared {
        val eligible = settings.providers.filter { it.isEligible }
        if (eligible.isEmpty()) {
            val anyEnabled = settings.providers.any { it.enabled }
            val message = when {
                !anyEnabled -> "Tidak ada slot provider yang aktif. Aktifkan minimal satu slot di Pengaturan."
                settings.providers.none { it.apiKey.isNotBlank() } ->
                    "Belum ada API Key yang diisi. Buka Pengaturan untuk menambahkan API Key provider."
                else -> "Provider aktif belum lengkap. Periksa API Key dan model di Pengaturan."
            }
            return Prepared(emptyList(), message)
        }

        val healthy = eligible.filter { healthStore.isAvailable(it.id, now) }
        if (healthy.isEmpty()) {
            return Prepared(
                emptyList(),
                "Semua provider aktif belum terverifikasi, sedang Cooldown 429, atau Kuota Habis. Uji koneksi atau tekan Reset Status di Pengaturan."
            )
        }

        return Prepared(healthy.map { Candidate(slot = it, model = it.model.trim()) })
    }

    private fun prepareArena(settings: AppSettings, now: Long): Prepared {
        val arenaSlots = settings.providers.filter { ProviderDefaults.isArenaSlot(it) }
        val configured = arenaSlots.filter { it.enabled && it.apiKey.isNotBlank() }

        if (configured.isEmpty()) {
            val anyKey = arenaSlots.any { it.apiKey.isNotBlank() }
            val message = if (!anyKey) {
                "Mode Arena Pro membutuhkan minimal satu API Key Arena. Isi API Key Arena 1-3 di Pengaturan."
            } else {
                "Semua API Key Arena sedang dinonaktifkan. Aktifkan minimal satu di Pengaturan."
            }
            return Prepared(emptyList(), message)
        }

        val healthy = configured.filter { healthStore.isAvailable(it.id, now) }
        if (healthy.isEmpty()) {
            return Prepared(
                emptyList(),
                "Semua API Key Arena belum terverifikasi, sedang Cooldown 429, atau Kuota Habis. Uji koneksi atau tekan Reset Status di Pengaturan."
            )
        }

        // Round-robin start position across the healthy Arena pool.
        val start = Math.floorMod(arenaCursor.getAndIncrement(), healthy.size)
        val rotated = healthy.drop(start) + healthy.take(start)
        val model = settings.arenaModel.trim().ifBlank { ArenaModels.DEFAULT_ID }
        return Prepared(rotated.map { Candidate(slot = it, model = model) })
    }

    private data class Candidate(val slot: ProviderSlot, val model: String)

    private data class Prepared(val candidates: List<Candidate>, val error: String? = null)

    companion object {
        const val DEFAULT_COOLDOWN_SECONDS = 60L
    }
}
