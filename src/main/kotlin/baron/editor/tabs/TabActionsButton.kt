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
import androidx.compose.ui.platform.testTag
import baron.language.Strings.Companion.LocalStrings
import baron.ui.BaronIcons
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.Icon
import org.jetbrains.jewel.ui.component.IconButton
import org.jetbrains.jewel.ui.component.PopupMenu
import org.jetbrains.jewel.ui.component.Text

@Composable
fun TabActionsButton(
    onCloseAll: () -> Unit,
    onCloseOthers: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "tabs"
) {
    val strings = LocalStrings.current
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
            modifier = Modifier.testTag("$tag.actions"),
            focusable = false,
            interactionSource = interaction
        ) {
            Icon(BaronIcons.More, strings.message("tree.options.title"))
        }
        if (open) {
            PopupMenu(
                onDismissRequest = {
                    if (!hovered) open = false
                    true
                },
                horizontalAlignment = Alignment.End
            ) {
                selectableItem(selected = false, onClick = { open = false; onCloseAll() }) {
                    Text(strings.message("tabs.close.all"), Modifier.testTag("$tag.closeAll"))
                }
                selectableItem(selected = false, onClick = { open = false; onCloseOthers() }) {
                    Text(strings.message("tabs.close.others"), Modifier.testTag("$tag.closeOthers"))
                }
            }
        }
    }
}
