package ai.bayurizki.oplosan.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.bayurizki.oplosan.data.ProviderGroup
import ai.bayurizki.oplosan.data.RoutingMode
import ai.bayurizki.oplosan.ui.theme.OplosanAmber
import ai.bayurizki.oplosan.ui.theme.OplosanAmberSoft
import ai.bayurizki.oplosan.ui.theme.OplosanAmberText
import ai.bayurizki.oplosan.ui.theme.OplosanBlue
import ai.bayurizki.oplosan.ui.theme.OplosanBlueDark
import ai.bayurizki.oplosan.ui.theme.OplosanBlueSoft
import ai.bayurizki.oplosan.ui.theme.OplosanRed
import ai.bayurizki.oplosan.ui.theme.OplosanRedDark
import ai.bayurizki.oplosan.ui.theme.OplosanRedSoft
import ai.bayurizki.oplosan.ui.theme.OplosanSlateSoft
import ai.bayurizki.oplosan.ui.theme.OplosanTextSecondary
import ai.bayurizki.oplosan.ui.theme.OplosanWhite

/** Geometric "AO" monogram used across the app chrome. Mirrors the launcher icon. */
@Composable
fun BrandMark(size: Dp, modifier: Modifier = Modifier) {
    val fontSize = with(LocalDensity.current) { (size * 0.37f).toSp() }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(OplosanRed),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "AO",
            color = OplosanWhite,
            maxLines = 1,
            style = TextStyle(
                fontSize = fontSize,
                lineHeight = fontSize,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.5).sp
            )
        )
    }
}

@Composable
fun PillBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    maxLines: Int = 1,
    trailingIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(100.dp))
            .background(containerColor)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(
                horizontal = if (onClick != null) 9.dp else 8.dp,
                vertical = if (onClick != null) 5.dp else 3.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
        if (trailingIcon != null) {
            Spacer(Modifier.width(3.dp))
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun ModeSegmentedControl(
    mode: RoutingMode,
    onModeChange: (RoutingMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(OplosanSlateSoft)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ModeSegment(
            label = "Oplosan",
            icon = Icons.AutoMirrored.Rounded.AltRoute,
            selected = mode == RoutingMode.OPLOSAN,
            activeColor = OplosanRed,
            onClick = { onModeChange(RoutingMode.OPLOSAN) },
            modifier = Modifier.weight(1f)
        )
        ModeSegment(
            label = "Arena Pro",
            icon = Icons.Rounded.WorkspacePremium,
            selected = mode == RoutingMode.ARENA_PRO,
            activeColor = OplosanBlue,
            onClick = { onModeChange(RoutingMode.ARENA_PRO) },
            modifier = Modifier.weight(1f)
        )
        ModeSegment(
            label = "Diskusi AI",
            icon = Icons.Rounded.Groups,
            selected = mode == RoutingMode.DISKUSI,
            activeColor = OplosanAmber,
            selectedContentColor = Color(0xFF451A03),
            onClick = { onModeChange(RoutingMode.DISKUSI) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ModeSegment(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedContentColor: Color = OplosanWhite
) {
    val contentColor = if (selected) selectedContentColor else OplosanTextSecondary
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) activeColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            color = contentColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun GroupTag(group: ProviderGroup, modifier: Modifier = Modifier) {
    val (label, container, content) = when (group) {
        ProviderGroup.FREE -> Triple("GRATIS", OplosanBlueSoft, OplosanBlueDark)
        ProviderGroup.ARENA -> Triple("ARENA", OplosanRedSoft, OplosanRedDark)
        ProviderGroup.CUSTOM -> Triple("CUSTOM", OplosanAmberSoft, OplosanAmberText)
    }
    Text(
        text = label,
        color = content,
        style = MaterialTheme.typography.labelSmall,
        fontSize = 9.5.sp,
        letterSpacing = 0.5.sp,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(container)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}
