package baron.actions

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.KeyEvent as ComposeKeyEvent

object Shortcuts {
    val SAVE_KEYS = setOf("Ctrl", "K")
    val COPY_KEYS = setOf("Ctrl", "C")
    val DUPLICATE_KEYS = setOf("Ctrl", "D")
    val FIND_USAGES_KEYS = setOf("Alt", "F7")
    val PRICE_STATISTICS_KEYS = setOf("Alt", "F8")
    val GO_TO_REFERENCE_KEYS = setOf("Ctrl", "B")
    val CONTEXT_ACTIONS_KEYS = setOf("Alt", "Enter")

    fun isPlainKeyDown(event: ComposeKeyEvent) =
        event.type == KeyEventType.KeyDown && !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed

    fun isSave(event: ComposeKeyEvent) =
        event.type == KeyEventType.KeyDown && event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed &&
            event.key == Key.K

    fun isFind(event: ComposeKeyEvent) =
        event.type == KeyEventType.KeyDown && event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed &&
            event.key == Key.F

    fun isRecentFiles(event: ComposeKeyEvent) =
        event.type == KeyEventType.KeyDown && event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed &&
            event.key == Key.E

    fun isCopy(event: ComposeKeyEvent) =
        event.type == KeyEventType.KeyDown && event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed &&
            event.key == Key.C

    fun isSelectAll(event: ComposeKeyEvent) =
        event.type == KeyEventType.KeyDown && event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed &&
            event.key == Key.A

    fun isDuplicate(event: ComposeKeyEvent) =
        event.type == KeyEventType.KeyDown && event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed &&
            event.key == Key.D

    fun isFindUsages(event: ComposeKeyEvent) =
        event.type == KeyEventType.KeyDown && !event.isCtrlPressed && event.isAltPressed && !event.isShiftPressed &&
            event.key == Key.F7

    fun isPriceStatistics(event: ComposeKeyEvent) =
        event.type == KeyEventType.KeyDown && !event.isCtrlPressed && event.isAltPressed && !event.isShiftPressed &&
            event.key == Key.F8

    fun isGoToReference(event: ComposeKeyEvent) =
        event.type == KeyEventType.KeyDown && event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed &&
            event.key == Key.B

    fun isContextActions(event: ComposeKeyEvent) =
        event.type == KeyEventType.KeyDown && !event.isCtrlPressed && event.isAltPressed && !event.isShiftPressed &&
            (event.key == Key.Enter || event.key == Key.NumPadEnter)
}
