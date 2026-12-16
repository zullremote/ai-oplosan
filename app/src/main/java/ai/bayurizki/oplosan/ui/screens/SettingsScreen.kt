package ai.bayurizki.oplosan.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import java.io.File
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.bayurizki.oplosan.data.ArenaModels
import ai.bayurizki.oplosan.data.ChatBackgrounds
import ai.bayurizki.oplosan.BuildConfig
import ai.bayurizki.oplosan.data.Persona
import ai.bayurizki.oplosan.data.PersonaDefaults
import ai.bayurizki.oplosan.data.PersonaDraft
import ai.bayurizki.oplosan.data.ThemeMode
import ai.bayurizki.oplosan.data.UpdateDefaults
import ai.bayurizki.oplosan.data.HealthKind
import ai.bayurizki.oplosan.data.ProviderDraft
import ai.bayurizki.oplosan.data.ProviderGroup
import ai.bayurizki.oplosan.data.ProviderSlot
import ai.bayurizki.oplosan.data.SlotHealth
import ai.bayurizki.oplosan.ui.SettingsViewModel
import ai.bayurizki.oplosan.ui.UpdateEvent
import ai.bayurizki.oplosan.ui.UpdateMessageKind
import ai.bayurizki.oplosan.ui.UpdateUiState
import ai.bayurizki.oplosan.ui.components.BrandMark
import ai.bayurizki.oplosan.ui.components.ChatBackgroundPreview
import ai.bayurizki.oplosan.ui.components.FileImage
import ai.bayurizki.oplosan.ui.components.GroupTag
import ai.bayurizki.oplosan.ui.components.MarkdownText
import ai.bayurizki.oplosan.ui.components.PillBadge
import ai.bayurizki.oplosan.update.ApkInstaller
import ai.bayurizki.oplosan.update.UpdateInfo
import ai.bayurizki.oplosan.util.AppConsoleLogger
import ai.bayurizki.oplosan.util.ConsoleFilter
import ai.bayurizki.oplosan.util.ConsoleLevel
import ai.bayurizki.oplosan.util.ConsoleLogEntry
import ai.bayurizki.oplosan.util.formatBytes
import ai.bayurizki.oplosan.ui.theme.OplosanAmberSoft
import ai.bayurizki.oplosan.ui.theme.OplosanAmberText
import ai.bayurizki.oplosan.ui.theme.OplosanBackground
import ai.bayurizki.oplosan.ui.theme.OplosanBlue
import ai.bayurizki.oplosan.ui.theme.OplosanBlueBorder
import ai.bayurizki.oplosan.ui.theme.OplosanBlueDark
import ai.bayurizki.oplosan.ui.theme.OplosanBlueSoft
import ai.bayurizki.oplosan.ui.theme.OplosanCodeBackground
import ai.bayurizki.oplosan.ui.theme.OplosanBorder
import ai.bayurizki.oplosan.ui.theme.OplosanBorderStrong
import ai.bayurizki.oplosan.ui.theme.OplosanRed
import ai.bayurizki.oplosan.ui.theme.OplosanRedBorder
import ai.bayurizki.oplosan.ui.theme.OplosanRedDark
import ai.bayurizki.oplosan.ui.theme.OplosanRedSoft
import ai.bayurizki.oplosan.ui.theme.OplosanSlateSoft
import ai.bayurizki.oplosan.ui.theme.OplosanTextMuted
import ai.bayurizki.oplosan.ui.theme.OplosanTextPrimary
import ai.bayurizki.oplosan.ui.theme.OplosanTextSecondary
import ai.bayurizki.oplosan.ui.theme.OplosanSurface
import ai.bayurizki.oplosan.ui.theme.OplosanWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private enum class DisplayStatus { READY, COOLDOWN_429, QUOTA_EXHAUSTED, UNCONFIGURED, UNVERIFIED }

enum class SettingsTab(val label: String, val icon: ImageVector) {
    GENERAL("General", Icons.Rounded.Tune),
    API_KEYS("API Key", Icons.Rounded.Key),
    ABOUT("Tentang", Icons.Rounded.Info),
    LOG("Log", Icons.Rounded.Terminal)
}

@Composable
fun SettingsScreen(
    initialTab: SettingsTab = SettingsTab.GENERAL,
    onBack: () -> Unit
) {
    val viewModel: SettingsViewModel = viewModel()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val health by viewModel.health.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val testingSlotIds by viewModel.testingSlotIds.collectAsStateWithLifecycle()
    val logEntries by AppConsoleLogger.entries.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val backgroundPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.importChatBackground(uri)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Returning from the "install unknown apps" system screen auto-opens the installer once granted.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onAppResumed()
    }

    LaunchedEffect(Unit) {
        viewModel.updateEvents.collect { event ->
            when (event) {
                is UpdateEvent.LaunchInstaller -> {
                    runCatching {
                        context.startActivity(ApkInstaller.installIntent(context, File(event.apkPath)))
                    }.onFailure {
                        snackbarHostState.showSnackbar("Tidak dapat membuka pemasang paket Android.")
                    }
                }

                UpdateEvent.RequestInstallPermission -> {
                    runCatching {
                        context.startActivity(ApkInstaller.installPermissionIntent(context))
                    }.onFailure {
                        snackbarHostState.showSnackbar("Tidak dapat membuka pengaturan izin pemasangan.")
                    }
                }
            }
        }
    }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val hasActiveCooldown = health.values.any { it.kind == HealthKind.COOLDOWN_429 && it.untilMillis > now }
    LaunchedEffect(hasActiveCooldown) {
        if (hasActiveCooldown) {
            while (isActive) {
                delay(1000L)
                now = System.currentTimeMillis()
            }
        }
    }

    var editingSlot by remember { mutableStateOf<ProviderSlot?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deletingSlot by remember { mutableStateOf<ProviderSlot?>(null) }

    var editingPersona by remember { mutableStateOf<Persona?>(null) }
    var showAddPersona by remember { mutableStateOf(false) }
    var deletingPersona by remember { mutableStateOf<Persona?>(null) }

    var selectedTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }

    BackHandler(onBack = onBack)

    val providers = settings.providers
    val activeCount = providers.count { it.enabled }
    val readyCount = providers.count { slot ->
        slot.isEligible && effectiveHealth(health, slot.id, now).kind == HealthKind.READY
    }
    val issueCount = providers.count { slot ->
        val configured = !(slot.builtIn && slot.apiKey.isBlank())
        configured && effectiveHealth(health, slot.id, now).kind != HealthKind.READY
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = OplosanBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                SettingsTopBar(onBack = onBack)
                SettingsTabBar(selected = selectedTab, onSelect = { selectedTab = it })
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        key(selectedTab) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    SettingsTab.GENERAL -> {
                        item(key = "theme-header") {
                            SectionHeader(
                                title = "Tampilan",
                                subtitle = "Pilih tema aplikasi. Perubahan langsung diterapkan dan disimpan."
                            )
                        }

                        item(key = "theme-selector") {
                            ThemeSelectorCard(
                                selected = settings.themeMode,
                                onSelect = { mode ->
                                    viewModel.setThemeMode(mode)
                                    scope.launch { snackbarHostState.showSnackbar("Tema: ${themeModeLabel(mode)}") }
                                }
                            )
                        }

                        item(key = "persona-header") {
                            SectionHeader(
                                title = "Karakter / Persona AI",
                                subtitle = "Karakter aktif dikirim sebagai pesan system pertama di setiap request."
                            )
                        }

                        item(key = "persona-section") {
                            PersonaSectionCard(
                                personas = settings.personas,
                                activePersonaId = settings.activePersonaId,
                                onSelect = { id ->
                                    viewModel.setActivePersona(id)
                                    val name = settings.personas.firstOrNull { it.id == id }?.name ?: "Default (Netral)"
                                    scope.launch { snackbarHostState.showSnackbar("Karakter aktif: $name") }
                                },
                                onAdd = { showAddPersona = true },
                                onEdit = { persona -> editingPersona = persona },
                                onDelete = { persona -> deletingPersona = persona }
                            )
                        }

                        item(key = "background-header") {
                            SectionHeader(
                                title = "Latar Belakang Chat",
                                subtitle = "Personalisasi latar percakapan dengan tema bawaan atau gambar dari galeri."
                            )
                        }

                        item(key = "background-section") {
                            ChatBackgroundCard(
                                presetId = settings.chatBackgroundPreset,
                                customImagePath = settings.chatBackgroundImagePath,
                                onSelectPreset = { id ->
                                    viewModel.setChatBackgroundPreset(id)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Latar belakang: ${ChatBackgrounds.find(id).label}")
                                    }
                                },
                                onPickImage = {
                                    runCatching {
                                        backgroundPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }.onFailure {
                                        scope.launch { snackbarHostState.showSnackbar("Galeri tidak tersedia di perangkat ini.") }
                                    }
                                },
                                onClearImage = {
                                    viewModel.clearChatBackgroundImage()
                                    scope.launch { snackbarHostState.showSnackbar("Gambar latar dihapus.") }
                                }
                            )
                        }
                    }

                    SettingsTab.API_KEYS -> {
                        item(key = "router-info") {
                            RouterInfoCard(
                                activeCount = activeCount,
                                readyCount = readyCount,
                                issueCount = issueCount,
                                onResetAll = {
                                    viewModel.resetAllHealth()
                                    scope.launch { snackbarHostState.showSnackbar("Semua status kesehatan direset.") }
                                }
                            )
                        }

                        item(key = "providers-header") {
                            SectionHeader(
                                title = "Slot Provider",
                                subtitle = "Urutkan dengan panah. Slot teratas dicoba lebih dulu."
                            )
                        }

                        itemsIndexed(
                            items = providers,
                            key = { _, slot -> slot.id }
                        ) { index, slot ->
                            ProviderCard(
                                index = index,
                                total = providers.size,
                                slot = slot,
                                healthMap = health,
                                now = now,
                                isTesting = slot.id in testingSlotIds,
                                onToggle = { enabled -> viewModel.setEnabled(slot.id, enabled) },
                                onMoveUp = { viewModel.moveProvider(slot.id, -1) },
                                onMoveDown = { viewModel.moveProvider(slot.id, +1) },
                                onReset = {
                                    viewModel.resetHealth(slot.id)
                                    scope.launch { snackbarHostState.showSnackbar("Status ${slot.label} direset.") }
                                },
                                onTest = { viewModel.testProviderConnection(slot.id) },
                                onEdit = { editingSlot = slot },
                                onDelete = { deletingSlot = slot }
                            )
                        }

                        item(key = "add-custom") {
                            Button(
                                onClick = { showAddDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp)
                                    .height(50.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OplosanRed, contentColor = OplosanWhite)
                            ) {
                                Text(
                                    text = "+ Tambah Provider Custom",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        item(key = "arena-models") {
                            ArenaModelCard(
                                selectedId = settings.arenaModel,
                                onSelect = { modelId ->
                                    viewModel.setArenaModel(modelId)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Model Arena Pro: ${ArenaModels.find(modelId).name}")
                                    }
                                }
                            )
                        }
                    }

                    SettingsTab.ABOUT -> {
                        item(key = "app-info") {
                            AppInfoCard()
                        }

                        item(key = "updates-header") {
                            SectionHeader(
                                title = "Pembaruan Aplikasi",
                                subtitle = "Periksa rilis terbaru dari GitHub Releases API."
                            )
                        }

                        item(key = "updates-section") {
                            UpdateSectionCard(
                                installedVersion = BuildConfig.VERSION_NAME,
                                endpoint = settings.updateEndpoint,
                                onEndpointChange = viewModel::setUpdateEndpoint,
                                state = updateState,
                                onCheck = viewModel::checkForUpdates
                            )
                        }

                        item(key = "security") {
                            SecurityCard()
                        }
                    }

                    SettingsTab.LOG -> {
                        item(key = "log-console") {
                            LogConsoleCard(
                                entries = logEntries,
                                onCopy = { text ->
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(
                                        ClipData.newPlainText("AI Oplosan Log", AppConsoleLogger.sanitize(text))
                                    )
                                    scope.launch { snackbarHostState.showSnackbar("Log console disalin.") }
                                },
                                onClear = {
                                    AppConsoleLogger.clear()
                                    scope.launch { snackbarHostState.showSnackbar("Log console dibersihkan.") }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val currentEditing = editingSlot
    if (currentEditing != null) {
        ProviderEditorDialog(
            isEdit = true,
            initial = ProviderDraft(
                label = currentEditing.label,
                baseUrl = currentEditing.baseUrl,
                apiKey = "",
                model = currentEditing.model
            ),
            hasStoredKey = currentEditing.apiKey.isNotBlank(),
            onDismiss = { editingSlot = null },
            onSave = { draft ->
                viewModel.updateProviderAndValidate(currentEditing.id, draft)
                editingSlot = null
            }
        )
    }

    if (showAddDialog) {
        ProviderEditorDialog(
            isEdit = false,
            initial = ProviderDraft(label = "", baseUrl = "", apiKey = "", model = ""),
            hasStoredKey = false,
            onDismiss = { showAddDialog = false },
            onSave = { draft ->
                viewModel.addCustomProvider(draft)
                showAddDialog = false
            }
        )
    }

    val pendingDelete = deletingSlot
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { deletingSlot = null },
            containerColor = OplosanSurface,
            shape = RoundedCornerShape(20.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(OplosanRedSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = OplosanRed,
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Hapus provider custom?",
                    style = MaterialTheme.typography.titleLarge,
                    color = OplosanTextPrimary
                )
            },
            text = {
                Text(
                    text = "\"${pendingDelete.label}\" akan dihapus dari daftar waterfall beserta API Key tersimpannya.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OplosanTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val label = pendingDelete.label
                        viewModel.deleteCustom(pendingDelete.id)
                        deletingSlot = null
                        scope.launch { snackbarHostState.showSnackbar("Provider $label dihapus.") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OplosanRed, contentColor = OplosanWhite),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Hapus", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSlot = null }) {
                    Text("Batal", color = OplosanTextSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    val currentEditingPersona = editingPersona
    if (currentEditingPersona != null) {
        PersonaEditorDialog(
            isEdit = true,
            initial = PersonaDraft(
                name = currentEditingPersona.name,
                description = currentEditingPersona.description,
                systemPrompt = currentEditingPersona.systemPrompt
            ),
            onDismiss = { editingPersona = null },
            onSave = { draft ->
                viewModel.updatePersona(currentEditingPersona.id, draft)
                editingPersona = null
                scope.launch { snackbarHostState.showSnackbar("Karakter ${draft.name} diperbarui.") }
            }
        )
    }

    if (showAddPersona) {
        PersonaEditorDialog(
            isEdit = false,
            initial = PersonaDraft(name = "", description = "", systemPrompt = ""),
            onDismiss = { showAddPersona = false },
            onSave = { draft ->
                viewModel.addPersona(draft)
                showAddPersona = false
                scope.launch { snackbarHostState.showSnackbar("Karakter ${draft.name} ditambahkan.") }
            }
        )
    }

    val pendingDeletePersona = deletingPersona
    if (pendingDeletePersona != null) {
        AlertDialog(
            onDismissRequest = { deletingPersona = null },
            containerColor = OplosanSurface,
            shape = RoundedCornerShape(20.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(OplosanRedSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = OplosanRed,
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Hapus karakter?",
                    style = MaterialTheme.typography.titleLarge,
                    color = OplosanTextPrimary
                )
            },
            text = {
                Text(
                    text = "\"${pendingDeletePersona.name}\" akan dihapus permanen. Jika karakter ini sedang aktif, Default (Netral) akan digunakan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OplosanTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = pendingDeletePersona.name
                        viewModel.deletePersona(pendingDeletePersona.id)
                        deletingPersona = null
                        scope.launch { snackbarHostState.showSnackbar("Karakter $name dihapus.") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OplosanRed, contentColor = OplosanWhite),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Hapus", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingPersona = null }) {
                    Text("Batal", color = OplosanTextSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (updateState.availableUpdate != null || updateState.downloading || updateState.downloadedFile != null) {
        UpdateDialog(
            state = updateState,
            installedVersion = BuildConfig.VERSION_NAME,
            onDismiss = viewModel::dismissUpdateDialog,
            onDownload = viewModel::downloadAndInstallUpdate,
            onCancelDownload = viewModel::cancelDownload,
            onInstallNow = viewModel::installDownloaded,
            onCopyCode = { code ->
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("AI Oplosan", code))
                scope.launch { snackbarHostState.showSnackbar("Blok kode disalin.") }
            }
        )
    }
}

@Composable
private fun SettingsTopBar(onBack: () -> Unit) {
    Surface(color = OplosanSurface) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 4.dp, vertical = 0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        tint = OplosanTextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pengaturan",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = OplosanTextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "Preferensi aplikasi & koneksi AI",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = OplosanTextSecondary,
                        maxLines = 1
                    )
                }
                BrandMark(size = 28.dp)
                Spacer(Modifier.width(12.dp))
            }
            HorizontalDivider(color = OplosanBorder)
        }
    }
}

@Composable
private fun RouterInfoCard(
    activeCount: Int,
    readyCount: Int,
    issueCount: Int,
    onResetAll: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OplosanSurface,
        border = BorderStroke(1.dp, OplosanBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(OplosanBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.AltRoute,
                        contentDescription = null,
                        tint = OplosanBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Waterfall Router",
                        style = MaterialTheme.typography.titleMedium,
                        color = OplosanTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Slot dicoba berurutan dari atas. Gagal karena 401, 402, 403, 429, 5xx, atau timeout sebelum token pertama otomatis dialihkan ke slot berikutnya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OplosanTextSecondary,
                        lineHeight = 17.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatBox(label = "Aktif", value = activeCount, valueColor = OplosanBlueDark, containerColor = OplosanBlueSoft)
                StatBox(label = "Siap", value = readyCount, valueColor = OplosanBlueDark, containerColor = OplosanBlueSoft)
                StatBox(label = "Bermasalah", value = issueCount, valueColor = OplosanRedDark, containerColor = OplosanRedSoft)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onResetAll,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, OplosanBorderStrong),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = OplosanSurface, contentColor = OplosanTextPrimary),
                contentPadding = PaddingValues(vertical = 9.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Reset Semua Status", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun RowScope.StatBox(
    label: String,
    value: Int,
    valueColor: Color,
    containerColor: Color
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 10.5.sp,
            color = valueColor.copy(alpha = 0.85f),
            maxLines = 1
        )
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(start = 4.dp, top = 8.dp, end = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = OplosanTextPrimary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = OplosanTextSecondary
        )
    }
}

private fun effectiveHealth(health: Map<String, SlotHealth>, id: String, now: Long): SlotHealth {
    val stored = health[id] ?: return SlotHealth()
    if (stored.kind == HealthKind.COOLDOWN_429 && now >= stored.untilMillis) return SlotHealth()
    return stored
}

@Composable
private fun ProviderCard(
    index: Int,
    total: Int,
    slot: ProviderSlot,
    healthMap: Map<String, SlotHealth>,
    now: Long,
    isTesting: Boolean,
    onToggle: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onTest: () -> Unit,
    onReset: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val effective = effectiveHealth(healthMap, slot.id, now)
    val displayStatus = when {
        slot.builtIn && slot.apiKey.isBlank() -> DisplayStatus.UNCONFIGURED
        effective.kind == HealthKind.COOLDOWN_429 -> DisplayStatus.COOLDOWN_429
        effective.kind == HealthKind.QUOTA_EXHAUSTED -> DisplayStatus.QUOTA_EXHAUSTED
        effective.kind == HealthKind.UNVERIFIED -> DisplayStatus.UNVERIFIED
        else -> DisplayStatus.READY
    }
    val remainingSeconds = if (displayStatus == DisplayStatus.COOLDOWN_429) {
        ((effective.untilMillis - now + 999L) / 1000L).coerceAtLeast(1L)
    } else {
        0L
    }

    val statusText = when (displayStatus) {
        DisplayStatus.READY -> "Siap"
        DisplayStatus.COOLDOWN_429 -> if (remainingSeconds > 0) "Cooldown 429 · ${remainingSeconds} dtk" else "Cooldown 429"
        DisplayStatus.QUOTA_EXHAUSTED -> "Kuota Habis"
        DisplayStatus.UNCONFIGURED -> "Belum Ada API Key"
        DisplayStatus.UNVERIFIED -> "Belum Terverifikasi"
    }
    val statusContainer = when (displayStatus) {
        DisplayStatus.READY -> OplosanBlueSoft
        DisplayStatus.COOLDOWN_429, DisplayStatus.UNVERIFIED -> OplosanAmberSoft
        DisplayStatus.QUOTA_EXHAUSTED -> OplosanRedSoft
        DisplayStatus.UNCONFIGURED -> OplosanSlateSoft
    }
    val statusContent = when (displayStatus) {
        DisplayStatus.READY -> OplosanBlueDark
        DisplayStatus.COOLDOWN_429, DisplayStatus.UNVERIFIED -> OplosanAmberText
        DisplayStatus.QUOTA_EXHAUSTED -> OplosanRedDark
        DisplayStatus.UNCONFIGURED -> OplosanTextSecondary
    }
    val statusIcon = when (displayStatus) {
        DisplayStatus.READY -> Icons.Rounded.CheckCircle
        DisplayStatus.COOLDOWN_429 -> Icons.Rounded.Timer
        DisplayStatus.QUOTA_EXHAUSTED -> Icons.Rounded.Block
        DisplayStatus.UNCONFIGURED -> Icons.Rounded.Key
        DisplayStatus.UNVERIFIED -> Icons.Rounded.HourglassEmpty
    }

    val keyStatus = when {
        slot.apiKey.isNotBlank() -> {
            val suffix = if (slot.apiKey.length > 4) "****${slot.apiKey.takeLast(4)}" else "****"
            "API Key tersimpan ($suffix)"
        }
        slot.builtIn -> "API Key belum diisi"
        else -> "Tanpa API Key (custom)"
    }

    val hint = when {
        !slot.enabled -> "Nonaktif · tidak dicoba router"
        displayStatus == DisplayStatus.COOLDOWN_429 -> "Otomatis pulih saat cooldown berakhir"
        displayStatus == DisplayStatus.QUOTA_EXHAUSTED -> "Tekan reset untuk mencoba lagi"
        displayStatus == DisplayStatus.UNCONFIGURED -> "Isi API Key lewat tombol edit"
        displayStatus == DisplayStatus.UNVERIFIED -> "Tekan ikon uji koneksi untuk verifikasi"
        else -> "Siap digunakan"
    }

    val priorityContainer = when (slot.group) {
        ProviderGroup.FREE -> OplosanBlueSoft
        ProviderGroup.ARENA -> OplosanRedSoft
        ProviderGroup.CUSTOM -> OplosanAmberSoft
    }
    val priorityContent = when (slot.group) {
        ProviderGroup.FREE -> OplosanBlueDark
        ProviderGroup.ARENA -> OplosanRedDark
        ProviderGroup.CUSTOM -> OplosanAmberText
    }
    val switchTrack = if (slot.group == ProviderGroup.ARENA) OplosanBlue else OplosanRed
    val canTest = !isTesting && (slot.apiKey.isNotBlank() || !slot.builtIn)
    val canReset = !isTesting && (effective.kind == HealthKind.COOLDOWN_429 || effective.kind == HealthKind.QUOTA_EXHAUSTED)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OplosanSurface,
        border = BorderStroke(1.dp, if (slot.enabled) OplosanBorder else OplosanBorder.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(priorityContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#${index + 1}",
                        color = priorityContent,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slot.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (slot.enabled) OplosanTextPrimary else OplosanTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GroupTag(group = slot.group)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Model: ${slot.model}",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = OplosanBlueDark,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = slot.baseUrl,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.5.sp,
                        color = OplosanTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(4.dp))
                Switch(
                    checked = slot.enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OplosanWhite,
                        checkedTrackColor = switchTrack,
                        checkedBorderColor = switchTrack,
                        uncheckedThumbColor = OplosanWhite,
                        uncheckedTrackColor = OplosanBorderStrong,
                        uncheckedBorderColor = OplosanBorderStrong
                    )
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isTesting) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(OplosanAmberSoft)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            color = OplosanAmberText,
                            strokeWidth = 1.8.dp
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Menguji koneksi...",
                            style = MaterialTheme.typography.labelSmall,
                            color = OplosanAmberText,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(statusContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusContent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusContent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = keyStatus,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = OplosanTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = OplosanBorder)
            Row(
                modifier = Modifier.padding(top = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 10.5.sp,
                    color = OplosanTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                CardIconButton(
                    icon = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Naikkan prioritas ${slot.label}",
                    enabled = index > 0,
                    onClick = onMoveUp
                )
                CardIconButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Turunkan prioritas ${slot.label}",
                    enabled = index < total - 1,
                    onClick = onMoveDown
                )
                CardIconButton(
                    icon = Icons.Rounded.NetworkCheck,
                    contentDescription = "Uji koneksi ${slot.label}",
                    enabled = canTest,
                    tint = OplosanBlue,
                    onClick = onTest
                )
                CardIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Reset status ${slot.label}",
                    enabled = canReset,
                    tint = if (canReset) OplosanRed else OplosanTextMuted,
                    onClick = onReset
                )
                CardIconButton(
                    icon = Icons.Rounded.Edit,
                    contentDescription = "Edit ${slot.label}",
                    onClick = onEdit
                )
                if (!slot.builtIn) {
                    CardIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus ${slot.label}",
                        tint = OplosanRed,
                        onClick = onDelete
                    )
                }
            }
        }
    }
}

@Composable
private fun CardIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color = OplosanTextSecondary
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(34.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else OplosanBorderStrong,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ArenaModelCard(selectedId: String, onSelect: (String) -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OplosanSurface,
        border = BorderStroke(1.dp, OplosanBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(OplosanBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = OplosanBlue,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Model Arena Pro",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OplosanTextPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Dipakai saat mode Arena Pro aktif. Permintaan dirotasi bergiliran ke pool Arena Key 1-3 yang sehat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OplosanTextSecondary,
                        lineHeight = 17.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            ArenaModels.ALL.forEach { model ->
                val selected = model.id == selectedId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) OplosanBlueSoft else OplosanBackground)
                        .border(
                            1.dp,
                            if (selected) OplosanBlueBorder else OplosanBorder,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelect(model.id) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onSelect(model.id) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = OplosanBlue,
                            unselectedColor = OplosanBorderStrong
                        )
                    )
                    Spacer(Modifier.width(2.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = model.id,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) OplosanBlueDark else OplosanTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${model.name} · ${model.description}",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = OplosanTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTabBar(selected: SettingsTab, onSelect: (SettingsTab) -> Unit) {
    Surface(color = OplosanSurface) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(OplosanSlateSoft)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SettingsTab.entries.forEach { tab ->
                    val active = tab == selected
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (active) OplosanRed else Color.Transparent)
                            .clickable { onSelect(tab) }
                            .padding(horizontal = 4.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = if (active) OplosanWhite else OplosanTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (active) OplosanWhite else OplosanTextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
            HorizontalDivider(color = OplosanBorder)
        }
    }
}

@Composable
private fun LogConsoleCard(
    entries: List<ConsoleLogEntry>,
    onCopy: (String) -> Unit,
    onClear: () -> Unit
) {
    var filterName by rememberSaveable { mutableStateOf(ConsoleFilter.ALL.name) }
    val filter = runCatching { ConsoleFilter.valueOf(filterName) }.getOrDefault(ConsoleFilter.ALL)
    var autoScroll by rememberSaveable { mutableStateOf(true) }
    val visible = remember(entries, filter) { AppConsoleLogger.filtered(entries, filter) }
    val scrollState = rememberScrollState()
    LaunchedEffect(visible.size, filter, autoScroll, entries.size) {
        if (autoScroll && visible.isNotEmpty()) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = OplosanSurface,
        border = BorderStroke(1.dp, OplosanBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(OplosanBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = OplosanBlue,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Log Console",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OplosanTextPrimary
                    )
                    Text(
                        text = "Maksimal ${AppConsoleLogger.MAX_ENTRIES} baris terakhir di memori. API Key otomatis di-masking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OplosanTextSecondary
                    )
                }
                PillBadge(
                    text = "${visible.size}/${entries.size}",
                    containerColor = OplosanSlateSoft,
                    contentColor = OplosanTextSecondary
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ConsoleFilter.entries.forEach { option ->
                    val selected = option == filter
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(if (selected) OplosanBlue else OplosanSlateSoft)
                            .clickable { filterName = option.name }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) OplosanWhite else OplosanTextSecondary
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "Auto-scroll",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = OplosanTextSecondary
                )
                Spacer(Modifier.width(4.dp))
                Switch(
                    checked = autoScroll,
                    onCheckedChange = { autoScroll = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OplosanWhite,
                        checkedTrackColor = OplosanBlue,
                        uncheckedThumbColor = OplosanWhite,
                        uncheckedTrackColor = OplosanBorderStrong
                    )
                )
            }

            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                shape = RoundedCornerShape(12.dp),
                color = OplosanCodeBackground,
                border = BorderStroke(1.dp, OplosanBorder)
            ) {
                if (visible.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Belum ada log.",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = OplosanTextMuted
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        visible.forEach { entry ->
                            val lineColor = when (entry.level) {
                                ConsoleLevel.INFO -> Color(0xFFE2E8F0)
                                ConsoleLevel.WARN -> Color(0xFFFBBF24)
                                ConsoleLevel.ERROR -> Color(0xFFF87171)
                            }
                            Text(
                                text = entry.format(),
                                color = lineColor,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onCopy(AppConsoleLogger.formatEntries(visible)) },
                    enabled = visible.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, OplosanBlueBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = OplosanBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Salin Log",
                        style = MaterialTheme.typography.labelMedium,
                        color = OplosanBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onClear,
                    enabled = entries.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, OplosanRedBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        tint = OplosanRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Bersihkan Log",
                        style = MaterialTheme.typography.labelMedium,
                        color = OplosanRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun AppInfoCard() {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = OplosanSurface,
        border = BorderStroke(1.dp, OplosanBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(size = 52.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Oplosan",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = OplosanTextPrimary,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Multi-provider AI chat dengan Waterfall Router",
                        style = MaterialTheme.typography.bodySmall,
                        color = OplosanTextSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                PillBadge(
                    text = "v${BuildConfig.VERSION_NAME}",
                    containerColor = OplosanBlueSoft,
                    contentColor = OplosanBlueDark,
                    icon = Icons.Rounded.CheckCircle
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Aplikasi chat native Android dengan routing otomatis ke beberapa provider OpenAI-compatible, streaming real-time, lampiran gambar, tema gelap, dan karakter AI kustom.",
                style = MaterialTheme.typography.bodySmall,
                color = OplosanTextSecondary,
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = OplosanBorder)
            Spacer(Modifier.height(10.dp))
            AppInfoRow(
                icon = Icons.Rounded.Info,
                label = "Versi terpasang",
                value = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
            )
            Spacer(Modifier.height(8.dp))
            AppInfoRow(
                icon = Icons.Rounded.Code,
                label = "Package name",
                value = BuildConfig.APPLICATION_ID
            )
            Spacer(Modifier.height(8.dp))
            AppInfoRow(
                icon = Icons.Rounded.Language,
                label = "Repositori",
                value = "github.com/${UpdateDefaults.GITHUB_OWNER}/${UpdateDefaults.GITHUB_REPO}"
            )
        }
    }
}

@Composable
private fun AppInfoRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(OplosanSlateSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OplosanTextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = OplosanTextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = OplosanTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SecurityCard() {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OplosanSurface,
        border = BorderStroke(1.dp, OplosanBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(OplosanBlueSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = OplosanBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Keamanan & Privasi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OplosanTextPrimary
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "API Key, endpoint, tema, dan karakter disimpan terenkripsi di perangkat menggunakan EncryptedSharedPreferences. Data hanya dikirim ke Base URL provider dan endpoint pembaruan yang Anda atur; tidak ada server perantara atau telemetri.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OplosanTextSecondary,
                    lineHeight = 17.sp
                )
            }
        }
    }
}


@Composable
private fun ChatBackgroundCard(
    presetId: String,
    customImagePath: String?,
    onSelectPreset: (String) -> Unit,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit
) {
    val customFile = remember(customImagePath) {
        customImagePath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }
    val customActive = customFile != null

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OplosanSurface,
        border = BorderStroke(1.dp, OplosanBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(OplosanBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = OplosanBlue,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Latar Belakang Chat",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OplosanTextPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Pilih tema bawaan atau unggah gambar dari galeri.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OplosanTextSecondary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                ChatBackgrounds.PRESETS.forEach { preset ->
                    BackgroundTile(
                        label = preset.label,
                        selected = !customActive && presetId == preset.id,
                        onClick = { onSelectPreset(preset.id) }
                    ) {
                        ChatBackgroundPreview(
                            presetId = preset.id,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                }
                BackgroundTile(
                    label = if (customActive) "Ganti" else "Upload",
                    selected = customActive,
                    onClick = onPickImage
                ) {
                    if (customFile != null) {
                        FileImage(
                            path = customFile.absolutePath,
                            modifier = Modifier.matchParentSize(),
                            contentDescription = "Latar belakang chat kustom",
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .matchParentSize()
                                .background(OplosanSlateSoft),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = OplosanBlue,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Media",
                                style = MaterialTheme.typography.labelSmall,
                                color = OplosanTextSecondary
                            )
                        }
                    }
                }
            }

            if (customActive) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = OplosanBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Gambar kustom aktif",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.5.sp,
                        color = OplosanTextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onClearImage,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = OplosanRed,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Hapus Gambar",
                            style = MaterialTheme.typography.labelSmall,
                            color = OplosanRed
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Ketuk Upload untuk memilih gambar latar dari galeri. Gambar dipotong otomatis mengikuti layar.",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = OplosanTextMuted,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
private fun BackgroundTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(54.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 54.dp, height = 76.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(
                    if (selected) 2.dp else 1.dp,
                    if (selected) OplosanBlue else OplosanBorder,
                    RoundedCornerShape(12.dp)
                )
                .clickable(onClick = onClick)
                .semantics {
                    contentDescription = "Latar belakang $label"
                    this.selected = selected
                }
        ) {
            content()
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(OplosanBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Dipilih",
                        tint = OplosanWhite,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) OplosanBlueDark else OplosanTextSecondary,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

private fun validateBaseUrl(raw: String): String? {
    val value = raw.trim()
    if (value.isEmpty()) return "Base URL wajib diisi."
    val uri = runCatching { Uri.parse(value) }.getOrNull() ?: return "Format URL tidak valid."
    val scheme = uri.scheme?.lowercase()
    val host = uri.host?.lowercase()
    if (scheme != "https" && scheme != "http") return "URL harus diawali https:// atau http://"
    if (host.isNullOrBlank()) return "Host URL tidak valid."
    if (scheme == "http" && host !in setOf("localhost", "127.0.0.1", "10.0.2.2")) {
        return "Gunakan https://. http:// hanya diizinkan untuk localhost."
    }
    return null
}

@Composable
private fun ProviderEditorDialog(
    isEdit: Boolean,
    initial: ProviderDraft,
    hasStoredKey: Boolean,
    onDismiss: () -> Unit,
    onSave: (ProviderDraft) -> Unit
) {
    var label by remember { mutableStateOf(initial.label) }
    var baseUrl by remember { mutableStateOf(initial.baseUrl) }
    var apiKey by remember { mutableStateOf("") }
    var model by remember { mutableStateOf(initial.model) }
    var keyVisible by remember { mutableStateOf(false) }
    var attempted by remember { mutableStateOf(false) }

    val urlError = validateBaseUrl(baseUrl)
    val labelError = label.isBlank()
    val modelError = model.isBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = OplosanSurface,
                shadowElevation = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(size = 32.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEdit) "Edit Provider" else "Tambah Provider Custom",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = OplosanTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isEdit) "Perbarui koneksi & kredensial slot" else "Endpoint OpenAI-compatible",
                                style = MaterialTheme.typography.bodySmall,
                                color = OplosanTextSecondary
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Tutup dialog",
                                tint = OplosanTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    EditorFieldLabel("Label")
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Contoh: Server Lokal") },
                        singleLine = true,
                        isError = attempted && labelError,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        supportingText = if (attempted && labelError) {
                            { Text("Label wajib diisi.") }
                        } else {
                            null
                        }
                    )

                    EditorFieldLabel("Base URL")
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("https://api.example.com/v1") },
                        singleLine = true,
                        isError = attempted && urlError != null,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                        supportingText = {
                            if (attempted && urlError != null) {
                                Text(urlError)
                            } else {
                                Text("Path /chat/completions ditambahkan otomatis.")
                            }
                        }
                    )

                    EditorFieldLabel("API Key")
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                if (isEdit && hasStoredKey) "Kosongkan untuk mempertahankan API Key"
                                else if (isEdit) "Belum ada API Key tersimpan"
                                else "Opsional untuk server lokal"
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                        trailingIcon = {
                            IconButton(onClick = { keyVisible = !keyVisible }) {
                                Icon(
                                    imageVector = if (keyVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (keyVisible) "Sembunyikan API Key" else "Tampilkan API Key",
                                    tint = OplosanTextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        supportingText = {
                            Text(
                                when {
                                    isEdit && hasStoredKey -> "Kosongkan untuk mempertahankan API Key. Koneksi diuji ulang saat disimpan."
                                    isEdit -> "Belum ada API Key tersimpan. Isi untuk mengaktifkan; koneksi diuji saat disimpan."
                                    else -> "API Key disimpan terenkripsi dan diuji koneksinya sebelum status Siap."
                                }
                            )
                        }
                    )

                    EditorFieldLabel("Model ID")
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("nama-model") },
                        singleLine = true,
                        isError = attempted && modelError,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                        supportingText = if (attempted && modelError) {
                            { Text("Model ID wajib diisi.") }
                        } else {
                            null
                        }
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, OplosanBorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = OplosanSurface, contentColor = OplosanTextPrimary)
                        ) {
                            Text("Batal", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                attempted = true
                                val validUrl = validateBaseUrl(baseUrl)
                                if (!labelError && !modelError && validUrl == null) {
                                    onSave(
                                        ProviderDraft(
                                            label = label.trim(),
                                            baseUrl = baseUrl.trim().trimEnd('/'),
                                            apiKey = apiKey.trim(),
                                            model = model.trim()
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OplosanRed, contentColor = OplosanWhite)
                        ) {
                            Text(
                                text = "Simpan & Uji",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorFieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = OplosanTextPrimary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)
    )
}


private fun themeModeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "Ikuti Sistem"
    ThemeMode.LIGHT -> "Mode Terang"
    ThemeMode.DARK -> "Mode Gelap"
}

@Composable
private fun ThemeSelectorCard(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val options = listOf(
        Triple(ThemeMode.SYSTEM, "Ikuti Sistem", Icons.Rounded.BrightnessAuto),
        Triple(ThemeMode.LIGHT, "Mode Terang", Icons.Rounded.LightMode),
        Triple(ThemeMode.DARK, "Mode Gelap", Icons.Rounded.DarkMode)
    )
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OplosanSurface,
        border = BorderStroke(1.dp, OplosanBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (mode, label, icon) ->
                val isSelected = mode == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) OplosanBlueSoft else OplosanBackground)
                        .border(
                            1.dp,
                            if (isSelected) OplosanBlue else OplosanBorder,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelect(mode) }
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) OplosanBlue else OplosanSlateSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) OplosanWhite else OplosanTextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) OplosanBlueDark else OplosanTextPrimary,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(3.dp))
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Tema aktif",
                            tint = OplosanBlue,
                            modifier = Modifier.size(15.dp)
                        )
                    } else {
                        Spacer(Modifier.height(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonaSectionCard(
    personas: List<Persona>,
    activePersonaId: String,
    onSelect: (String) -> Unit,
    onAdd: () -> Unit,
    onEdit: (Persona) -> Unit,
    onDelete: (Persona) -> Unit
) {
    val active = personas.firstOrNull { it.id == activePersonaId } ?: PersonaDefaults.defaultPersona()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OplosanSurface,
        border = BorderStroke(1.dp, OplosanBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(OplosanRedSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = OplosanRed,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Karakter Aktif",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OplosanTextPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${active.name} · ${active.description.ifBlank { "Tanpa deskripsi." }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = OplosanTextSecondary,
                        lineHeight = 17.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            personas.forEach { persona ->
                val selected = persona.id == active.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) OplosanBlueSoft else OplosanBackground)
                        .border(
                            1.dp,
                            if (selected) OplosanBlueBorder else OplosanBorder,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelect(persona.id) }
                        .padding(start = 4.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onSelect(persona.id) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = OplosanBlue,
                            unselectedColor = OplosanBorderStrong
                        )
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = persona.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = OplosanTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (persona.builtIn) "BAWAAN" else "KUSTOM",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = if (persona.builtIn) OplosanTextSecondary else OplosanAmberText,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (persona.builtIn) OplosanSlateSoft else OplosanAmberSoft)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = persona.description.ifBlank { "Tanpa deskripsi." },
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.5.sp,
                            color = OplosanTextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!persona.builtIn) {
                        CardIconButton(
                            icon = Icons.Rounded.Edit,
                            contentDescription = "Edit karakter ${persona.name}",
                            onClick = { onEdit(persona) }
                        )
                        CardIconButton(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus karakter ${persona.name}",
                            tint = OplosanRed,
                            onClick = { onDelete(persona) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Button(
                onClick = onAdd,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = OplosanRed, contentColor = OplosanWhite)
            ) {
                Text(
                    text = "+ Tambah Karakter",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PersonaEditorDialog(
    isEdit: Boolean,
    initial: PersonaDraft,
    onDismiss: () -> Unit,
    onSave: (PersonaDraft) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var description by remember { mutableStateOf(initial.description) }
    var prompt by remember { mutableStateOf(initial.systemPrompt) }
    var attempted by remember { mutableStateOf(false) }

    val nameError = name.isBlank()
    val descriptionError = description.isBlank()
    val promptError = prompt.isBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = OplosanSurface,
                shadowElevation = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(OplosanRedSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = OplosanRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEdit) "Edit Karakter" else "Tambah Karakter",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = OplosanTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isEdit) "Perbarui persona kustom" else "Persona kustom dengan instruksi sistem",
                                style = MaterialTheme.typography.bodySmall,
                                color = OplosanTextSecondary
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Tutup dialog",
                                tint = OplosanTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    EditorFieldLabel("Nama Karakter")
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Contoh: Mentor Produk") },
                        singleLine = true,
                        isError = attempted && nameError,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        supportingText = if (attempted && nameError) {
                            { Text("Nama karakter wajib diisi.") }
                        } else {
                            null
                        }
                    )

                    EditorFieldLabel("Deskripsi Singkat")
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Contoh: Menjawab dengan gaya mentor yang sabar") },
                        singleLine = true,
                        isError = attempted && descriptionError,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        supportingText = if (attempted && descriptionError) {
                            { Text("Deskripsi singkat wajib diisi.") }
                        } else {
                            null
                        }
                    )

                    EditorFieldLabel("Instruksi Sistem")
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Contoh: Jawab seperti mentor produk yang sabar, berikan langkah praktis dan contoh singkat.") },
                        minLines = 4,
                        maxLines = 8,
                        isError = attempted && promptError,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        supportingText = {
                            if (attempted && promptError) {
                                Text("Instruksi sistem wajib diisi.")
                            } else {
                                Text("Dikirim sebagai pesan system pertama di setiap request.")
                            }
                        }
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, OplosanBorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = OplosanSurface,
                                contentColor = OplosanTextPrimary
                            )
                        ) {
                            Text("Batal", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                attempted = true
                                if (!nameError && !descriptionError && !promptError) {
                                    onSave(
                                        PersonaDraft(
                                            name = name.trim(),
                                            description = description.trim(),
                                            systemPrompt = prompt.trim()
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OplosanRed, contentColor = OplosanWhite),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isEdit) "Simpan Perubahan" else "Simpan Karakter",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateMessageBox(message: String, kind: UpdateMessageKind) {
    val container = when (kind) {
        UpdateMessageKind.SUCCESS, UpdateMessageKind.INFO, UpdateMessageKind.NONE -> OplosanBlueSoft
        UpdateMessageKind.WARNING -> OplosanAmberSoft
        UpdateMessageKind.ERROR -> OplosanRedSoft
    }
    val content = when (kind) {
        UpdateMessageKind.SUCCESS, UpdateMessageKind.INFO, UpdateMessageKind.NONE -> OplosanBlueDark
        UpdateMessageKind.WARNING -> OplosanAmberText
        UpdateMessageKind.ERROR -> OplosanRedDark
    }
    val icon = when (kind) {
        UpdateMessageKind.SUCCESS -> Icons.Rounded.CheckCircle
        UpdateMessageKind.WARNING -> Icons.Rounded.WarningAmber
        UpdateMessageKind.ERROR -> Icons.Rounded.ErrorOutline
        UpdateMessageKind.INFO, UpdateMessageKind.NONE -> Icons.Rounded.CloudDownload
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(container)
            .padding(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(16.dp)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            color = content,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun UpdateSectionCard(
    installedVersion: String,
    endpoint: String,
    onEndpointChange: (String) -> Unit,
    state: UpdateUiState,
    onCheck: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OplosanSurface,
        border = BorderStroke(1.dp, OplosanBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(OplosanBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        tint = OplosanBlue,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pembaruan Aplikasi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = OplosanTextPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Versi terpasang: v$installedVersion",
                        style = MaterialTheme.typography.bodySmall,
                        color = OplosanTextSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                PillBadge(
                    text = "v$installedVersion",
                    containerColor = OplosanBlueSoft,
                    contentColor = OplosanBlueDark,
                    icon = Icons.Rounded.CheckCircle
                )
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = endpoint,
                onValueChange = onEndpointChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("URL Endpoint Update") },
                placeholder = { Text(UpdateDefaults.DEFAULT_ENDPOINT) },
                minLines = 2,
                maxLines = 3,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = OplosanTextPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                supportingText = {
                    Text("Default mengarah ke rilis terbaru repositori GitHub ai-oplosan. Endpoint tetap bisa diedit.")
                }
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = onCheck,
                enabled = !state.checking && !state.downloading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OplosanRed,
                    contentColor = OplosanWhite,
                    disabledContainerColor = OplosanBorder,
                    disabledContentColor = OplosanTextMuted
                )
            ) {
                if (state.checking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = OplosanWhite,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Memeriksa...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Cek Pembaruan", fontWeight = FontWeight.Bold)
                }
            }

            val message = state.cardMessage
            if (message != null) {
                Spacer(Modifier.height(10.dp))
                UpdateMessageBox(message = message, kind = state.cardMessageKind)
            }
        }
    }
}

@Composable
private fun UpdateDialog(
    state: UpdateUiState,
    installedVersion: String,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallNow: () -> Unit,
    onCopyCode: (String) -> Unit
) {
    val info: UpdateInfo = state.availableUpdate ?: return
    val downloading = state.downloading
    val downloaded = state.downloadedFile != null
    val error = state.dialogError

    Dialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = OplosanSurface,
                shadowElevation = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(OplosanRedSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = OplosanRed,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pembaruan Tersedia",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = OplosanTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "v${info.versionLabel} · terpasang v$installedVersion",
                                style = MaterialTheme.typography.bodySmall,
                                color = OplosanTextSecondary
                            )
                        }
                        IconButton(
                            onClick = { if (!downloading) onDismiss() },
                            enabled = !downloading,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Tutup dialog pembaruan",
                                tint = OplosanTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "CATATAN RILIS",
                        style = MaterialTheme.typography.labelSmall,
                        color = OplosanTextSecondary,
                        letterSpacing = 0.7.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = OplosanBackground,
                        border = BorderStroke(1.dp, OplosanBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 210.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            if (info.changelog.isBlank()) {
                                Text(
                                    text = "Tidak ada catatan rilis untuk versi ini.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OplosanTextSecondary
                                )
                            } else {
                                MarkdownText(
                                    text = info.changelog,
                                    textColor = OplosanTextPrimary,
                                    onCopyCode = onCopyCode
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    val asset = info.asset
                    if (asset != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(OplosanSlateSoft)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = OplosanBlue,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = asset.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OplosanTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append("APK rilis")
                                        if (asset.sizeBytes > 0L) append(" · ${formatBytes(asset.sizeBytes)}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = OplosanTextSecondary
                                )
                            }
                        }
                    } else {
                        UpdateMessageBox(
                            message = "Rilis v${info.versionLabel} tidak menyertakan aset -release.apk yang dapat dipasang.",
                            kind = UpdateMessageKind.WARNING
                        )
                    }

                    if (downloading) {
                        Spacer(Modifier.height(12.dp))
                        if (state.totalBytes > 0L) {
                            LinearProgressIndicator(
                                progress = { state.progress / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = OplosanRed,
                                trackColor = OplosanBorder
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = OplosanRed,
                                trackColor = OplosanBorder
                            )
                        }
                        Spacer(Modifier.height(7.dp))
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Mengunduh pembaruan...",
                                style = MaterialTheme.typography.bodySmall,
                                color = OplosanTextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${state.progress}%",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = OplosanRed
                            )
                        }
                        Text(
                            text = buildString {
                                if (state.downloadedBytes > 0L) append(formatBytes(state.downloadedBytes))
                                if (state.totalBytes > 0L) {
                                    if (state.downloadedBytes > 0L) append(" dari ")
                                    append(formatBytes(state.totalBytes))
                                }
                                if (isEmpty()) append("Menyiapkan unduhan...")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = OplosanTextSecondary
                        )
                    }

                    if (downloaded && !downloading) {
                        Spacer(Modifier.height(12.dp))
                        UpdateMessageBox(
                            message = if (state.awaitingInstallPermission) {
                                "Unduhan selesai. Izinkan pemasangan dari AI Oplosan di Pengaturan Android, lalu kembali ke aplikasi ini untuk membuka pemasang paket secara otomatis."
                            } else {
                                "Unduhan selesai. Membuka pemasang paket Android..."
                            },
                            kind = if (state.awaitingInstallPermission) UpdateMessageKind.WARNING else UpdateMessageKind.SUCCESS
                        )
                    }

                    if (error != null) {
                        Spacer(Modifier.height(12.dp))
                        UpdateMessageBox(message = error, kind = UpdateMessageKind.ERROR)
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when {
                            downloading -> {
                                OutlinedButton(
                                    onClick = onCancelDownload,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, OplosanBorderStrong),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = OplosanSurface,
                                        contentColor = OplosanTextPrimary
                                    )
                                ) {
                                    Text("Batalkan", fontWeight = FontWeight.SemiBold)
                                }
                            }

                            downloaded -> {
                                OutlinedButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, OplosanBorderStrong),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = OplosanSurface,
                                        contentColor = OplosanTextPrimary
                                    )
                                ) {
                                    Text("Tutup", fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = onInstallNow,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = OplosanRed, contentColor = OplosanWhite),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Pasang Sekarang",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        maxLines = 1
                                    )
                                }
                            }

                            else -> {
                                OutlinedButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, OplosanBorderStrong),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = OplosanSurface,
                                        contentColor = OplosanTextPrimary
                                    )
                                ) {
                                    Text("Nanti", fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = onDownload,
                                    enabled = info.asset != null,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = OplosanRed, contentColor = OplosanWhite),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (error != null) "Coba Unduh Lagi" else "Unduh & Pasang",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
