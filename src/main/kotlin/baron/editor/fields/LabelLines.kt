package baron.editor.fields

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import baron.editor.ShownText

data class LabelLines(
    private val widths: List<List<Int>>,
    private val header: Boolean
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        val shown = ShownText(original)
        var start = 0
        original.split('\n')
            .forEachIndexed { row, line ->
                if (row < widths.size) {
                    start = shown.putLabeled(line, start, widths[row])
                    return@forEachIndexed
                }
                shown.put(if (row == widths.size && header) "\n " else " ", start)
                val end = shown.putCell(line, start)
                if (end < original.length) shown.put("\n", end)
                start = end + 1
            }
        return shown.transformed()
    }

    companion object {
        fun labeledLine(row: Int, labeled: Int, notes: Int = 0, header: Boolean = true): Int {
            val top = if (header) 1 else 0
            return when {
                row < labeled -> 2 * row + 1
                row < labeled + notes -> row + labeled + top
                else -> row + labeled + top + if (notes > 0) 1 else 0
            }
        }

        fun labeledRow(line: Int, labeled: Int, notes: Int = 0, header: Boolean = true): Int? {
            val top = if (header) 1 else 0
            val gap = if (notes > 0) 1 else 0
            return when {
                line >= 2 * labeled + top + notes + gap -> line - labeled - top - gap
                line in 2 * labeled + top until 2 * labeled + top + notes -> line - labeled - top
                line < 2 * labeled && line % 2 == 1 -> line / 2
                else -> null
            }
        }
    }
}
