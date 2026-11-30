package baron.actions.menu

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.rememberCursorPositionProvider
import org.jetbrains.jewel.ui.component.MenuScope
import org.jetbrains.jewel.ui.component.PopupMenu

@Composable
fun ShortcutContextMenuArea(
    items: MenuScope.(close: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var opened by remember { mutableStateOf<Int?>(null) }
    var clicks by remember { mutableIntStateOf(0) }
    val rightClick = Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val press = awaitPointerEvent(PointerEventPass.Final)
                if (press.type == PointerEventType.Press && press.buttons.isSecondaryPressed) opened = ++clicks
            }
        }
    }
    Box(
        modifier.fillMaxSize()
            .then(rightClick)
    ) {
        content()
        opened?.let { click ->
            key(click) {
                val close = { if (opened == click) opened = null }
                PopupMenu(
                    onDismissRequest = { close(); true },
                    popupPositionProvider = rememberCursorPositionProvider()
                ) { items(close) }
            }
        }
    }
}
