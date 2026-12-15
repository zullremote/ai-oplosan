package ai.bayurizki.oplosan.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ai.bayurizki.oplosan.BuildConfig
import ai.bayurizki.oplosan.OplosanApp
import ai.bayurizki.oplosan.data.AppSettings
import ai.bayurizki.oplosan.data.PersonaDraft
import ai.bayurizki.oplosan.data.ProviderDraft
import ai.bayurizki.oplosan.data.RoutingMode
import ai.bayurizki.oplosan.data.SlotHealth
import ai.bayurizki.oplosan.data.ThemeMode
import ai.bayurizki.oplosan.update.ApkInstaller
import ai.bayurizki.oplosan.update.UpdateException
import ai.bayurizki.oplosan.update.UpdateInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class UpdateMessageKind { NONE, INFO, SUCCESS, WARNING, ERROR }

data class UpdateUiState(
    val checking: Boolean = false,
    val availableUpdate: UpdateInfo? = null,
    val downloading: Boolean = false,
    val progress: Int = 0,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadedFile: String? = null,
    val dialogError: String? = null,
    val cardMessage: String? = null,
    val cardMessageKind: UpdateMessageKind = UpdateMessageKind.NONE,
    val awaitingInstallPermission: Boolean = false
)

sealed interface UpdateEvent {
    data class LaunchInstaller(val apkPath: String) : UpdateEvent
    data object RequestInstallPermission : UpdateEvent
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as OplosanApp).container
    private val store = container.settingsStore
    private val healthStore = container.healthStore
    private val updateManager = container.updateManager

    val settings: StateFlow<AppSettings> = store.settings
    val health: StateFlow<Map<String, SlotHealth>> = healthStore.health

    private val _updateState = MutableStateFlow(UpdateUiState())
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _updateEvents = MutableSharedFlow<UpdateEvent>(extraBufferCapacity = 4)
    val updateEvents: SharedFlow<UpdateEvent> = _updateEvents.asSharedFlow()

    private var downloadJob: Job? = null

    // ---------------------------------------------------------------------
    // Providers
    // ---------------------------------------------------------------------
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

    // ---------------------------------------------------------------------
    // Theme, persona and update endpoint preferences
    // ---------------------------------------------------------------------
    fun setThemeMode(mode: ThemeMode) = store.setThemeMode(mode)

    fun setUpdateEndpoint(endpoint: String) = store.setUpdateEndpoint(endpoint)

    fun setActivePersona(id: String) = store.setActivePersona(id)

    fun addPersona(draft: PersonaDraft): String = store.addPersona(draft)

    fun updatePersona(id: String, draft: PersonaDraft) = store.updatePersona(id, draft)

    fun deletePersona(id: String) = store.deletePersona(id)

    // ---------------------------------------------------------------------
    // In-app updater (GitHub Releases API)
    // ---------------------------------------------------------------------
    fun checkForUpdates() {
        val current = _updateState.value
        if (current.checking || current.downloading) return
        val endpoint = store.settings.value.updateEndpoint
        current.downloadedFile?.let { runCatching { File(it).delete() } }
        downloadJob?.cancel()
        _updateState.value = UpdateUiState(checking = true)

        viewModelScope.launch {
            try {
                val result = updateManager.checkForUpdate(endpoint, BuildConfig.VERSION_NAME)
                if (result.updateAvailable) {
                    _updateState.value = UpdateUiState(
                        checking = false,
                        availableUpdate = result.info,
                        totalBytes = result.info.asset?.sizeBytes ?: 0L
                    )
                } else {
                    _updateState.value = UpdateUiState(
                        checking = false,
                        cardMessage = "Aplikasi sudah versi terbaru (v${BuildConfig.VERSION_NAME}).",
                        cardMessageKind = UpdateMessageKind.SUCCESS
                    )
                }
            } catch (e: UpdateException) {
                _updateState.update {
                    it.copy(
                        checking = false,
                        cardMessage = "Gagal memeriksa pembaruan: ${e.message ?: "kesalahan tidak diketahui"}",
                        cardMessageKind = UpdateMessageKind.ERROR
                    )
                }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                _updateState.update {
                    it.copy(
                        checking = false,
                        cardMessage = "Gagal memeriksa pembaruan: ${t.message ?: "kesalahan tidak diketahui"}",
                        cardMessageKind = UpdateMessageKind.ERROR
                    )
                }
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val current = _updateState.value
        if (current.downloading) return
        val info = current.availableUpdate ?: return
        if (info.asset == null) {
            _updateState.update {
                it.copy(dialogError = "Rilis v${info.versionLabel} tidak menyertakan aset -release.apk.")
            }
            return
        }

        _updateState.update {
            it.copy(
                downloading = true,
                progress = 0,
                downloadedBytes = 0L,
                totalBytes = info.asset.sizeBytes,
                downloadedFile = null,
                dialogError = null,
                awaitingInstallPermission = false,
                cardMessage = null,
                cardMessageKind = UpdateMessageKind.NONE
            )
        }

        downloadJob = viewModelScope.launch {
            try {
                val file = updateManager.downloadApk(info) { downloaded, total, percent ->
                    _updateState.update { state ->
                        if (!state.downloading) {
                            state
                        } else {
                            state.copy(
                                downloadedBytes = downloaded,
                                totalBytes = total,
                                progress = percent.coerceIn(0, 100)
                            )
                        }
                    }
                }
                handleDownloadFinished(file, info)
            } catch (e: CancellationException) {
                throw e
            } catch (e: UpdateException) {
                _updateState.update {
                    it.copy(
                        downloading = false,
                        dialogError = e.message ?: "Unduhan pembaruan gagal."
                    )
                }
            } catch (t: Throwable) {
                _updateState.update {
                    it.copy(
                        downloading = false,
                        dialogError = "Unduhan pembaruan gagal: ${t.message ?: "kesalahan tidak diketahui"}"
                    )
                }
            }
        }
    }

    private fun handleDownloadFinished(file: File, info: UpdateInfo) {
        val canInstall = ApkInstaller.canInstallPackages(getApplication())
        _updateState.update {
            it.copy(
                downloading = false,
                progress = 100,
                downloadedBytes = file.length(),
                downloadedFile = file.absolutePath,
                dialogError = null,
                awaitingInstallPermission = !canInstall,
                cardMessage = if (canInstall) {
                    "Pembaruan v${info.versionLabel} selesai diunduh. Membuka pemasang paket..."
                } else {
                    "Izinkan pemasangan dari AI Oplosan di Pengaturan, lalu kembali untuk membuka pemasang paket."
                },
                cardMessageKind = if (canInstall) UpdateMessageKind.SUCCESS else UpdateMessageKind.WARNING
            )
        }
        if (canInstall) {
            _updateEvents.tryEmit(UpdateEvent.LaunchInstaller(file.absolutePath))
        } else {
            _updateEvents.tryEmit(UpdateEvent.RequestInstallPermission)
        }
    }

    fun cancelDownload() {
        if (!_updateState.value.downloading) return
        downloadJob?.cancel()
        _updateState.update {
            it.copy(
                downloading = false,
                progress = 0,
                downloadedBytes = 0L,
                totalBytes = it.availableUpdate?.asset?.sizeBytes ?: 0L,
                dialogError = null
            )
        }
    }

    /** User pressed "Pasang Sekarang" after the APK was downloaded. */
    fun installDownloaded() {
        val state = _updateState.value
        val path = state.downloadedFile ?: return
        val file = File(path)
        if (!file.exists() || file.length() == 0L) {
            _updateState.update {
                it.copy(
                    downloadedFile = null,
                    awaitingInstallPermission = false,
                    dialogError = "File pembaruan tidak ditemukan. Silakan unduh ulang."
                )
            }
            return
        }
        if (ApkInstaller.canInstallPackages(getApplication())) {
            _updateState.update { it.copy(awaitingInstallPermission = false) }
            _updateEvents.tryEmit(UpdateEvent.LaunchInstaller(path))
        } else {
            _updateState.update {
                it.copy(
                    awaitingInstallPermission = true,
                    cardMessage = "Izinkan pemasangan dari AI Oplosan di Pengaturan, lalu kembali untuk membuka pemasang paket.",
                    cardMessageKind = UpdateMessageKind.WARNING
                )
            }
            _updateEvents.tryEmit(UpdateEvent.RequestInstallPermission)
        }
    }

    /** Called by the UI on ON_RESUME; auto-opens the installer after permission is granted. */
    fun onAppResumed() {
        val state = _updateState.value
        val path = state.downloadedFile ?: return
        if (state.awaitingInstallPermission && ApkInstaller.canInstallPackages(getApplication()) && File(path).exists()) {
            _updateState.update {
                it.copy(
                    awaitingInstallPermission = false,
                    cardMessage = "Izin pemasangan diberikan. Membuka pemasang paket...",
                    cardMessageKind = UpdateMessageKind.INFO
                )
            }
            _updateEvents.tryEmit(UpdateEvent.LaunchInstaller(path))
        }
    }

    fun dismissUpdateDialog() {
        val state = _updateState.value
        if (state.downloading) return
        state.downloadedFile?.let { runCatching { File(it).delete() } }
        _updateState.update {
            it.copy(
                availableUpdate = null,
                downloadedFile = null,
                dialogError = null,
                awaitingInstallPermission = false,
                progress = 0,
                downloadedBytes = 0L,
                cardMessage = null,
                cardMessageKind = UpdateMessageKind.NONE
            )
        }
    }

    override fun onCleared() {
        downloadJob?.cancel()
        super.onCleared()
    }
}
