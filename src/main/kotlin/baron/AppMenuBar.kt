package baron

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import baron.actions.Shortcuts.SAVE_KEYS
import baron.actions.menu.MainMenu
import baron.actions.menu.MenuBarItem
import baron.actions.menu.MenuEntry
import baron.actions.menu.SubmenuTitle
import baron.language.Language
import baron.language.Strings.Companion.LocalStrings
import baron.settings.Settings
import baron.settings.Settings.Companion.UI_SCALES
import baron.sync.Sync
import baron.themes.ThemeChoice
import baron.ui.BaronIcons
import baron.updates.Updates
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.separator

@Composable
fun AppMenuBar(
    sync: Sync,
    settings: Settings,
    updates: Updates,
    menu: MainMenu,
    canSaveAll: Boolean,
    onSaveAll: () -> Unit,
    onNewInvoice: (proforma: Boolean) -> Unit,
    onCreateCollectiveInvoice: () -> Unit,
    onSetApiKey: () -> Unit,
    onSetWarnings: () -> Unit,
    onSetInvoiceEditor: () -> Unit,
    onResetLayout: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    Row(
        modifier.fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        MenuBarItem(MenuEntry.Invoice, menu) { close ->
            selectableItem(
                selected = false,
                iconKey = BaronIcons.Send,
                keybinding = SAVE_KEYS,
                enabled = canSaveAll,
                onClick = { close(); onSaveAll() }
            ) { Text(strings.message("send.action"), Modifier.testTag("menu.send")) }
            selectableItem(selected = false, enabled = !sync.running, onClick = { close(); sync.syncNow() }) {
                Text(strings.message("sync.now"), Modifier.testTag("menu.syncNow"))
            }
            separator()
            selectableItem(selected = false, onClick = { close(); onNewInvoice(false) }) {
                Text(strings.message("invoices.new"), Modifier.testTag("menu.newInvoice"))
            }
            selectableItem(selected = false, onClick = { close(); onNewInvoice(true) }) {
                Text(strings.message("invoices.new.proforma"), Modifier.testTag("menu.newProforma"))
            }
            separator()
            selectableItem(selected = false, onClick = { close(); onCreateCollectiveInvoice() }) {
                Text(strings.message("collective.invoice.create"), Modifier.testTag("menu.collectiveInvoice"))
            }
        }
        MenuBarItem(MenuEntry.Settings, menu) { close ->
            selectableItem(
                selected = false,
                iconKey = BaronIcons.Settings,
                onClick = { close(); onSetInvoiceEditor() }
            ) { Text(strings.message("settings.editor.set"), Modifier.testTag("menu.invoiceEditor")) }
            submenu(submenu = {
                UI_SCALES.forEach { percent ->
                    selectableItem(
                        selected = false,
                        iconKey = BaronIcons.Checked.takeIf { percent == settings.uiScale },
                        onClick = { close(); settings.prefer { it.copy(uiScale = percent) } }
                    ) { Text("$percent%", Modifier.testTag("menu.scale.$percent")) }
                }
            }) { SubmenuTitle(strings.message("settings.scale"), Modifier.testTag("menu.scale")) }
            submenu(submenu = {
                ThemeChoice.entries.forEach { choice ->
                    selectableItem(
                        selected = false,
                        iconKey = BaronIcons.Checked.takeIf { choice == settings.preferences.theme },
                        onClick = { close(); settings.prefer { it.copy(theme = choice) } }
                    ) { Text(strings.message(choice.label), Modifier.testTag("menu.theme.${choice.name}")) }
                }
            }) { SubmenuTitle(strings.message("settings.theme"), Modifier.testTag("menu.theme")) }
            submenu(submenu = {
                Language.entries.forEach { language ->
                    selectableItem(
                        selected = false,
                        iconKey = BaronIcons.Checked.takeIf { language == settings.language },
                        onClick = { close(); settings.prefer { it.copy(language = language) } }
                    ) { Text(language.label, Modifier.testTag("menu.language.${language.name}")) }
                }
            }) { SubmenuTitle(strings.message("settings.language"), Modifier.testTag("menu.language")) }
            selectableItem(selected = false, onClick = { close(); onSetWarnings() }) {
                Text(strings.message("settings.warnings.set"))
            }
            selectableItem(selected = false, onClick = { close(); onResetLayout() }) {
                Text(strings.message("settings.layout.reset"))
            }
            selectableItem(
                selected = false,
                enabled = !updates.checking,
                onClick = { close(); updates.check(manual = true) }
            ) { Text(strings.message("update.check"), Modifier.testTag("menu.checkForUpdates")) }
            separator()
            selectableItem(selected = false, onClick = { close(); onSetApiKey() }) {
                Text(strings.message("api.key.set"), Modifier.testTag("menu.setApiKey"))
            }
            selectableItem(selected = false, enabled = !sync.running, onClick = { close(); onReset() }) {
                Text(strings.message("settings.reset"))
            }
        }
    }
}
