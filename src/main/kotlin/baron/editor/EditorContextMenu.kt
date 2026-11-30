package baron.editor

import androidx.compose.foundation.ContextMenuItem
import androidx.compose.foundation.ContextMenuRepresentation
import androidx.compose.foundation.ContextMenuState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.rememberCursorPositionProvider
import baron.actions.menu.ShortcutMenuItem
import org.jetbrains.jewel.ui.component.ContextMenuDivider
import org.jetbrains.jewel.ui.component.ContextMenuItemOption
import org.jetbrains.jewel.ui.component.ContextMenuItemOptionAction.SelectAllMenuItemOptionAction
import org.jetbrains.jewel.ui.component.PopupMenu
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.separator

class EditorContextMenu : ContextMenuRepresentation {
    var open: Boolean by mutableStateOf(false)
        private set

    @Composable
    override fun Representation(state: ContextMenuState, items: () -> List<ContextMenuItem>) {
        val status = state.status as? ContextMenuState.Status.Open ?: return
        val shown = remember(status) { visible(items()) }
        val close = { state.status = ContextMenuState.Status.Closed }
        if (shown.isEmpty()) return close()
        DisposableEffect(Unit) {
            open = true
            onDispose { open = false }
        }
        PopupMenu(
            onDismissRequest = { close(); true },
            popupPositionProvider = rememberCursorPositionProvider()
        ) {
            shown.forEach { item ->
                val onClick = { close(); item.onClick() }
                when (item) {
                    is ContextMenuDivider -> separator()
                    is ShortcutMenuItem -> selectableItem(
                        false, item.icon, item.keybinding, onClick = onClick, enabled = item.enabled
                    ) {
                        Text(
                            item.label
                        )
                    }

                    is ContextMenuItemOption ->
                        selectableItemWithActionType(false, item.icon, item.actionType, onClick, item.enabled) {
                            Text(
                                item.label
                            )
                        }

                    else -> selectableItem(false, onClick = onClick) { Text(item.label) }
                }
            }
        }
    }

    private fun visible(items: List<ContextMenuItem>): List<ContextMenuItem> {
        val (top, rest) = items.filterNot {
            it is ContextMenuItemOption && it.actionType == SelectAllMenuItemOptionAction
        }
            .partition { it is ShortcutMenuItem && it.top }
        val kept = top + ContextMenuDivider + rest
        return kept.filterIndexed { index, item ->
            item !is ContextMenuDivider || index in 1 until kept.lastIndex && kept[index - 1] !is ContextMenuDivider
        }
    }
}
