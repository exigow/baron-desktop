package baron.themes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class ThemeChoice(
    val label: String,
    val dark: Boolean
) {
    Dark("settings.theme.dark", dark = true),
    Light("settings.theme.light", dark = false);

    companion object {
        var currentTheme by mutableStateOf(ThemeChoice.Dark)
    }
}
