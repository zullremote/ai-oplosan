package ai.bayurizki.oplosan.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.bayurizki.oplosan.data.ArenaModels
import ai.bayurizki.oplosan.data.DiscussionParticipant
import ai.bayurizki.oplosan.data.Persona
import ai.bayurizki.oplosan.data.RoutingMode
import ai.bayurizki.oplosan.network.DiscussionOrchestrator
import ai.bayurizki.oplosan.ui.theme.OplosanAmber
import ai.bayurizki.oplosan.ui.theme.OplosanAmberSoft
import ai.bayurizki.oplosan.ui.theme.OplosanAmberText
import ai.bayurizki.oplosan.ui.theme.OplosanBlue
import ai.bayurizki.oplosan.ui.theme.OplosanBlueBorder
import ai.bayurizki.oplosan.ui.theme.OplosanBlueDark
import ai.bayurizki.oplosan.ui.theme.OplosanBlueSoft
import ai.bayurizki.oplosan.ui.theme.OplosanBorder
import ai.bayurizki.oplosan.ui.theme.OplosanSlateSoft
import ai.bayurizki.oplosan.ui.theme.OplosanTextMuted
import ai.bayurizki.oplosan.ui.theme.OplosanTextPrimary
import ai.bayurizki.oplosan.ui.theme.OplosanTextSecondary
import ai.bayurizki.oplosan.ui.theme.OplosanSurface
import ai.bayurizki.oplosan.ui.theme.OplosanWhite

/**
 * Custom toolbar: menu, brand, routing-mode segmented control, a routing context row (Auto Hemat
 * info or Arena Pro model picker) and an always-visible persona picker row.
 */
@Composable
fun OplosanTopBar(
    mode: RoutingMode,
    onModeChange: (RoutingMode) -> Unit,
    arenaModel: String,
    onArenaModelChange: (String) -> Unit,
    activeSlotCount: Int,
    personas: List<Persona>,
    activePersonaId: String,
    onPersonaChange: (String) -> Unit,
    onMenuClick: () -> Unit,
    onOpenApiKeySettings: () -> Unit,
    discussionParticipants: List<DiscussionParticipant> = emptyList(),
    excludedParticipantIds: Set<String> = emptySet(),
    discussionRounds: Int = DiscussionOrchestrator.DEFAULT_ROUNDS,
    onToggleParticipant: (String) -> Unit = {},
    onDiscussionRoundsChange: (Int) -> Unit = {}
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
                BrandMark(size = 30.dp)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Oplosan",
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = OplosanTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Waterfall Router",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        color = OplosanTextSecondary,
                        maxLines = 1
                    )
                }
            }

            ModeSegmentedControl(
                mode = mode,
                onModeChange = onModeChange,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
            )

            if (mode == RoutingMode.OPLOSAN) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(OplosanAmberSoft)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.AltRoute,
                        contentDescription = null,
                        tint = OplosanAmberText,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Auto hemat: coba provider gratis lebih dulu, beralih otomatis saat gagal.",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        color = OplosanAmberText,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    if (activeSlotCount == 0) {
                        PillBadge(
                            text = "Belum ada key",
                            containerColor = OplosanAmber.copy(alpha = 0.28f),
                            contentColor = OplosanAmberText,
                            trailingIcon = Icons.Rounded.ChevronRight,
                            onClick = onOpenApiKeySettings
                        )
                    } else {
                        PillBadge(
                            text = "$activeSlotCount aktif",
                            containerColor = OplosanAmber.copy(alpha = 0.28f),
                            contentColor = OplosanAmberText
                        )
                    }
                }
            } else if (mode == RoutingMode.ARENA_PRO) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = OplosanBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Model Arena",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OplosanTextSecondary
                    )
                    Spacer(Modifier.width(8.dp))
                    ArenaModelDropdown(selectedId = arenaModel, onSelect = onArenaModelChange)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "Pool 3 API Key",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.5.sp,
                        color = OplosanTextMuted,
                        maxLines = 1
                    )
                }
            } else {
                DiscussionParticipantBar(
                    participants = discussionParticipants,
                    excludedIds = excludedParticipantIds,
                    rounds = discussionRounds,
                    onToggleParticipant = onToggleParticipant,
                    onRoundsChange = onDiscussionRoundsChange,
                    onOpenApiKeySettings = onOpenApiKeySettings
                )
            }

            PersonaSelector(
                personas = personas,
                activePersonaId = activePersonaId,
                onSelect = onPersonaChange,
                label = "Karakter",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
            )
            HorizontalDivider(color = OplosanBorder)
        }
    }
}

@Composable
private fun DiscussionParticipantBar(
    participants: List<DiscussionParticipant>,
    excludedIds: Set<String>,
    rounds: Int,
    onToggleParticipant: (String) -> Unit,
    onRoundsChange: (Int) -> Unit,
    onOpenApiKeySettings: () -> Unit
) {
    val selectedCount = participants.count { it.slot.id !in excludedIds }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Groups,
                contentDescription = null,
                tint = OplosanAmber,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Peserta Diskusi",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = OplosanTextSecondary
            )
            Spacer(Modifier.width(6.dp))
            PillBadge(
                text = "$selectedCount/${participants.size}",
                containerColor = OplosanAmberSoft,
                contentColor = OplosanAmberText
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "Putaran",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 10.5.sp,
                color = OplosanTextMuted
            )
            Spacer(Modifier.width(5.dp))
            DiscussionRoundsDropdown(rounds = rounds, onSelect = onRoundsChange)
        }
        Spacer(Modifier.height(6.dp))
        if (participants.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(OplosanAmberSoft)
                    .clickable(onClick = onOpenApiKeySettings)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Belum ada peserta berstatus Siap. Uji koneksi provider di Pengaturan.",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    color = OplosanAmberText,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = OplosanAmberText,
                    modifier = Modifier.size(15.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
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
                            .padding(start = 6.dp, end = 9.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (selected) "Peserta aktif" else "Peserta nonaktif",
                            tint = if (selected) OplosanBlue else OplosanTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Column {
                            Text(
                                text = participant.slot.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) OplosanTextPrimary else OplosanTextSecondary,
                                maxLines = 1
                            )
                            Text(
                                text = participant.model,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                lineHeight = 12.sp,
                                color = if (selected) OplosanBlueDark else OplosanTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscussionRoundsDropdown(rounds: Int, onSelect: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(OplosanBlueSoft)
                .border(1.dp, OplosanBlueBorder, RoundedCornerShape(9.dp))
                .clickable { expanded = true }
                .padding(start = 8.dp, end = 3.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$rounds Ronde",
                style = MaterialTheme.typography.labelMedium,
                fontSize = 11.sp,
                color = OplosanBlueDark,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = "Pilih jumlah putaran diskusi",
                tint = OplosanBlueDark,
                modifier = Modifier.size(17.dp)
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
private fun ArenaModelDropdown(selectedId: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val selected = ArenaModels.find(selectedId)
    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(OplosanBlueSoft)
                .border(1.dp, OplosanBlueBorder, RoundedCornerShape(10.dp))
                .clickable { expanded = true }
                .padding(start = 9.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selected.name,
                style = MaterialTheme.typography.labelMedium,
                color = OplosanBlueDark,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = "Pilih model Arena Pro",
                tint = OplosanBlueDark,
                modifier = Modifier.size(18.dp)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(300.dp)
        ) {
            ArenaModels.ALL.forEach { model ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = model.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = OplosanTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = model.id,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = OplosanBlueDark
                            )
                            Text(
                                text = model.description,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = OplosanTextSecondary
                            )
                        }
                    },
                    onClick = {
                        onSelect(model.id)
                        expanded = false
                    },
                    trailingIcon = {
                        if (model.id == selectedId) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Dipilih",
                                tint = OplosanBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}
