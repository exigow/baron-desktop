package baron.actions.menu

import androidx.compose.foundation.ContextMenuItem
import org.jetbrains.jewel.ui.icon.IconKey

class ShortcutMenuItem(
    val icon: IconKey?,
    val keybinding: Set<String>?,
    label: String,
    onClick: () -> Unit,
    val top: Boolean = false,
    enabled: Boolean = true
) : ContextMenuItem(label, enabled, onClick)
