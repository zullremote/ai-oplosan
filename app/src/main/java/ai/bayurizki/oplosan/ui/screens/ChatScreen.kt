package ai.bayurizki.oplosan.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.bayurizki.oplosan.data.MessageEntity
import ai.bayurizki.oplosan.data.MessageRole
import ai.bayurizki.oplosan.data.RoutingMode
import ai.bayurizki.oplosan.data.SessionEntity
import ai.bayurizki.oplosan.data.SessionType
import ai.bayurizki.oplosan.media.ImageUtils
import ai.bayurizki.oplosan.network.DiscussionOrchestrator
import ai.bayurizki.oplosan.ui.ChatDraft
import ai.bayurizki.oplosan.ui.ChatViewModel
import ai.bayurizki.oplosan.ui.SettingsViewModel
import ai.bayurizki.oplosan.ui.components.BrandMark
import ai.bayurizki.oplosan.ui.components.ChatBackgroundSurface
import ai.bayurizki.oplosan.ui.components.ChatInputBar
import ai.bayurizki.oplosan.ui.components.DraftBubble
import ai.bayurizki.oplosan.ui.components.MessageBubble
import ai.bayurizki.oplosan.ui.components.OplosanTopBar
import ai.bayurizki.oplosan.ui.theme.OplosanAmber
import ai.bayurizki.oplosan.ui.theme.OplosanAmberSoft
import ai.bayurizki.oplosan.ui.theme.OplosanAmberText
import ai.bayurizki.oplosan.ui.theme.OplosanBlueDark
import ai.bayurizki.oplosan.ui.theme.OplosanBackground
import ai.bayurizki.oplosan.ui.theme.OplosanBlue
import ai.bayurizki.oplosan.ui.theme.OplosanBlueSoft
import ai.bayurizki.oplosan.ui.theme.OplosanBorder
import ai.bayurizki.oplosan.ui.theme.OplosanRed
import ai.bayurizki.oplosan.ui.theme.OplosanRedSoft
import ai.bayurizki.oplosan.ui.theme.OplosanSlateSoft
import ai.bayurizki.oplosan.ui.theme.OplosanTextMuted
import ai.bayurizki.oplosan.ui.theme.OplosanTextPrimary
import ai.bayurizki.oplosan.ui.theme.OplosanTextSecondary
import ai.bayurizki.oplosan.ui.theme.OplosanSurface
import ai.bayurizki.oplosan.ui.theme.OplosanWhite
import kotlinx.coroutines.launch
import java.io.File

private data class PromptSuggestion(
    val icon: ImageVector,
    val text: String,
    val containerColor: Color,
    val iconColor: Color
)

@Composable
private fun promptSuggestions(): List<PromptSuggestion> = listOf(
    PromptSuggestion(
        icon = Icons.AutoMirrored.Rounded.AltRoute,
        text = "Jelaskan cara kerja waterfall router secara singkat",
        containerColor = OplosanBlueSoft,
        iconColor = OplosanBlue
    ),
    PromptSuggestion(
        icon = Icons.Rounded.Description,
        text = "Buat ringkasan rapat dari poin-poin penting",
        containerColor = OplosanAmberSoft,
        iconColor = OplosanAmberText
    ),
    PromptSuggestion(
        icon = Icons.Rounded.Edit,
        text = "Tulis ulang paragraf agar lebih jelas dan profesional",
        containerColor = OplosanRedSoft,
        iconColor = OplosanRed
    ),
    PromptSuggestion(
        icon = Icons.Rounded.Code,
        text = "Buat fungsi Kotlin untuk memvalidasi URL",
        containerColor = OplosanBlueSoft,
        iconColor = OplosanBlue
    )
)

@Composable
fun ChatScreen(
    onOpenSettings: () -> Unit,
    onOpenApiKeySettings: () -> Unit
) {
    val viewModel: ChatViewModel = viewModel()
    val settingsViewModel: SettingsViewModel = viewModel()
    val context = LocalContext.current

    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val currentSessionId by viewModel.currentSessionId.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val input by viewModel.input.collectAsStateWithLifecycle()
    val pendingAttachments by viewModel.pendingAttachments.collectAsStateWithLifecycle()
    val attachingCount by viewModel.attachingCount.collectAsStateWithLifecycle()
    val initialized by viewModel.initialized.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val health by settingsViewModel.health.collectAsStateWithLifecycle()
    val excludedParticipantIds by viewModel.excludedParticipantIds.collectAsStateWithLifecycle()
    val discussionRounds by viewModel.discussionRounds.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    // System back closes the history drawer first instead of leaving the app.
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    var sessionToDelete by remember { mutableStateOf<SessionEntity?>(null) }
    var cameraTempPath by rememberSaveable { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.attachImage(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = cameraTempPath?.let { File(it) }
        cameraTempPath = null
        if (success && file != null && file.exists() && file.length() > 0) {
            val uri = ImageUtils.uriForFile(context, file)
            viewModel.attachImage(uri, cleanupFile = file)
        } else {
            runCatching { file?.delete() }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val copyToClipboard: (String, String) -> Unit = { text, label ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("AI Oplosan", text))
        scope.launch { snackbarHostState.showSnackbar(label) }
    }

    val visibleDraft: ChatDraft? = draft?.takeIf { current ->
        currentSessionId != null &&
            current.sessionId == currentSessionId &&
            (current.finalMessageId == null || messages.none { it.id == current.finalMessageId })
    }
    val isGenerating = visibleDraft?.isGenerating == true
    val readyDiscussionParticipants = remember(settings.providers, settings.arenaModel, health) {
        DiscussionOrchestrator.readyParticipants(settings, health)
    }
    val currentSession = sessions.firstOrNull { it.id == currentSessionId }
    val discussionSessionActive =
        settings.routingMode == RoutingMode.DISKUSI &&
            currentSession?.sessionType == SessionType.DISKUSI
    val showDiscussionActions = discussionSessionActive &&
        !isGenerating &&
        messages.any { it.role == MessageRole.ASSISTANT && it.mode == RoutingMode.DISKUSI.name }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(312.dp),
                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                drawerContainerColor = OplosanSurface,
                drawerContentColor = OplosanTextPrimary
            ) {
                DrawerContent(
                    sessions = sessions,
                    currentSessionId = currentSessionId,
                    activeProviderCount = settings.providers.count { it.isEligible },
                    personas = settings.personas,
                    activePersonaId = settings.activePersonaId,
                    onSelectPersona = { id -> settingsViewModel.setActivePersona(id) },
                    onNewChat = {
                        viewModel.newConversation()
                        scope.launch { drawerState.close() }
                    },
                    onSelectSession = { id ->
                        val target = sessions.firstOrNull { it.id == id }
                        if (target?.sessionType == SessionType.DISKUSI) {
                            if (settings.routingMode != RoutingMode.DISKUSI) {
                                settingsViewModel.setRoutingMode(RoutingMode.DISKUSI)
                            }
                        } else if (settings.routingMode == RoutingMode.DISKUSI) {
                            settingsViewModel.setRoutingMode(RoutingMode.OPLOSAN)
                        }
                        viewModel.selectSession(id)
                        scope.launch { drawerState.close() }
                    },
                    onDeleteSession = { session -> sessionToDelete = session },
                    onOpenSettings = {
                        scope.launch { drawerState.close() }
                        onOpenSettings()
                    }
                )
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = OplosanBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                OplosanTopBar(
                    mode = settings.routingMode,
                    onModeChange = { mode -> settingsViewModel.setRoutingMode(mode) },
                    arenaModel = settings.arenaModel,
                    onArenaModelChange = { model -> settingsViewModel.setArenaModel(model) },
                    activeSlotCount = settings.providers.count { it.isEligible },
                    personas = settings.personas,
                    activePersonaId = settings.activePersonaId,
                    onPersonaChange = { id -> settingsViewModel.setActivePersona(id) },
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onOpenApiKeySettings = onOpenApiKeySettings,
                    discussionParticipants = readyDiscussionParticipants,
                    excludedParticipantIds = excludedParticipantIds,
                    discussionRounds = discussionRounds,
                    onToggleParticipant = viewModel::toggleDiscussionParticipant,
                    onDiscussionRoundsChange = viewModel::setDiscussionRounds
                )
            },
            bottomBar = {
                ChatInputBar(
                    input = input,
                    onInputChange = viewModel::setInput,
                    pendingAttachments = pendingAttachments,
                    attachingCount = attachingCount,
                    isGenerating = isGenerating,
                    focusRequester = focusRequester,
                    onPickGallery = {
                        runCatching {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }.onFailure {
                            scope.launch { snackbarHostState.showSnackbar("Galeri tidak tersedia di perangkat ini.") }
                        }
                    },
                    onTakePhoto = {
                        runCatching {
                            val file = ImageUtils.createCameraTempFile(context)
                            cameraTempPath = file.absolutePath
                            val uri = ImageUtils.uriForFile(context, file)
                            cameraLauncher.launch(uri)
                        }.onFailure {
                            cameraTempPath?.let { path -> runCatching { File(path).delete() } }
                            cameraTempPath = null
                            scope.launch { snackbarHostState.showSnackbar("Kamera tidak tersedia di perangkat ini.") }
                        }
                    },
                    onRemoveAttachment = viewModel::removePendingAttachment,
                    onSend = {
                        focusManager.clearFocus()
                        viewModel.sendMessage()
                    },
                    onStop = viewModel::stopGeneration
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            ChatBackgroundSurface(
                presetId = settings.chatBackgroundPreset,
                customImagePath = settings.chatBackgroundImagePath,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        !initialized -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = OplosanRed, strokeWidth = 2.5.dp)
                        }

                        messages.isEmpty() && visibleDraft == null -> EmptyState(
                            onSuggestionClick = { suggestion ->
                                viewModel.setInput(suggestion)
                                focusRequester.requestFocus()
                            }
                        )

                        else -> ChatMessageList(
                            sessionId = currentSessionId,
                            messages = messages,
                            draft = visibleDraft,
                            showDiscussionActions = showDiscussionActions,
                            onCopy = copyToClipboard,
                            onRetry = viewModel::retryLast,
                            onDismiss = viewModel::dismissError,
                            onContinueRound = viewModel::continueDiscussionRound,
                            onConclude = viewModel::makeDiscussionConclusion
                        )
                    }
                }
            }
        }
    }

    val pendingDelete = sessionToDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { sessionToDelete = null },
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
                    text = "Hapus percakapan?",
                    style = MaterialTheme.typography.titleLarge,
                    color = OplosanTextPrimary
                )
            },
            text = {
                Text(
                    text = "\"${pendingDelete.title}\" beserta semua pesannya akan dihapus permanen dari perangkat ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OplosanTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSession(pendingDelete.id)
                        sessionToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OplosanRed, contentColor = OplosanWhite),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Hapus", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionToDelete = null }) {
                    Text("Batal", color = OplosanTextSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun ChatMessageList(
    sessionId: String?,
    messages: List<MessageEntity>,
    draft: ChatDraft?,
    showDiscussionActions: Boolean,
    onCopy: (String, String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onContinueRound: () -> Unit,
    onConclude: () -> Unit
) {
    val listState = rememberLazyListState()
    val draftVisible = draft != null
    val itemCount = messages.size + if (draftVisible) 1 else 0 + if (showDiscussionActions) 1 else 0
    val lastMessage = messages.lastOrNull()

    LaunchedEffect(
        sessionId,
        itemCount,
        lastMessage?.id,
        lastMessage?.content?.length,
        draft?.streamId,
        draft?.phase,
        draft?.text?.length,
        draft?.attemptNumber,
        draft?.attemptLabel
    ) {
        if (itemCount > 0) {
            listState.scrollToItem(itemCount - 1)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(messages, key = { it.id }) { message ->
            MessageBubble(message = message, onCopy = onCopy)
        }
        if (draft != null) {
            item(key = "draft-${draft.streamId}") {
                DraftBubble(
                    draft = draft,
                    onCopy = onCopy,
                    onRetry = onRetry,
                    onDismiss = onDismiss
                )
            }
        }
        if (showDiscussionActions && draft == null) {
            item(key = "discussion-actions") {
                DiscussionQuickActions(
                    onContinueRound = onContinueRound,
                    onConclude = onConclude
                )
            }
        }
    }
}

@Composable
private fun DiscussionQuickActions(
    onContinueRound: () -> Unit,
    onConclude: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onContinueRound,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = OplosanBlue, contentColor = OplosanWhite),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Groups,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "Lanjut 1 Ronde",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        Button(
            onClick = onConclude,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = OplosanAmber,
                contentColor = androidx.compose.ui.graphics.Color(0xFF451A03)
            ),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "Buat Kesimpulan",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EmptyState(onSuggestionClick: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = OplosanSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, OplosanBorder),
            shadowElevation = 1.dp
        ) {
            Box(modifier = Modifier.padding(12.dp)) {
                BrandMark(size = 56.dp)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Apa yang bisa dibantu?",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = OplosanTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = "Tulis pesan atau lampirkan gambar. AI Oplosan memilih provider terbaik secara otomatis.",
            style = MaterialTheme.typography.bodyMedium,
            color = OplosanTextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FeatureChip(icon = Icons.Rounded.Bolt, label = "Streaming")
            FeatureChip(icon = Icons.AutoMirrored.Rounded.AltRoute, label = "Waterfall")
            FeatureChip(icon = Icons.Rounded.PhotoLibrary, label = "Gambar")
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = "SARAN PROMPT",
            style = MaterialTheme.typography.labelSmall,
            color = OplosanTextSecondary,
            letterSpacing = 0.8.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp)
        )
        Spacer(Modifier.height(8.dp))
        promptSuggestions().forEach { suggestion ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(OplosanSurface)
                    .border(1.dp, OplosanBorder, RoundedCornerShape(14.dp))
                    .clickable { onSuggestionClick(suggestion.text) }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(suggestion.containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = suggestion.icon,
                        contentDescription = null,
                        tint = suggestion.iconColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = suggestion.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OplosanTextPrimary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = OplosanTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun FeatureChip(icon: ImageVector, label: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(OplosanSlateSoft)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = OplosanBlue,
            modifier = Modifier.size(13.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = OplosanTextSecondary
        )
    }
}
