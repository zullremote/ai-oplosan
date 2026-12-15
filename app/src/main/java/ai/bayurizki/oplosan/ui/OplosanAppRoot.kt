package ai.bayurizki.oplosan.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import ai.bayurizki.oplosan.ui.screens.ChatScreen
import ai.bayurizki.oplosan.ui.screens.SettingsScreen

/** Two-screen app shell: chat (with history drawer) and full-screen provider settings. */
@Composable
fun OplosanAppRoot() {
    var showSettings by rememberSaveable { mutableStateOf(false) }
    if (showSettings) {
        SettingsScreen(onBack = { showSettings = false })
    } else {
        ChatScreen(onOpenSettings = { showSettings = true })
    }
}
