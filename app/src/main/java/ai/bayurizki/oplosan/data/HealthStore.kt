package ai.bayurizki.oplosan.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class HealthKind { READY, COOLDOWN_429, QUOTA_EXHAUSTED, UNVERIFIED }

/** Health marker for a provider slot. READY is the default and is not persisted. */
data class SlotHealth(
    val kind: HealthKind = HealthKind.READY,
    val untilMillis: Long = 0L,
    val message: String = ""
)

/**
 * Tracks per-slot health: Siap, Cooldown 429 (with expiry), Kuota Habis (until manual reset),
 * or Belum Terverifikasi (a newly added/changed key that has not passed a connection test yet).
 * Cooldown markers expire automatically; quota exhausted markers stay until the user resets them.
 */
class HealthStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()

    private val _health = MutableStateFlow(load())
    val health: StateFlow<Map<String, SlotHealth>> = _health.asStateFlow()

    /** Returns the effective health at [now]; an expired cooldown is treated as READY. */
    fun effective(id: String, now: Long = System.currentTimeMillis()): SlotHealth {
        val stored = _health.value[id] ?: return READY_HEALTH
        if (stored.kind == HealthKind.COOLDOWN_429 && now >= stored.untilMillis) return READY_HEALTH
        return stored
    }

    fun isAvailable(id: String, now: Long = System.currentTimeMillis()): Boolean =
        effective(id, now).kind == HealthKind.READY

    fun markReady(id: String) = mutate { map ->
        if (map.containsKey(id)) map - id else map
    }

    fun markCooldown(id: String, retryAfterSeconds: Long, message: String) {
        val seconds = retryAfterSeconds.coerceIn(1L, MAX_COOLDOWN_SECONDS)
        val until = System.currentTimeMillis() + seconds * 1000L
        mutate { map ->
            map + (id to SlotHealth(HealthKind.COOLDOWN_429, until, message))
        }
    }

    fun markQuotaExhausted(id: String, message: String) {
        mutate { map ->
            map + (id to SlotHealth(HealthKind.QUOTA_EXHAUSTED, 0L, message))
        }
    }

    /** A key/config is saved but not Siap yet; it must pass a connection test before routing uses it. */
    fun markUnverified(id: String, message: String) {
        mutate { map ->
            map + (id to SlotHealth(HealthKind.UNVERIFIED, 0L, message))
        }
    }

    fun reset(id: String) = mutate { map -> map - id }

    fun remove(id: String) = reset(id)

    /** Clears cooldown/quota markers, but never promotes an unverified key to READY without a test. */
    fun resetAll() = mutate { map ->
        map.filterValues { it.kind == HealthKind.UNVERIFIED }
    }

    private fun mutate(transform: (Map<String, SlotHealth>) -> Map<String, SlotHealth>) {
        synchronized(lock) {
            val next = transform(_health.value)
            persist(next)
            _health.value = next
        }
    }

    private fun persist(health: Map<String, SlotHealth>) {
        val array = JSONArray()
        health.forEach { (id, entry) ->
            if (entry.kind != HealthKind.READY) {
                array.put(
                    JSONObject()
                        .put("id", id)
                        .put("kind", entry.kind.name)
                        .put("until", entry.untilMillis)
                        .put("message", entry.message)
                )
            }
        }
        prefs.edit().putString(KEY_HEALTH, array.toString()).apply()
    }

    private fun load(): Map<String, SlotHealth> {
        val raw = prefs.getString(KEY_HEALTH, null)
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val array = JSONArray(raw)
            val result = LinkedHashMap<String, SlotHealth>()
            val now = System.currentTimeMillis()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val kind = runCatching { HealthKind.valueOf(obj.optString("kind")) }.getOrNull() ?: continue
                val until = obj.optLong("until", 0L)
                // Drop expired cooldowns at load time.
                if (kind == HealthKind.COOLDOWN_429 && now >= until) continue
                result[id] = SlotHealth(kind, until, obj.optString("message", ""))
            }
            result
        }.onFailure { Log.w(TAG, "Gagal membaca status kesehatan", it) }.getOrDefault(emptyMap())
    }

    companion object {
        private const val TAG = "HealthStore"
        private const val PREFS_NAME = "oplosan_health_prefs"
        private const val KEY_HEALTH = "slot_health_v1"
        private const val MAX_COOLDOWN_SECONDS = 15L * 60L
        val READY_HEALTH = SlotHealth(HealthKind.READY)
    }
}
