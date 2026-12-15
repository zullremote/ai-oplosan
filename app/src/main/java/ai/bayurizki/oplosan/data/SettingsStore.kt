@file:Suppress("DEPRECATION")

package ai.bayurizki.oplosan.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Collections
import java.util.UUID

/**
 * Secure storage for provider slots, API keys, routing mode and Arena model.
 *
 * Everything lives in [EncryptedSharedPreferences] (AES-256-GCM values, AES-256-SIV keys backed
 * by the Android Keystore master key). Health/cooldown markers are non-sensitive and live in
 * [HealthStore] instead.
 */
@Suppress("DEPRECATION") // EncryptedSharedPreferences is explicitly required for API-key storage.
class SettingsStore(context: Context) {

    private val prefs: SharedPreferences = createEncryptedPrefs(context.applicationContext)
    private val lock = Any()

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings {
        val providersJson = prefs.getString(KEY_PROVIDERS, null)
        val parsed = runCatching { parseProviders(providersJson) }
            .onFailure { Log.w(TAG, "Gagal membaca konfigurasi provider, memakai bawaan", it) }
            .getOrNull()
            .orEmpty()

        // Built-in slots are never deletable, so re-add any missing defaults (e.g. after upgrade).
        val existingIds = parsed.map { it.id }.toSet()
        val providers = parsed + ProviderDefaults.defaultProviders().filter { it.id !in existingIds }

        val mode = runCatching {
            RoutingMode.valueOf(prefs.getString(KEY_MODE, RoutingMode.OPLOSAN.name) ?: RoutingMode.OPLOSAN.name)
        }.getOrDefault(RoutingMode.OPLOSAN)

        val storedModel = prefs.getString(KEY_ARENA_MODEL, ArenaModels.DEFAULT_ID) ?: ArenaModels.DEFAULT_ID
        val arenaModel = if (storedModel in ArenaModels.IDS) storedModel else ArenaModels.DEFAULT_ID

        return AppSettings(providers = providers, routingMode = mode, arenaModel = arenaModel)
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        synchronized(lock) {
            val next = transform(_settings.value)
            prefs.edit()
                .putString(KEY_PROVIDERS, serializeProviders(next.providers))
                .putString(KEY_MODE, next.routingMode.name)
                .putString(KEY_ARENA_MODEL, next.arenaModel)
                .apply()
            _settings.value = next
        }
    }

    fun moveProvider(id: String, offset: Int) = update { current ->
        val list = current.providers.toMutableList()
        val from = list.indexOfFirst { it.id == id }
        val to = from + offset
        if (from in list.indices && to in list.indices) {
            Collections.swap(list, from, to)
        }
        current.copy(providers = list)
    }

    fun setEnabled(id: String, enabled: Boolean) = update { current ->
        current.copy(
            providers = current.providers.map { slot ->
                if (slot.id == id) slot.copy(enabled = enabled) else slot
            }
        )
    }

    fun addCustom(draft: ProviderDraft) = update { current ->
        val slot = ProviderSlot(
            id = "custom_${UUID.randomUUID()}",
            label = draft.label.trim(),
            baseUrl = draft.baseUrl.trim().trimEnd('/'),
            apiKey = draft.apiKey.trim(),
            model = draft.model.trim(),
            enabled = true,
            builtIn = false,
            group = ProviderGroup.CUSTOM
        )
        current.copy(providers = current.providers + slot)
    }

    fun updateProvider(id: String, draft: ProviderDraft) = update { current ->
        current.copy(
            providers = current.providers.map { slot ->
                if (slot.id != id) {
                    slot
                } else {
                    // A blank API key field means "keep the currently stored key".
                    val mergedKey = draft.apiKey.trim().ifBlank { slot.apiKey }
                    slot.copy(
                        label = draft.label.trim(),
                        baseUrl = draft.baseUrl.trim().trimEnd('/'),
                        apiKey = mergedKey,
                        model = draft.model.trim()
                    )
                }
            }
        )
    }

    fun deleteCustom(id: String) = update { current ->
        current.copy(providers = current.providers.filterNot { it.id == id && !it.builtIn })
    }

    fun setRoutingMode(mode: RoutingMode) = update { it.copy(routingMode = mode) }

    fun setArenaModel(modelId: String) {
        if (modelId !in ArenaModels.IDS) return
        update { it.copy(arenaModel = modelId) }
    }

    companion object {
        private const val TAG = "SettingsStore"
        private const val FILE_NAME = "oplosan_secure_prefs"
        private const val KEY_PROVIDERS = "providers_json_v1"
        private const val KEY_MODE = "routing_mode"
        private const val KEY_ARENA_MODEL = "arena_model"

        private fun createEncryptedPrefs(context: Context): SharedPreferences {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            return EncryptedSharedPreferences.create(
                context,
                FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }

        internal fun serializeProviders(providers: List<ProviderSlot>): String {
            val array = JSONArray()
            providers.forEach { slot ->
                array.put(
                    JSONObject()
                        .put("id", slot.id)
                        .put("label", slot.label)
                        .put("baseUrl", slot.baseUrl)
                        .put("apiKey", slot.apiKey)
                        .put("model", slot.model)
                        .put("enabled", slot.enabled)
                        .put("builtIn", slot.builtIn)
                        .put("group", slot.group.name)
                )
            }
            return array.toString()
        }

        internal fun parseProviders(json: String?): List<ProviderSlot> {
            if (json.isNullOrBlank()) return emptyList()
            val array = JSONArray(json)
            val result = ArrayList<ProviderSlot>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val group = runCatching {
                    ProviderGroup.valueOf(obj.optString("group", ProviderGroup.CUSTOM.name))
                }.getOrDefault(ProviderGroup.CUSTOM)
                val builtIn = obj.optBoolean("builtIn", true)
                result += ProviderSlot(
                    id = id,
                    label = obj.optString("label", id),
                    baseUrl = obj.optString("baseUrl", ""),
                    apiKey = obj.optString("apiKey", ""),
                    model = obj.optString("model", ""),
                    enabled = obj.optBoolean("enabled", true),
                    builtIn = builtIn,
                    group = if (builtIn) group else ProviderGroup.CUSTOM
                )
            }
            return result
        }
    }
}
