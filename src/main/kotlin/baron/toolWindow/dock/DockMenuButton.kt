package baron.toolWindow.dock

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.jewel.ui.component.MenuScope
import org.jetbrains.jewel.ui.component.PopupMenu
import org.jetbrains.jewel.ui.icon.IconKey

@Composable
fun DockMenuButton(
    icon: IconKey,
    label: String,
    modifier: Modifier = Modifier,
    items: MenuScope.(close: () -> Unit) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(modifier) {
        DockAction(icon, label, { open = !open }, interaction = interaction)
        if (open) {
            PopupMenu(
                onDismissRequest = {
                    if (!hovered) open = false
                    true
                },
                horizontalAlignment = Alignment.End
            ) {
                items { open = false }
            }
        }
    }
}
