package ai.bayurizki.oplosan.ui

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ai.bayurizki.oplosan.data.SessionType
import ai.bayurizki.oplosan.data.ThemeMode
import ai.bayurizki.oplosan.ui.screens.ChatScreen
import ai.bayurizki.oplosan.ui.screens.DiskusiScreen
import ai.bayurizki.oplosan.ui.screens.SettingsScreen
import ai.bayurizki.oplosan.ui.screens.SettingsTab
import ai.bayurizki.oplosan.ui.theme.OplosanTheme

/** App shell: dedicated Chat AI / Diskusi AI screens (shared history drawer) + settings. */
@Composable
fun OplosanAppRoot() {
    val settingsViewModel: SettingsViewModel = viewModel()
    val chatViewModel: ChatViewModel = viewModel()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val currentSessionType by chatViewModel.currentSessionType.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    LaunchedEffect(darkTheme) {
        (context as? ComponentActivity)?.enableEdgeToEdge(
            statusBarStyle = if (darkTheme) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            },
            navigationBarStyle = if (darkTheme) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            }
        )
    }

    OplosanTheme(darkTheme = darkTheme) {
        var showSettings by rememberSaveable { mutableStateOf(false) }
        var settingsTabName by rememberSaveable { mutableStateOf(SettingsTab.GENERAL.name) }

        val openSettings: (SettingsTab) -> Unit = { tab ->
            settingsTabName = tab.name
            showSettings = true
        }

        if (showSettings) {
            SettingsScreen(
                initialTab = SettingsTab.entries.firstOrNull { it.name == settingsTabName } ?: SettingsTab.GENERAL,
                onBack = { showSettings = false }
            )
        } else if (currentSessionType == SessionType.DISKUSI) {
            DiskusiScreen(
                viewModel = chatViewModel,
                onOpenSettings = { openSettings(SettingsTab.GENERAL) },
                onOpenApiKeySettings = { openSettings(SettingsTab.API_KEYS) }
            )
        } else {
            ChatScreen(
                viewModel = chatViewModel,
                onOpenSettings = { openSettings(SettingsTab.GENERAL) },
                onOpenApiKeySettings = { openSettings(SettingsTab.API_KEYS) }
            )
        }
    }
}
