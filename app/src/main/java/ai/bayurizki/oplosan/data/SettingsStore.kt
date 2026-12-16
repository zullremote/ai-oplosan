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
import java.io.File
import java.util.Collections
import java.util.UUID

/**
 * Secure storage for provider slots, API keys, routing mode, Arena model, theme preference,
 * update endpoint and AI personas.
 *
 * Everything lives in [EncryptedSharedPreferences] (AES-256-GCM values, AES-256-SIV keys backed
 * by the Android Keystore master key). Health/cooldown markers are non-sensitive and live in
 * [HealthStore] instead.
 */
@Suppress("DEPRECATION") // EncryptedSharedPreferences is explicitly required for API-key storage.
class SettingsStore(context: Context) {

    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences = createEncryptedPrefs(appContext)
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

        val storedMode = runCatching {
            RoutingMode.valueOf(prefs.getString(KEY_MODE, RoutingMode.OPLOSAN.name) ?: RoutingMode.OPLOSAN.name)
        }.getOrDefault(RoutingMode.OPLOSAN)
        val mode = sanitizeRoutingMode(storedMode)

        val storedModel = prefs.getString(KEY_ARENA_MODEL, ArenaModels.DEFAULT_ID) ?: ArenaModels.DEFAULT_ID
        val arenaModel = if (storedModel in ArenaModels.IDS) storedModel else ArenaModels.DEFAULT_ID

        val themeMode = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)

        val updateEndpoint = prefs.getString(KEY_UPDATE_ENDPOINT, UpdateDefaults.DEFAULT_ENDPOINT)
            ?: UpdateDefaults.DEFAULT_ENDPOINT

        val storedPersonas = runCatching { parsePersonas(prefs.getString(KEY_PERSONAS, null)) }
            .onFailure { Log.w(TAG, "Gagal membaca karakter kustom, memakai bawaan", it) }
            .getOrNull()
            .orEmpty()
        // Built-in personas always come from the current app defaults; only custom ones are restored.
        val personas = PersonaDefaults.builtIns() +
            storedPersonas.filter { !it.builtIn && it.id !in PersonaDefaults.BUILT_IN_IDS }
        val storedActivePersona = prefs.getString(KEY_ACTIVE_PERSONA, PersonaDefaults.DEFAULT_ID)
            ?: PersonaDefaults.DEFAULT_ID
        val activePersonaId = if (personas.any { it.id == storedActivePersona }) {
            storedActivePersona
        } else {
            PersonaDefaults.DEFAULT_ID
        }

        val storedBackgroundPreset = prefs.getString(KEY_CHAT_BG_PRESET, ChatBackgrounds.DEFAULT_ID)
            ?: ChatBackgrounds.DEFAULT_ID
        val backgroundPreset = if (ChatBackgrounds.isValid(storedBackgroundPreset)) {
            storedBackgroundPreset
        } else {
            ChatBackgrounds.DEFAULT_ID
        }
        val storedBackgroundImage = prefs.getString(KEY_CHAT_BG_IMAGE, null)
            ?.takeIf { it.isNotBlank() && File(it).exists() }

        return AppSettings(
            providers = providers,
            routingMode = mode,
            arenaModel = arenaModel,
            themeMode = themeMode,
            updateEndpoint = updateEndpoint,
            personas = personas,
            activePersonaId = activePersonaId,
            chatBackgroundPreset = backgroundPreset,
            chatBackgroundImagePath = storedBackgroundImage
        )
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        synchronized(lock) {
            val next = transform(_settings.value)
            prefs.edit()
                .putString(KEY_PROVIDERS, serializeProviders(next.providers))
                .putString(KEY_MODE, next.routingMode.name)
                .putString(KEY_ARENA_MODEL, next.arenaModel)
                .putString(KEY_THEME_MODE, next.themeMode.name)
                .putString(KEY_UPDATE_ENDPOINT, next.updateEndpoint)
                .putString(KEY_PERSONAS, serializePersonas(next.personas))
                .putString(KEY_ACTIVE_PERSONA, next.activePersonaId)
                .putString(KEY_CHAT_BG_PRESET, next.chatBackgroundPreset)
                .putString(KEY_CHAT_BG_IMAGE, next.chatBackgroundImagePath ?: "")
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

    fun addCustom(draft: ProviderDraft): String {
        val id = "custom_${UUID.randomUUID()}"
        val slot = ProviderSlot(
            id = id,
            label = draft.label.trim(),
            baseUrl = draft.baseUrl.trim().trimEnd('/'),
            apiKey = draft.apiKey.trim(),
            model = draft.model.trim(),
            enabled = true,
            builtIn = false,
            group = ProviderGroup.CUSTOM
        )
        update { current -> current.copy(providers = current.providers + slot) }
        return id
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

    fun setRoutingMode(mode: RoutingMode) = update { it.copy(routingMode = sanitizeRoutingMode(mode)) }

    fun setArenaModel(modelId: String) {
        if (modelId !in ArenaModels.IDS) return
        update { it.copy(arenaModel = modelId) }
    }

    fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }

    fun setUpdateEndpoint(endpoint: String) = update { it.copy(updateEndpoint = endpoint) }

    fun setActivePersona(id: String) = update { current ->
        if (current.personas.none { it.id == id }) current else current.copy(activePersonaId = id)
    }

    fun addPersona(draft: PersonaDraft): String {
        val id = "custom_${UUID.randomUUID()}"
        val persona = Persona(
            id = id,
            name = draft.name.trim(),
            description = draft.description.trim(),
            systemPrompt = draft.systemPrompt.trim(),
            builtIn = false
        )
        update { current -> current.copy(personas = current.personas + persona) }
        return id
    }

    fun updatePersona(id: String, draft: PersonaDraft) = update { current ->
        current.copy(
            personas = current.personas.map { persona ->
                if (persona.id == id && !persona.builtIn && id !in PersonaDefaults.BUILT_IN_IDS) {
                    persona.copy(
                        name = draft.name.trim(),
                        description = draft.description.trim(),
                        systemPrompt = draft.systemPrompt.trim()
                    )
                } else {
                    persona
                }
            }
        )
    }

    fun deletePersona(id: String) = update { current ->
        if (id in PersonaDefaults.BUILT_IN_IDS) return@update current
        val remaining = current.personas.filterNot { it.id == id && !it.builtIn }
        val nextActive = if (current.activePersonaId == id) PersonaDefaults.DEFAULT_ID else current.activePersonaId
        current.copy(personas = remaining, activePersonaId = nextActive)
    }

    fun setChatBackgroundPreset(presetId: String) {
        if (!ChatBackgrounds.isValid(presetId)) return
        deleteBackgroundFile(_settings.value.chatBackgroundImagePath)
        update { it.copy(chatBackgroundPreset = presetId, chatBackgroundImagePath = null) }
    }

    fun setChatBackgroundImage(path: String) {
        val previous = _settings.value.chatBackgroundImagePath
        if (previous != path) deleteBackgroundFile(previous)
        update { it.copy(chatBackgroundImagePath = path) }
    }

    fun clearChatBackgroundImage() {
        deleteBackgroundFile(_settings.value.chatBackgroundImagePath)
        update { it.copy(chatBackgroundImagePath = null) }
    }

    private fun deleteBackgroundFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            val backgroundsDir = File(appContext.filesDir, BACKGROUNDS_DIR).canonicalPath
            if (file.canonicalPath.startsWith(backgroundsDir + File.separator)) {
                file.delete()
            }
        }
    }

    companion object {
        private const val BACKGROUNDS_DIR = "backgrounds"
        private const val TAG = "SettingsStore"
        private const val FILE_NAME = "oplosan_secure_prefs"
        private const val KEY_PROVIDERS = "providers_json_v1"
        private const val KEY_MODE = "routing_mode"
        private const val KEY_ARENA_MODEL = "arena_model"
        private const val KEY_THEME_MODE = "theme_mode_v1"
        private const val KEY_UPDATE_ENDPOINT = "update_endpoint_v1"
        private const val KEY_PERSONAS = "personas_json_v1"
        private const val KEY_ACTIVE_PERSONA = "active_persona_id_v1"
        private const val KEY_CHAT_BG_PRESET = "chat_bg_preset_v1"
        private const val KEY_CHAT_BG_IMAGE = "chat_bg_image_v1"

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

        /** v1.3.1 removed Diskusi AI from the chat routing toggle; migrate legacy persisted mode. */
        internal fun sanitizeRoutingMode(mode: RoutingMode): RoutingMode =
            if (mode == RoutingMode.DISKUSI) RoutingMode.OPLOSAN else mode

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

        internal fun serializePersonas(personas: List<Persona>): String {
            val array = JSONArray()
            personas.forEach { persona ->
                array.put(
                    JSONObject()
                        .put("id", persona.id)
                        .put("name", persona.name)
                        .put("description", persona.description)
                        .put("systemPrompt", persona.systemPrompt)
                        .put("builtIn", persona.builtIn)
                )
            }
            return array.toString()
        }

        internal fun parsePersonas(json: String?): List<Persona> {
            if (json.isNullOrBlank()) return emptyList()
            val array = JSONArray(json)
            val result = ArrayList<Persona>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val name = obj.optString("name").trim().takeIf { it.isNotBlank() } ?: continue
                result += Persona(
                    id = id,
                    name = name,
                    description = obj.optString("description", ""),
                    systemPrompt = obj.optString("systemPrompt", ""),
                    builtIn = obj.optBoolean("builtIn", false) || id in PersonaDefaults.BUILT_IN_IDS
                )
            }
            return result
        }
    }
}
