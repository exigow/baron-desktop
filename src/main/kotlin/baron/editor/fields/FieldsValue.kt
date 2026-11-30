package baron.editor.fields

import androidx.compose.runtime.MutableState
import androidx.compose.ui.text.input.TextFieldValue
import baron.editor.undo.UndoHistory
import kotlin.reflect.KProperty

class FieldsValue(
    private val text: () -> String,
    private val onChange: (String) -> Unit,
    private val tab: MutableState<TextFieldValue>,
    private val history: UndoHistory,
    private val readOnly: Boolean = false,
    private val repaired: (TextFieldValue) -> TextFieldValue = { it }
) {
    operator fun getValue(thisRef: Any?, property: KProperty<*>) =
        current()

    operator fun setValue(thisRef: Any?, property: KProperty<*>, value: TextFieldValue) {
        if (readOnly && value.text != text()) return
        rollback(value)
    }

    fun rollback(value: TextFieldValue) {
        val kept = repaired(value)
        history.record(current(), kept)
        write(kept)
    }

    fun restore(value: TextFieldValue) {
        if (readOnly && value.text != text()) return
        write(value)
    }

    private fun current(): TextFieldValue {
        val text = text()
        return if (tab.value.text == text) tab.value else tab.value.copy(text = text)
    }

    private fun write(value: TextFieldValue) {
        tab.value = value
        onChange(value.text)
    }
}
