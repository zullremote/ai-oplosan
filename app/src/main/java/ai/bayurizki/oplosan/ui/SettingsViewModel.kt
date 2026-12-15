package ai.bayurizki.oplosan.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import ai.bayurizki.oplosan.OplosanApp
import ai.bayurizki.oplosan.data.AppSettings
import ai.bayurizki.oplosan.data.ProviderDraft
import ai.bayurizki.oplosan.data.ProviderSlot
import ai.bayurizki.oplosan.data.RoutingMode
import ai.bayurizki.oplosan.data.SlotHealth
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as OplosanApp).container
    private val store = container.settingsStore
    private val healthStore = container.healthStore

    val settings: StateFlow<AppSettings> = store.settings
    val health: StateFlow<Map<String, SlotHealth>> = healthStore.health

    fun moveProvider(id: String, offset: Int) = store.moveProvider(id, offset)

    fun setEnabled(id: String, enabled: Boolean) = store.setEnabled(id, enabled)

    fun addCustom(draft: ProviderDraft) = store.addCustom(draft)

    fun updateProvider(id: String, draft: ProviderDraft) = store.updateProvider(id, draft)

    fun deleteCustom(id: String) {
        store.deleteCustom(id)
        healthStore.remove(id)
    }

    fun resetHealth(id: String) = healthStore.reset(id)

    fun resetAllHealth() = healthStore.resetAll()

    fun setArenaModel(modelId: String) = store.setArenaModel(modelId)

    fun setRoutingMode(mode: RoutingMode) = store.setRoutingMode(mode)
}
