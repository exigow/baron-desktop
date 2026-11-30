package baron.editor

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
import baron.editor.EditorText.nextWordEnd
import baron.editor.EditorText.previousWordStart

object EditingKeys {
    fun editingKey(
        event: KeyEvent,
        value: TextFieldValue,
        steps: SelectionSteps,
        cellAt: (String, Int) -> TextRange,
        joinCells: (TextFieldValue, Boolean) -> TextFieldValue?
    ): TextFieldValue? {
        val ctrlOnly = event.type == KeyEventType.KeyDown && event.isCtrlPressed && !event.isAltPressed &&
            !event.isMetaPressed
        if (!ctrlOnly) return null
        val text = value.text
        val selection = value.selection
        return when (event.key) {
            Key.W -> if (event.isShiftPressed) steps.shrink(value) else steps.extend(value)
            Key.DirectionLeft, Key.DirectionRight -> {
                val to = if (event.key == Key.DirectionLeft) previousWordStart(text, selection.end)
                else nextWordEnd(text, selection.end)
                value.copy(selection = if (event.isShiftPressed) TextRange(selection.start, to) else TextRange(to))
            }

            Key.Backspace, Key.Delete -> if (event.isShiftPressed) null
            else deleteWord(value, event.key == Key.Backspace, cellAt, joinCells)

            else -> null
        }
    }

    fun skipSeparator(value: TextFieldValue, backward: Boolean): TextFieldValue? {
        val text = value.text
        val at = if (backward) value.selection.end - 1 else value.selection.end
        if (at !in text.indices || text[at] != '\t' && text[at] != '\n') return null
        return value.copy(selection = TextRange(if (backward) at else at + 1))
    }

    fun withSeparators(
        before: String,
        after: TextFieldValue,
        structural: (Int) -> Boolean,
        intact: (String) -> Boolean
    ): TextFieldValue {
        val text = after.text
        if (!intact(before) || intact(text)) return after
        val prefix = before.commonPrefixWith(text).length
        val suffix = before.drop(prefix)
            .commonSuffixWith(text.drop(prefix)).length
        val separators = (prefix until before.length - suffix).filter(structural)
            .map { before[it] }
            .filter { it == '\t' || it == '\n' }
            .joinToString("")
        val at = text.length - suffix
        val repaired = text.replaceRange(at, at, separators)
        fun shifted(offset: Int) =
            if (offset > at) offset + separators.length else offset
        return if (intact(repaired)) {
            TextFieldValue(repaired, TextRange(shifted(after.selection.start), shifted(after.selection.end)))
        } else {
            after
        }
    }

    private fun deleteWord(
        value: TextFieldValue,
        backward: Boolean,
        cellAt: (String, Int) -> TextRange,
        joinCells: (TextFieldValue, Boolean) -> TextFieldValue?
    ): TextFieldValue? {
        val text = value.text
        val selection = value.selection
        val cell = cellAt(text, selection.end)
        val gone = when {
            !selection.collapsed -> selection
            backward -> TextRange(maxOf(previousWordStart(text, selection.end), cell.start), selection.end)
            else -> TextRange(selection.end, minOf(nextWordEnd(text, selection.end), cell.end))
        }
        return if (gone.collapsed) joinCells(value, backward)
        else TextFieldValue(text.removeRange(gone.min, gone.max), TextRange(gone.min))
    }
}
