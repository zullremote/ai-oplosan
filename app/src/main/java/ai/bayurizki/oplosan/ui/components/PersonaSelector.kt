package ai.bayurizki.oplosan.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.bayurizki.oplosan.data.Persona
import ai.bayurizki.oplosan.data.PersonaDefaults
import ai.bayurizki.oplosan.ui.theme.OplosanAmberSoft
import ai.bayurizki.oplosan.ui.theme.OplosanAmberText
import ai.bayurizki.oplosan.ui.theme.OplosanBlue
import ai.bayurizki.oplosan.ui.theme.OplosanBorder
import ai.bayurizki.oplosan.ui.theme.OplosanRed
import ai.bayurizki.oplosan.ui.theme.OplosanRedBorder
import ai.bayurizki.oplosan.ui.theme.OplosanRedDark
import ai.bayurizki.oplosan.ui.theme.OplosanRedSoft
import ai.bayurizki.oplosan.ui.theme.OplosanSlateSoft
import ai.bayurizki.oplosan.ui.theme.OplosanTextPrimary
import ai.bayurizki.oplosan.ui.theme.OplosanTextSecondary

/**
 * Compact persona picker used in the chat toolbar and navigation drawer. The active persona is
 * highlighted in red when it is not Default (Netral); the dropdown lists built-in and custom ones.
 */
@Composable
fun PersonaSelector(
    personas: List<Persona>,
    activePersonaId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Karakter"
) {
    val active = personas.firstOrNull { it.id == activePersonaId }
        ?: personas.firstOrNull { it.id == PersonaDefaults.DEFAULT_ID }
        ?: PersonaDefaults.defaultPersona()
    val isDefault = active.id == PersonaDefaults.DEFAULT_ID
    var expanded by remember { mutableStateOf(false) }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Rounded.RecordVoiceOver,
            contentDescription = null,
            tint = OplosanBlue,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = OplosanTextSecondary,
            maxLines = 1
        )
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isDefault) OplosanSlateSoft else OplosanRedSoft)
                    .border(
                        1.dp,
                        if (isDefault) OplosanBorder else OplosanRedBorder,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { expanded = true }
                    .padding(start = 9.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = active.name,
                    style = MaterialTheme.typography.labelMedium,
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
                    modifier = Modifier.size(18.dp)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.width(304.dp)
            ) {
                personas.forEach { persona ->
                    DropdownMenuItem(
                        text = {
                            Column {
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
                                    if (!persona.builtIn) {
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "KUSTOM",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            color = OplosanAmberText,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(OplosanAmberSoft)
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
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
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}
