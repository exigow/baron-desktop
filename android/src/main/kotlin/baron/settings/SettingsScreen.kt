package baron.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import baron.AppModel
import baron.AppVersion
import baron.language.Language
import baron.language.Strings.Companion.LocalStrings
import baron.navigation.Screen
import baron.themes.ThemeChoice
import baron.ui.Prompt
import baron.ui.ScreenBar

@Composable
fun SettingsScreen(model: AppModel, onReset: () -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val navigation = model.navigation
    val settings = model.settings
    var resetting by remember { mutableStateOf(false) }

    @Composable
    fun Section(title: String) {
        Text(
            title,
            Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleSmall
        )
    }

    @Composable
    fun Choice(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
        Row(
            Modifier.fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 4.dp)
                .testTag(tag),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected, onClick)
            Text(label)
        }
    }

    @Composable
    fun Link(label: String, tag: String, onClick: () -> Unit) {
        ListItem(
            modifier = Modifier.clickable(onClick = onClick)
                .testTag(tag)
        ) { Text(label) }
    }
    Box(modifier.fillMaxSize()) {
        Scaffold(topBar = { ScreenBar(strings.settingsMenu.text, onBack = { navigation.back() }) }) { padding ->
            Column(
                Modifier.padding(padding)
                    .verticalScroll(rememberScrollState())
                    .testTag("settings")
            ) {
                Link(strings.message("api.key.set"), "settings.apiKey") { navigation.open(Screen.ApiKey) }
                Link(strings.message("settings.default.set"), "settings.defaults") {
                    navigation.open(Screen.DefaultValues)
                }
                Link(strings.message("settings.warnings.set"), "settings.warnings") { navigation.open(Screen.Warnings) }
                HorizontalDivider()
                Section(strings.message("settings.theme"))
                for (theme in ThemeChoice.entries) {
                    val selected = settings.preferences.theme == theme
                    Choice(strings.message(theme.label), selected, "settings.theme.${theme.name}") {
                        settings.prefer { it.copy(theme = theme) }
                    }
                }
                Section(strings.message("settings.language"))
                for (language in Language.entries) {
                    Choice(language.label, settings.language == language, "settings.language.${language.name}") {
                        settings.prefer { it.copy(language = language) }
                    }
                }
                HorizontalDivider(Modifier.padding(top = 8.dp))
                Link(strings.message("settings.reset"), "settings.reset") { resetting = true }
                Text(
                    AppVersion.VALUE,
                    Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        if (resetting) {
            Prompt(
                strings.message("settings.reset.title"),
                strings.message("phone.settings.reset.prompt"),
                strings.message("button.delete"),
                !model.sync.running,
                onConfirm = {
                    resetting = false
                    onReset()
                },
                onCancel = { resetting = false }
            )
        }
    }
}
