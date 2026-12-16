package ai.bayurizki.oplosan.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.bayurizki.oplosan.BuildConfig
import ai.bayurizki.oplosan.data.SessionEntity
import ai.bayurizki.oplosan.data.SessionType
import ai.bayurizki.oplosan.ui.components.BrandMark
import ai.bayurizki.oplosan.ui.components.PillBadge
import ai.bayurizki.oplosan.ui.theme.OplosanBackground
import ai.bayurizki.oplosan.ui.theme.OplosanBlue
import ai.bayurizki.oplosan.ui.theme.OplosanBlueDark
import ai.bayurizki.oplosan.ui.theme.OplosanBlueSoft
import ai.bayurizki.oplosan.ui.theme.OplosanBorder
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
import ai.bayurizki.oplosan.util.formatRelativeTime

/**
 * History drawer shared by both dedicated screens. The two primary destinations switch between
 * the clean Chat AI screen and the Diskusi AI panel, and the history list only shows sessions
 * matching the active screen type.
 */
@Composable
fun DrawerContent(
    chatSessions: List<SessionEntity>,
    discussionSessions: List<SessionEntity>,
    currentScreen: String,
    currentSessionId: String?,
    activeProviderCount: Int,
    onNavigate: (String) -> Unit,
    onNewSession: () -> Unit,
    onSelectSession: (String) -> Unit,
    onDeleteSession: (SessionEntity) -> Unit,
    onOpenSettings: () -> Unit
) {
    val screen = SessionType.normalize(currentScreen)
    val historySessions = DrawerNavigation.sessionsFor(screen, chatSessions, discussionSessions)
    val isDiscussion = screen == SessionType.DISKUSI
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth()
            .background(OplosanSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandMark(size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "AI Oplosan",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = OplosanTextPrimary
                )
                Text(
                    text = "Multi-Provider Chat",
                    style = MaterialTheme.typography.bodySmall,
                    color = OplosanTextSecondary
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Primary navigation: Chat AI vs Diskusi AI dedicated screens.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DrawerNavigation.destinations().forEach { destination ->
                val selected = destination.sessionType == screen
                val count = if (destination.sessionType == SessionType.DISKUSI) {
                    discussionSessions.size
                } else {
                    chatSessions.size
                }
                DrawerNavRow(
                    destination = destination,
                    selected = selected,
                    count = count,
                    onClick = { onNavigate(destination.sessionType) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = onNewSession,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(42.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = OplosanRed, contentColor = OplosanWhite),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = DrawerNavigation.newSessionLabel(screen),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = OplosanTextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = DrawerNavigation.historyTitle(screen),
                style = MaterialTheme.typography.labelSmall,
                color = OplosanTextSecondary,
                letterSpacing = 0.8.sp,
                modifier = Modifier.weight(1f)
            )
            PillBadge(
                text = historySessions.size.toString(),
                containerColor = OplosanSlateSoft,
                contentColor = OplosanTextSecondary
            )
        }

        Spacer(Modifier.height(6.dp))

        if (historySessions.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(if (isDiscussion) OplosanBlueSoft else OplosanSlateSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDiscussion) Icons.Rounded.Groups else Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = null,
                        tint = if (isDiscussion) OplosanBlue else OplosanTextMuted,
                        modifier = Modifier.size(25.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (isDiscussion) "Belum ada riwayat diskusi" else "Belum ada riwayat chat",
                    style = MaterialTheme.typography.titleSmall,
                    color = OplosanTextPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isDiscussion) {
                        "Topik yang Anda mulai di panel Diskusi AI akan tersimpan otomatis di perangkat ini."
                    } else {
                        "Percakapan yang Anda mulai akan tersimpan otomatis di perangkat ini."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = OplosanTextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                items(historySessions, key = { it.id }) { session ->
                    SessionRow(
                        session = session,
                        selected = session.id == currentSessionId,
                        onSelect = { onSelectSession(session.id) },
                        onDelete = { onDeleteSession(session) }
                    )
                }
            }
        }

        HorizontalDivider(color = OplosanBorder, modifier = Modifier.padding(horizontal = 16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(OplosanBlueSoft.copy(alpha = 0.65f))
                .clickable(onClick = onOpenSettings)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(OplosanBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = OplosanWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pengaturan Provider",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = OplosanTextPrimary
                )
                Text(
                    text = "$activeProviderCount slot aktif · API Key, urutan & status",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = OplosanTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = OplosanTextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        Text(
            text = "AI Oplosan ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            fontSize = 10.5.sp,
            color = OplosanTextMuted,
            modifier = Modifier.padding(start = 20.dp, bottom = 8.dp)
        )
    }
}

@Composable
private fun DrawerNavRow(
    destination: DrawerDestination,
    selected: Boolean,
    count: Int,
    onClick: () -> Unit
) {
    val isDiscussion = destination.sessionType == SessionType.DISKUSI
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) OplosanRedSoft else OplosanBackground)
            .border(1.dp, if (selected) OplosanRedBorder else OplosanBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    when {
                        selected -> OplosanRed
                        isDiscussion -> OplosanBlueSoft
                        else -> OplosanSlateSoft
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isDiscussion) Icons.Rounded.Groups else Icons.AutoMirrored.Rounded.Chat,
                contentDescription = null,
                tint = when {
                    selected -> OplosanWhite
                    isDiscussion -> OplosanBlue
                    else -> OplosanTextSecondary
                },
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = destination.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) OplosanRedDark else OplosanTextPrimary,
                maxLines = 1
            )
            Text(
                text = destination.subtitle,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 10.5.sp,
                color = OplosanTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        PillBadge(
            text = count.toString(),
            containerColor = if (selected) OplosanRed.copy(alpha = 0.16f) else OplosanSlateSoft,
            contentColor = if (selected) OplosanRedDark else OplosanTextSecondary
        )
    }
}

@Composable
private fun SessionRow(
    session: SessionEntity,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val tint = if (selected) OplosanRed else OplosanTextSecondary
    val isDiscussion = session.sessionType == SessionType.DISKUSI
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) OplosanRedSoft else Color.Transparent)
            .clickable(onClick = onSelect)
            .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (selected) OplosanSurface else if (isDiscussion) OplosanBlueSoft else OplosanSlateSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isDiscussion) Icons.Rounded.Groups else Icons.AutoMirrored.Rounded.Chat,
                contentDescription = null,
                tint = if (isDiscussion && !selected) OplosanBlue else tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = session.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = OplosanTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isDiscussion) {
                    PillBadge(
                        text = SessionType.DISKUSI,
                        containerColor = OplosanBlueSoft,
                        contentColor = OplosanBlueDark
                    )
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    text = formatRelativeTime(session.updatedAt),
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = OplosanTextSecondary,
                    maxLines = 1
                )
            }
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Hapus sesi ${session.title}",
                tint = if (selected) OplosanRed else OplosanTextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
