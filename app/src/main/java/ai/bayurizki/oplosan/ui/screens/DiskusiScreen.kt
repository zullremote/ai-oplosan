package ai.bayurizki.oplosan.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.bayurizki.oplosan.data.DiscussionParticipant
import ai.bayurizki.oplosan.data.DiscussionSettingsState
import ai.bayurizki.oplosan.data.DiscussionStyle
import ai.bayurizki.oplosan.data.MessageEntity
import ai.bayurizki.oplosan.data.MessageRole
import ai.bayurizki.oplosan.data.Persona
import ai.bayurizki.oplosan.data.RoutingMode
import ai.bayurizki.oplosan.data.SessionEntity
import ai.bayurizki.oplosan.data.SessionType
import ai.bayurizki.oplosan.network.DiscussionOrchestrator
import ai.bayurizki.oplosan.ui.ChatDraft
import ai.bayurizki.oplosan.ui.ChatViewModel
import ai.bayurizki.oplosan.ui.SettingsViewModel
import ai.bayurizki.oplosan.ui.components.ChatBackgroundSurface
import ai.bayurizki.oplosan.ui.components.ChatScrollState
import ai.bayurizki.oplosan.ui.components.DiscussionDraftBubble
import ai.bayurizki.oplosan.ui.components.DiscussionMessageBubble
import ai.bayurizki.oplosan.ui.components.MessageBubble
import ai.bayurizki.oplosan.ui.components.NewRepliesBadge
import ai.bayurizki.oplosan.ui.components.PersonaSelector
import ai.bayurizki.oplosan.ui.components.SystemNoticeBubble
import ai.bayurizki.oplosan.ui.components.rememberIsAtBottom
import ai.bayurizki.oplosan.ui.theme.DiscussionParticipantStyle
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

/**
 * Dedicated Diskusi AI panel. The area under the TopBar is intentionally super clean: style,
 * rounds, persona and participants live inside the "Pengaturan Diskusi" bottom sheet opened from
 * the gear icon, while the dynamic subtitle summarizes the active settings.
 */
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
    val discussionSettings by viewModel.discussionSettings.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    var sessionToDelete by remember { mutableStateOf<SessionEntity?>(null) }
    var showDiscussionSettings by rememberSaveable { mutableStateOf(false) }
    var ownMessageScrollSignal by remember { mutableIntStateOf(0) }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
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
    val readyParticipants = remember(settings.providers, settings.arenaModel, health) {
        DiscussionOrchestrator.readyParticipants(settings, health)
    }
    val activeParticipants = remember(readyParticipants, discussionSettings.excludedParticipantIds) {
        readyParticipants.filter { discussionSettings.isSelected(it.slot.id) }
    }
    val summary = discussionSettings.summary(activeParticipants.size)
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
                    summary = summary,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onSettingsClick = { showDiscussionSettings = true },
                    onNewDiscussion = { viewModel.newConversation(SessionType.DISKUSI) }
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
                        ownMessageScrollSignal += 1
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
                            ownMessageScrollSignal = ownMessageScrollSignal,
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

    if (showDiscussionSettings) {
        DiscussionSettingsSheet(
            state = discussionSettings,
            participants = readyParticipants,
            personas = settings.personas,
            activePersonaId = settings.activePersonaId,
            onDismiss = { showDiscussionSettings = false },
            onStyleChange = viewModel::setDiscussionStyle,
            onRoundsChange = viewModel::setDiscussionRounds,
            onPersonaChange = { id -> settingsViewModel.setActivePersona(id) },
            onToggleParticipant = viewModel::toggleDiscussionParticipant
        )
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
    summary: String,
    onMenuClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onNewDiscussion: () -> Unit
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
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        color = OplosanTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledIconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.size(38.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = OplosanSlateSoft,
                        contentColor = OplosanTextPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Pengaturan Diskusi",
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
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
            HorizontalDivider(color = OplosanBorder)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiscussionSettingsSheet(
    state: DiscussionSettingsState,
    participants: List<DiscussionParticipant>,
    personas: List<Persona>,
    activePersonaId: String,
    onDismiss: () -> Unit,
    onStyleChange: (DiscussionStyle) -> Unit,
    onRoundsChange: (Int) -> Unit,
    onPersonaChange: (String) -> Unit,
    onToggleParticipant: (String) -> Unit
) {
    val activeParticipants = participants.filter { state.isSelected(it.slot.id) }
    val roleMap = if (state.style == DiscussionStyle.TONGKRONGAN) {
        DiscussionOrchestrator.tongkronganRoles(activeParticipants)
    } else {
        emptyMap()
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = OplosanSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(OplosanRedSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = OplosanRed,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pengaturan Diskusi",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = OplosanTextPrimary
                    )
                    Text(
                        text = "Atur gaya, putaran, karakter, dan peserta panel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OplosanTextSecondary
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            SettingsSectionLabel("Gaya Diskusi")
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiscussionStyle.entries.forEach { style ->
                    val selected = state.style == style
                    val description = when (style) {
                        DiscussionStyle.TONGKRONGAN -> "Santai ala grup WhatsApp"
                        DiscussionStyle.PANEL_SERIUS -> "Diskusi kritis terstruktur"
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) OplosanRedSoft else OplosanBackground)
                            .border(
                                1.dp,
                                if (selected) OplosanRedBorder else OplosanBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onStyleChange(style) }
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) OplosanRedDark else OplosanTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Gaya dipilih",
                                    tint = OplosanRed,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp,
                            color = OplosanTextSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            SettingsSectionLabel("Putaran per Prompt")
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DiscussionSettingsState.ROUND_OPTIONS.forEach { option ->
                    val selected = state.rounds == option
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) OplosanBlueSoft else OplosanBackground)
                            .border(
                                1.dp,
                                if (selected) OplosanBlueBorder else OplosanBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onRoundsChange(option) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$option Ronde",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) OplosanBlueDark else OplosanTextSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            SettingsSectionLabel("Karakter / Persona")
            Spacer(Modifier.height(6.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = OplosanBackground,
                border = BorderStroke(1.dp, OplosanBorder)
            ) {
                PersonaSelector(
                    personas = personas,
                    activePersonaId = activePersonaId,
                    onSelect = onPersonaChange,
                    label = "Karakter aktif",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }

            Spacer(Modifier.height(14.dp))
            SettingsSectionLabel("Peserta Diskusi (${activeParticipants.size}/${participants.size} Aktif)")
            Spacer(Modifier.height(6.dp))
            if (participants.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(OplosanAmberSoft)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Belum ada peserta berstatus Siap. Uji koneksi provider di Pengaturan.",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        color = OplosanAmberText
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    participants.forEach { participant ->
                        val selected = state.isSelected(participant.slot.id)
                        val role = roleMap[participant.slot.id]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) OplosanBackground else OplosanSlateSoft.copy(alpha = 0.45f))
                                .border(
                                    1.dp,
                                    if (selected) OplosanBlueBorder else OplosanBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onToggleParticipant(participant.slot.id) }
                                .padding(start = 4.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = selected,
                                onCheckedChange = { onToggleParticipant(participant.slot.id) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = OplosanRed,
                                    uncheckedColor = OplosanTextMuted,
                                    checkmarkColor = OplosanWhite
                                )
                            )
                            Spacer(Modifier.width(2.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = participant.slot.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) OplosanTextPrimary else OplosanTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = participant.model,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    color = if (selected) OplosanTextSecondary else OplosanTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (state.style == DiscussionStyle.TONGKRONGAN) {
                                    Spacer(Modifier.height(2.dp))
                                    if (selected && role != null) {
                                        val roleColor = DiscussionParticipantStyle.colorFor(participant.slot.id)
                                        Text(
                                            text = "${role.label} — ${role.description}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 10.5.sp,
                                            lineHeight = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = roleColor,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Text(
                                            text = "Tidak ikut diskusi",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 10.5.sp,
                                            color = OplosanTextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = OplosanRed, contentColor = OplosanWhite)
            ) {
                Text("Selesai", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = OplosanTextSecondary,
        letterSpacing = 0.6.sp
    )
}

@Composable
private fun DiskusiMessageList(
    sessionId: String?,
    messages: List<MessageEntity>,
    draft: ChatDraft?,
    ownMessageScrollSignal: Int,
    showDiscussionActions: Boolean,
    onCopy: (String, String) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onContinueRound: () -> Unit,
    onConclude: () -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val isAtBottom by rememberIsAtBottom(listState)
    val draftVisible = draft != null
    val itemCount = messages.size + if (draftVisible) 1 else 0 + if (showDiscussionActions) 1 else 0
    val lastMessage = messages.lastOrNull()
    val replyCount = messages.count { it.role != MessageRole.USER }
    var scrollState by remember(sessionId) { mutableStateOf(ChatScrollState()) }
    var knownReplyCount by remember(sessionId) { mutableIntStateOf(-1) }
    var pendingOwnScroll by remember(sessionId) { mutableStateOf(false) }

    LaunchedEffect(sessionId, ownMessageScrollSignal) {
        if (ownMessageScrollSignal > 0) {
            pendingOwnScroll = true
            scrollState = scrollState.onOwnMessageSent()
        }
    }

    // Never move the viewport while the reader is above the latest message; badge handles updates.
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
        if (itemCount <= 0) return@LaunchedEffect
        if (pendingOwnScroll) {
            pendingOwnScroll = false
            scrollState = scrollState.onOwnMessageSent()
            listState.animateScrollToItem(itemCount - 1)
            return@LaunchedEffect
        }
        if (isAtBottom || scrollState.isAtBottom) {
            listState.scrollToItem(itemCount - 1)
        }
    }

    LaunchedEffect(isAtBottom) {
        scrollState = scrollState.withAtBottom(isAtBottom)
    }

    LaunchedEffect(sessionId, replyCount) {
        if (knownReplyCount == -1) {
            knownReplyCount = replyCount
        } else if (replyCount > knownReplyCount) {
            val delta = replyCount - knownReplyCount
            knownReplyCount = replyCount
            val atBottom = isAtBottom || scrollState.isAtBottom
            scrollState = scrollState.onNewReplies(delta, atBottom)
        } else if (replyCount < knownReplyCount) {
            knownReplyCount = replyCount
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                when (message.role) {
                    MessageRole.USER -> MessageBubble(message = message, onCopy = onCopy)
                    MessageRole.SYSTEM -> SystemNoticeBubble(text = message.content)
                    else -> DiscussionMessageBubble(message = message, onCopy = onCopy)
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
        NewRepliesBadge(
            count = scrollState.unreadNewMessages,
            onClick = {
                scope.launch {
                    if (itemCount > 0) listState.animateScrollToItem(itemCount - 1)
                    scrollState = scrollState.onJumpToBottom()
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
        )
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
            text = "Tulis topik di bawah. Atur gaya, putaran, karakter, dan peserta lewat ikon roda gigi di pojok kanan atas.",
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
