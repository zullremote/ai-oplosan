package ai.bayurizki.oplosan.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Menu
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
import ai.bayurizki.oplosan.data.Persona
import ai.bayurizki.oplosan.data.RoutingMode
import ai.bayurizki.oplosan.ui.theme.OplosanAmber
import ai.bayurizki.oplosan.ui.theme.OplosanAmberSoft
import ai.bayurizki.oplosan.ui.theme.OplosanAmberText
import ai.bayurizki.oplosan.ui.theme.OplosanBlue
import ai.bayurizki.oplosan.ui.theme.OplosanBlueBorder
import ai.bayurizki.oplosan.ui.theme.OplosanBlueDark
import ai.bayurizki.oplosan.ui.theme.OplosanBlueSoft
import ai.bayurizki.oplosan.ui.theme.OplosanBorder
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
                Spacer(Modifier.width(4.dp))
                ModeSegmentedControl(mode = mode, onModeChange = onModeChange)
            }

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
            } else {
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
