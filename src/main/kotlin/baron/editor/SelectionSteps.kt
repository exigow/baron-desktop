package baron.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import baron.editor.EditorText.isWordChar

class SelectionSteps {
    private val previous = mutableListOf<TextRange>()
    private var extended: TextRange? = null

    fun extend(value: TextFieldValue): TextFieldValue {
        val selection = value.selection
        if (selection != extended) previous.clear()
        val text = value.text
        fun around(inside: (Char) -> Boolean): TextRange? {
            if (!(selection.min until selection.max).all { inside(text[it]) }) return null
            var start = selection.min
            var end = selection.max
            while (start > 0 && inside(text[start - 1])) start--
            while (end < text.length && inside(text[end])) end++
            return TextRange(start, end)
        }

        val pieces = listOf(
            around(::isWordChar),
            around { it != '\t' && it != '\n' },
            around { it != '\n' },
            TextRange(0, text.length)
        )
        val next = pieces.firstOrNull { it != null && it.length > selection.length } ?: return value
        previous += selection
        return select(value, next)
    }

    fun shrink(value: TextFieldValue): TextFieldValue {
        if (value.selection != extended || previous.isEmpty()) return value
        return select(value, previous.removeAt(previous.lastIndex))
    }

    private fun select(value: TextFieldValue, range: TextRange): TextFieldValue {
        extended = range
        return value.copy(selection = range)
    }
}
