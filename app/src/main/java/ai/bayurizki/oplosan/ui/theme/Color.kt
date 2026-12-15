package ai.bayurizki.oplosan.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// Fixed brand colors shared by both themes.
// Red: #D32F2F (filled accents) and #EF4444 (dark-theme primary accent).
// Blue: #1565C0 (filled accents) and #3B82F6 (dark-theme secondary accent).
// Amber: #F59E0B / #FACC15. On-accent text stays white.
// ---------------------------------------------------------------------------
val OplosanRed = Color(0xFFD32F2F)
val OplosanRedAccent = Color(0xFFEF4444)
val OplosanBlue = Color(0xFF1565C0)
val OplosanBlueAccent = Color(0xFF3B82F6)
val OplosanAmber = Color(0xFFF59E0B)
val OplosanAmberBright = Color(0xFFFACC15)
val OplosanWhite = Color(0xFFFFFFFF)
val OplosanWhiteSoft = Color(0xFFF8FAFC)
val OplosanCodeBackground = Color(0xFF0B1220)
val OplosanCodeHeader = Color(0xFF1E293B)
val OplosanCodeText = Color(0xFFE2E8F0)

/** Theme-dependent semantic colors. */
@Immutable
data class OplosanPalette(
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val border: Color,
    val borderStrong: Color,
    val redSoft: Color,
    val redBorder: Color,
    val redOnSoft: Color,
    val blueSoft: Color,
    val blueBorder: Color,
    val blueOnSoft: Color,
    val amberSoft: Color,
    val amberBorder: Color,
    val amberOnSoft: Color
)

val LightOplosanPalette = OplosanPalette(
    background = Color(0xFFF8FAFC),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFF1F5F9),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF64748B),
    textMuted = Color(0xFF94A3B8),
    border = Color(0xFFE2E8F0),
    borderStrong = Color(0xFFCBD5E1),
    redSoft = Color(0xFFFDECEC),
    redBorder = Color(0xFFF6C9C9),
    redOnSoft = Color(0xFFB71C1C),
    blueSoft = Color(0xFFE8F1FC),
    blueBorder = Color(0xFFC6DDF8),
    blueOnSoft = Color(0xFF0D47A1),
    amberSoft = Color(0xFFFEF3C7),
    amberBorder = Color(0xFFF8D98B),
    amberOnSoft = Color(0xFF92400E)
)

val DarkOplosanPalette = OplosanPalette(
    background = Color(0xFF0F172A),
    surface = Color(0xFF1E293B),
    surfaceAlt = Color(0xFF263449),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFCBD5E1),
    textMuted = Color(0xFF94A3B8),
    border = Color(0xFF334155),
    borderStrong = Color(0xFF475569),
    redSoft = Color(0xFF3B1D24),
    redBorder = Color(0xFF7F1D1D),
    redOnSoft = Color(0xFFFCA5A5),
    blueSoft = Color(0xFF172B4D),
    blueBorder = Color(0xFF1E40AF),
    blueOnSoft = Color(0xFF93C5FD),
    amberSoft = Color(0xFF3A2A12),
    amberBorder = Color(0xFF78531A),
    amberOnSoft = Color(0xFFFCD34D)
)

val LocalOplosanPalette = staticCompositionLocalOf { LightOplosanPalette }

// ---------------------------------------------------------------------------
// Composable semantic tokens. The names are stable across the codebase; their
// values switch automatically between the light and dark palettes.
// ---------------------------------------------------------------------------
val OplosanBackground: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.background

val OplosanSurface: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.surface

val OplosanSlateSoft: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.surfaceAlt

val OplosanTextPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.textPrimary

val OplosanTextSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.textSecondary

val OplosanTextMuted: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.textMuted

val OplosanBorder: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.border

val OplosanBorderStrong: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.borderStrong

val OplosanRedSoft: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.redSoft

val OplosanRedBorder: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.redBorder

val OplosanRedDark: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.redOnSoft

val OplosanBlueSoft: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.blueSoft

val OplosanBlueBorder: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.blueBorder

val OplosanBlueDark: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.blueOnSoft

val OplosanAmberSoft: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.amberSoft

val OplosanAmberBorder: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.amberBorder

val OplosanAmberText: Color
    @Composable @ReadOnlyComposable get() = LocalOplosanPalette.current.amberOnSoft
