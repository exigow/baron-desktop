package baron.editor

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText

class ShownText(
    private val original: String,
    private val inlays: Set<Int> = emptySet()
) {
    private val shown = StringBuilder()
    private val toShown = IntArray(original.length + 1)
    private val toOriginal = mutableListOf<Int>()
    private val styles = mutableListOf<AnnotatedString.Range<SpanStyle>>()

    fun put(text: String, at: Int) {
        shown.append(text)
        repeat(text.length) { toOriginal += at }
    }

    fun putCell(cell: String, start: Int, visible: Boolean = true, style: SpanStyle? = null): Int {
        val from = shown.length
        cell.forEachIndexed { k, ch ->
            toShown[start + k] = shown.length
            if (visible) putInlay(start + k)
            if (visible) put(ch.toString(), start + k)
        }
        val end = start + cell.length
        toShown[end] = shown.length
        if (style != null) styles += AnnotatedString.Range(style, from, shown.length)
        if (visible) putInlay(end)
        return end
    }

    fun putLabeled(line: String, start: Int, widths: List<Int>, lineBreak: String = "\n"): Int {
        put("\n ", start)
        var at = start
        val cells = line.split('\t')
        cells.forEachIndexed { c, cell ->
            val end = putCell(cell, at)
            if (c < cells.lastIndex) {
                put(" ".repeat((widths.getOrElse(c) { 0 } - cell.length).coerceAtLeast(0) + CELL_GAP), end)
            } else if (end < original.length) {
                put(lineBreak, end)
            }
            at = end + 1
        }
        return at
    }

    fun transformed(): TransformedText {
        toOriginal += original.length
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int) =
                toShown[offset]

            override fun transformedToOriginal(offset: Int) =
                toOriginal[offset]
        }
        return TransformedText(AnnotatedString(shown.toString(), styles), mapping)
    }

    private fun putInlay(at: Int) {
        if (at in inlays) put(" ".repeat(EditorLink.INLAY_CHARS), at)
    }

    companion object {
        const val CELL_GAP = 2
    }
}
