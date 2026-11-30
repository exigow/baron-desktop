package baron.editor.tabs

import androidx.compose.foundation.background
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
import androidx.compose.ui.input.pointer.pointerInput
import baron.language.Strings.Companion.LocalStrings
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.Icon
import org.jetbrains.jewel.ui.component.IconButton
import org.jetbrains.jewel.ui.component.PopupMenu
import org.jetbrains.jewel.ui.component.Text
import org.jetbrains.jewel.ui.component.separator
import org.jetbrains.jewel.ui.theme.treeStyle

@Composable
fun HiddenTabsButton(
    left: List<Any>,
    right: List<Any>,
    title: (Any) -> String,
    onActivate: (Any) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val swallowClicks = Modifier.pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
    Box(
        modifier.background(JewelTheme.globalColors.panelBackground)
            .then(swallowClicks), contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = { open = !open },
            enabled = left.isNotEmpty() || right.isNotEmpty(),
            focusable = false,
            interactionSource = interaction
        ) {
            Icon(JewelTheme.treeStyle.icons.chevronExpanded, LocalStrings.current.message("tabs.hidden"))
        }
        if (open) {
            PopupMenu(
                onDismissRequest = {
                    if (!hovered) open = false
                    true
                },
                horizontalAlignment = Alignment.End
            ) {
                fun item(tab: Any) =
                    selectableItem(
                        selected = false,
                        onClick = { open = false; onActivate(tab) }) { Text(title(tab)) }
                left.forEach(::item)
                if (left.isNotEmpty() && right.isNotEmpty()) separator()
                right.forEach(::item)
            }
        }
    }
}
