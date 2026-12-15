package ai.bayurizki.oplosan.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val OplosanColorScheme = lightColorScheme(
    primary = OplosanRed,
    onPrimary = OplosanWhite,
    primaryContainer = OplosanRedSoft,
    onPrimaryContainer = OplosanRedDark,
    secondary = OplosanBlue,
    onSecondary = OplosanWhite,
    secondaryContainer = OplosanBlueSoft,
    onSecondaryContainer = OplosanBlueDark,
    tertiary = OplosanAmber,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = OplosanAmberSoft,
    onTertiaryContainer = OplosanAmberText,
    background = OplosanBackground,
    onBackground = OplosanTextPrimary,
    surface = OplosanWhite,
    onSurface = OplosanTextPrimary,
    surfaceVariant = OplosanSlateSoft,
    onSurfaceVariant = OplosanTextSecondary,
    surfaceContainer = OplosanWhite,
    surfaceContainerHigh = OplosanWhite,
    surfaceContainerHighest = OplosanSlateSoft,
    outline = OplosanBorderStrong,
    outlineVariant = OplosanBorder,
    error = OplosanRedDark,
    onError = OplosanWhite,
    errorContainer = OplosanRedSoft,
    onErrorContainer = OplosanRedDark,
    scrim = Color(0xFF0F172A)
)

private val OplosanShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun OplosanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OplosanColorScheme,
        typography = OplosanTypography,
        shapes = OplosanShapes,
        content = content
    )
}
