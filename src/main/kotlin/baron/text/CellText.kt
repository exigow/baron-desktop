package baron.text

import androidx.compose.ui.text.TextRange

object CellText {
    fun cellAround(text: String, at: Int): TextRange {
        var start = at
        var end = at
        while (start > 0 && text[start - 1] != '\t' && text[start - 1] != '\n') start--
        while (end < text.length && text[end] != '\t' && text[end] != '\n') end++
        return TextRange(start, end)
    }

    fun cellRanges(text: String): List<TextRange> {
        val cells = mutableListOf<TextRange>()
        var start = 0
        text.forEachIndexed { at, ch ->
            if (ch == '\n' || ch == '\t') {
                cells += TextRange(start, at)
                start = at + 1
            }
        }
        return cells + TextRange(start, text.length)
    }

    fun cellSeparators(text: String) =
        text.filter { it == '\n' || it == '\t' }
}
