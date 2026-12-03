package baron.actions.menu

import baron.language.Mnemonic
import baron.language.Strings

enum class MenuEntry {
    Invoice,
    Settings;

    fun title(strings: Strings): Mnemonic =
        when (this) {
            Invoice -> strings.invoiceMenu
            Settings -> strings.settingsMenu
        }
}
