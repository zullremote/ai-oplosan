package ai.bayurizki.oplosan.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.bayurizki.oplosan.data.DiscussionParticipant
import ai.bayurizki.oplosan.data.MessageEntity
import ai.bayurizki.oplosan.data.MessageRole
import ai.bayurizki.oplosan.data.Persona
import ai.bayurizki.oplosan.data.PersonaDefaults
import ai.bayurizki.oplosan.data.RoutingMode
import ai.bayurizki.oplosan.data.SessionEntity
import ai.bayurizki.oplosan.data.SessionType
import ai.bayurizki.oplosan.network.DiscussionOrchestrator
import ai.bayurizki.oplosan.ui.ChatDraft
import ai.bayurizki.oplosan.ui.ChatViewModel
import ai.bayurizki.oplosan.ui.SettingsViewModel
import ai.bayurizki.oplosan.ui.components.ChatBackgroundSurface
import ai.bayurizki.oplosan.ui.components.DiscussionDraftBubble
import ai.bayurizki.oplosan.ui.components.DiscussionMessageBubble
import ai.bayurizki.oplosan.ui.components.MessageBubble
import ai.bayurizki.oplosan.ui.theme.OplosanAmber
import ai.bayurizki.oplosan.ui.theme.OplosanAmberSoft
import ai.bayurizki.oplosan.ui.theme.OplosanAmberText
import ai.bayurizki.oplosan.ui.theme.OplosanBackground
import ai.bayurizki.oplosan.ui.theme.OplosanBlue
import ai.bayurizki.oplosan.ui.theme.OplosanBlueBorder
import ai.bayurizki.oplosan.ui.theme.OplosanBlueDark
import ai.bayurizki.oplosan.ui.theme.OplosanBlueSoft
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
import kotlinx.coroutines.launch

/** Dedicated Diskusi AI panel: multi-agent group discussion with compact participant header. */
@Composable
fun DiskusiScreen(
    onOpenSettings: () -> Unit,
    onOpenApiKeySettings: () -> Unit,
    viewModel: ChatViewModel = viewModel()
) {
    val settingsViewModel: SettingsViewModel = viewModel()
    val context = LocalContext.current

    val chatSessions by viewModel.chatSessions.collectAsStateWithLifecycle()
    val discussionSessions by viewModel.discussionSessions.collectAsStateWithLifecycle()
    val currentSessionId by viewModel.currentSessionId.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val input by viewModel.input.collectAsStateWithLifecycle()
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

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    var sessionToDelete by remember { mutableStateOf<SessionEntity?>(null) }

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
    val readyParticipants = remember(settings.providers, settings.arenaModel, health) {
        DiscussionOrchestrator.readyParticipants(settings, health)
    }
    val showDiscussionActions = !isGenerating &&
        messages.any { it.role == MessageRole.ASSISTANT && it.mode == RoutingMode.DISKUSI.name }
    val typingStatus = visibleDraft
        ?.takeIf { it.discussion && it.isGenerating }
        ?.let { "Nungguin si ${it.attemptLabel ?: "peserta"} berpendapat..." }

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
                    chatSessions = chatSessions,
                    discussionSessions = discussionSessions,
                    currentScreen = SessionType.DISKUSI,
                    currentSessionId = currentSessionId,
                    activeProviderCount = settings.providers.count { it.isEligible },
                    onNavigate = { type ->
                        viewModel.switchSessionType(type)
                        scope.launch { drawerState.close() }
                    },
                    onNewSession = {
                        viewModel.newConversation(SessionType.DISKUSI)
                        scope.launch { drawerState.close() }
                    },
                    onSelectSession = { id ->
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
                DiskusiTopBar(
                    participants = readyParticipants,
                    excludedIds = excludedParticipantIds,
                    rounds = discussionRounds,
                    personas = settings.personas,
                    activePersonaId = settings.activePersonaId,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onNewDiscussion = { viewModel.newConversation(SessionType.DISKUSI) },
                    onToggleParticipant = viewModel::toggleDiscussionParticipant,
                    onRoundsChange = viewModel::setDiscussionRounds,
                    onPersonaChange = { id -> settingsViewModel.setActivePersona(id) },
                    onOpenApiKeySettings = onOpenApiKeySettings
                )
            },
            bottomBar = {
                DiskusiInputBar(
                    input = input,
                    onInputChange = viewModel::setInput,
                    isGenerating = isGenerating,
                    typingStatus = typingStatus,
                    focusRequester = focusRequester,
                    onSend = {
                        focusManager.clearFocus()
                        viewModel.sendDiscussionMessage()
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
                        !initialized -> Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = OplosanRed, strokeWidth = 2.5.dp)
                        }

                        messages.isEmpty() && visibleDraft == null -> DiskusiEmptyState()

                        else -> DiskusiMessageList(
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
                    text = "Hapus diskusi?",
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
private fun DiskusiTopBar(
    participants: List<DiscussionParticipant>,
    excludedIds: Set<String>,
    rounds: Int,
    personas: List<Persona>,
    activePersonaId: String,
    onMenuClick: () -> Unit,
    onNewDiscussion: () -> Unit,
    onToggleParticipant: (String) -> Unit,
    onRoundsChange: (Int) -> Unit,
    onPersonaChange: (String) -> Unit,
    onOpenApiKeySettings: () -> Unit
) {
    Surface(color = OplosanSurface) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(start = 2.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onMenuClick, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Buka menu riwayat",
                        tint = OplosanTextPrimary,
                        modifier = Modifier.size(23.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(OplosanBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = OplosanWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Diskusi AI",
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = OplosanTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Panel Multi-Agent",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        color = OplosanTextSecondary,
                        maxLines = 1
                    )
                }
                FilledIconButton(
                    onClick = onNewDiscussion,
                    modifier = Modifier.size(38.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = OplosanRed,
                        contentColor = OplosanWhite
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Diskusi baru",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            val selectedCount = participants.count { it.slot.id !in excludedIds }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = null,
                    tint = OplosanAmber,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Peserta Diskusi ($selectedCount/${participants.size})",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = OplosanTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(4.dp))
                DiscussionRoundsPill(rounds = rounds, onSelect = onRoundsChange)
                Spacer(Modifier.width(5.dp))
                CompactPersonaPicker(
                    personas = personas,
                    activePersonaId = activePersonaId,
                    onSelect = onPersonaChange
                )
            }

            if (participants.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(OplosanAmberSoft)
                        .clickable(onClick = onOpenApiKeySettings)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Belum ada peserta berstatus Siap. Uji koneksi provider di Pengaturan.",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        color = OplosanAmberText,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    participants.forEach { participant ->
                        val selected = participant.slot.id !in excludedIds
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) OplosanBlueSoft else OplosanSlateSoft)
                                .border(
                                    1.dp,
                                    if (selected) OplosanBlueBorder else OplosanBorder,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onToggleParticipant(participant.slot.id) }
                                .padding(start = 5.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = if (selected) "Peserta aktif" else "Peserta nonaktif",
                                tint = if (selected) OplosanBlue else OplosanTextMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = participant.slot.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) OplosanTextPrimary else OplosanTextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = OplosanBorder)
        }
    }
}

@Composable
private fun DiscussionRoundsPill(rounds: Int, onSelect: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(OplosanBlueSoft)
                .border(1.dp, OplosanBlueBorder, RoundedCornerShape(9.dp))
                .clickable { expanded = true }
                .padding(start = 7.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Putaran $rounds Ronde",
                style = MaterialTheme.typography.labelMedium,
                fontSize = 9.5.sp,
                color = OplosanBlueDark,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = "Putaran (1, 2, 3 Ronde)",
                tint = OplosanBlueDark,
                modifier = Modifier.size(16.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DiscussionOrchestrator.ROUND_OPTIONS.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "$option Ronde",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OplosanTextPrimary,
                            fontWeight = if (option == rounds) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                    trailingIcon = {
                        if (option == rounds) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Dipilih",
                                tint = OplosanBlue,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun CompactPersonaPicker(
    personas: List<Persona>,
    activePersonaId: String,
    onSelect: (String) -> Unit
) {
    val active = personas.firstOrNull { it.id == activePersonaId }
        ?: personas.firstOrNull { it.id == PersonaDefaults.DEFAULT_ID }
        ?: PersonaDefaults.defaultPersona()
    val isDefault = active.id == PersonaDefaults.DEFAULT_ID
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.widthIn(max = 116.dp)) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(if (isDefault) OplosanSlateSoft else OplosanRedSoft)
                .border(
                    1.dp,
                    if (isDefault) OplosanBorder else OplosanRedBorder,
                    RoundedCornerShape(9.dp)
                )
                .clickable { expanded = true }
                .padding(start = 6.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.RecordVoiceOver,
                contentDescription = null,
                tint = OplosanBlue,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = active.name,
                style = MaterialTheme.typography.labelMedium,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDefault) OplosanTextPrimary else OplosanRedDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = "Pilih karakter aktif",
                tint = if (isDefault) OplosanTextSecondary else OplosanRedDark,
                modifier = Modifier.size(15.dp)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(280.dp)
        ) {
            personas.forEach { persona ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = persona.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = OplosanTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = persona.description.ifBlank { "Tanpa deskripsi." },
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = OplosanTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    onClick = {
                        onSelect(persona.id)
                        expanded = false
                    },
                    trailingIcon = {
                        if (persona.id == active.id) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Karakter aktif",
                                tint = OplosanRed,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DiskusiMessageList(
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
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(messages, key = { it.id }) { message ->
            if (message.role == MessageRole.USER) {
                MessageBubble(message = message, onCopy = onCopy)
            } else {
                DiscussionMessageBubble(message = message, onCopy = onCopy)
            }
        }
        if (draft != null) {
            item(key = "draft-${draft.streamId}") {
                DiscussionDraftBubble(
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
private fun DiskusiEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(OplosanBlueSoft)
                .border(1.dp, OplosanBlueBorder, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Groups,
                contentDescription = null,
                tint = OplosanBlue,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Mulai Diskusi AI",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = OplosanTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Tulis topik di bawah. Setiap peserta yang dicentang akan bergiliran menanggapi secara kritis dan objektif.",
            style = MaterialTheme.typography.bodyMedium,
            color = OplosanTextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DiskusiInputBar(
    input: String,
    onInputChange: (String) -> Unit,
    isGenerating: Boolean,
    typingStatus: String?,
    focusRequester: FocusRequester,
    onSend: () -> Unit,
    onStop: () -> Unit
) {
    Surface(color = OplosanSurface, shadowElevation = 10.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            HorizontalDivider(color = OplosanBorder)
            if (typingStatus != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = OplosanRed,
                        strokeWidth = 1.8.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = typingStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = OplosanTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider(color = OplosanBorder.copy(alpha = 0.7f))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    color = OplosanBackground,
                    border = BorderStroke(1.dp, OplosanBorderStrong)
                ) {
                    BasicTextField(
                        value = input,
                        onValueChange = onInputChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        textStyle = TextStyle(
                            color = OplosanTextPrimary,
                            fontSize = 15.sp,
                            lineHeight = 21.sp
                        ),
                        cursorBrush = SolidColor(OplosanRed),
                        maxLines = 5,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (input.isEmpty()) {
                                    Text(
                                        text = "Tulis topik diskusi...",
                                        color = OplosanTextMuted,
                                        fontSize = 15.sp,
                                        lineHeight = 21.sp
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                }
                Spacer(Modifier.width(7.dp))
                if (isGenerating) {
                    FilledIconButton(
                        onClick = onStop,
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = OplosanRed,
                            contentColor = OplosanWhite
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop Generate",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    val canSend = input.isNotBlank()
                    FilledIconButton(
                        onClick = onSend,
                        enabled = canSend,
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = OplosanRed,
                            contentColor = OplosanWhite,
                            disabledContainerColor = OplosanBorder,
                            disabledContentColor = OplosanTextMuted
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Kirim topik diskusi",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
