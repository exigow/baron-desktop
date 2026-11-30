package baron.completion

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.awt.awtEventOrNull
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import baron.completion.lookup.LookupElement
import baron.completion.lookup.LookupSelection
import baron.text.CellText.cellAround
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.event.KeyEvent.KEY_TYPED

class Completion : LookupSelection(LOOKUP_ROWS) {
    var cell by mutableStateOf<Int?>(null)
        private set
    var explicit by mutableStateOf(false)
        private set
    private var computed by mutableStateOf<Offered?>(null)

    fun open(cellStart: Int, explicit: Boolean) {
        cell = cellStart
        this.explicit = explicit
        reset()
    }

    fun close() {
        cell = null
    }

    fun isLive(value: TextFieldValue) =
        cell == cellAround(value.text, value.selection.end).start && value.selection.collapsed

    fun shown(value: TextFieldValue) =
        computed?.takeIf { isLive(value) && it.cell == cell }

    suspend fun compute(
        value: TextFieldValue,
        matches: (text: String, caret: Int, explicit: Boolean) -> List<LookupElement>
    ) {
        if (!isLive(value)) return
        val text = value.text
        val caret = value.selection.end
        val at = cellAround(text, caret).start
        val explicit = explicit
        val found = withContext(Dispatchers.Default) { matches(text, caret, explicit) }
        computed = Offered(at, text.substring(at, caret), found)
    }

    fun onKey(
        event: KeyEvent,
        value: TextFieldValue,
        completable: Boolean,
        matches: (text: String, caret: Int, explicit: Boolean) -> List<LookupElement>,
        onChange: (TextFieldValue) -> Unit,
        complete: (element: LookupElement, wholeCell: Boolean) -> Unit
    ): Boolean =
        when {
            event.awtEventOrNull?.let { e -> e.id == KEY_TYPED && e.isControlDown && e.keyChar == ' ' } == true -> true
            event.type != KeyEventType.KeyDown || event.isAltPressed || event.isMetaPressed || event.isShiftPressed ->
                false

            event.isCtrlPressed -> {
                val space = event.key == Key.Spacebar
                if (space && completable) {
                    onChange(value.copy(selection = TextRange(value.selection.end)))
                    open(cellAround(value.text, value.selection.end).start, explicit = true)
                }
                space
            }

            else -> onLookupKey(event, value, matches, complete)
        }

    private fun onLookupKey(
        event: KeyEvent,
        value: TextFieldValue,
        matches: (text: String, caret: Int, explicit: Boolean) -> List<LookupElement>,
        complete: (element: LookupElement, wholeCell: Boolean) -> Unit
    ): Boolean {
        val at = cellAround(value.text, value.selection.end).start
        val visible = shown(value)
        val pending = isLive(value) && visible?.typed != value.text.substring(at, value.selection.end)
        val suggestions = visible?.suggestions.orEmpty()
        if (pending && event.key == Key.Escape && suggestions.isEmpty()) close()
        val accepting = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.Tab
        val current = if (pending && accepting) matches(value.text, value.selection.end, explicit) else suggestions
        if (current.isEmpty()) return false
        val picked = current[selected.coerceIn(0, current.lastIndex)]
        return when (event.key) {
            Key.Escape -> {
                close()
                true
            }

            Key.Enter, Key.NumPadEnter -> {
                complete(picked, false)
                true
            }

            Key.Tab -> {
                complete(picked, true)
                true
            }

            else -> navigate(event.key, current.size)
        }
    }

    companion object {
        const val LOOKUP_ROWS = 11
    }
}
