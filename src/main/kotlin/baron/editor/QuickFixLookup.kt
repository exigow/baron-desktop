package baron.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.TextFieldValue
import baron.completion.Completion.Companion.LOOKUP_ROWS
import baron.completion.lookup.LookupSelection
import baron.warnings.QuickFix

class QuickFixLookup : LookupSelection(LOOKUP_ROWS) {
    private var opened by mutableStateOf<TextFieldValue?>(null)
    private var fixes by mutableStateOf<List<QuickFix>>(emptyList())

    fun open(value: TextFieldValue, fixes: List<QuickFix>) {
        opened = value.takeIf { fixes.isNotEmpty() }
        this.fixes = fixes
        reset()
    }

    fun close() {
        opened = null
    }

    fun shown(value: TextFieldValue) =
        fixes.takeIf { opened?.text == value.text && opened?.selection == value.selection }
            .orEmpty()

    fun onKey(event: KeyEvent, value: TextFieldValue, onPick: (QuickFix) -> Unit): Boolean {
        val offered = shown(value)
        if (offered.isEmpty() || event.type != KeyEventType.KeyDown) return false
        return when (event.key) {
            Key.Escape -> {
                close()
                true
            }

            Key.Enter, Key.NumPadEnter -> {
                onPick(offered[selected.coerceIn(0, offered.lastIndex)])
                true
            }

            else -> navigate(event.key, offered.size)
        }
    }
}
