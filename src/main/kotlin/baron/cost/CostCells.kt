package baron.cost

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import baron.editor.ShownText

data class CostCells(
    private val fieldWidths: List<List<Int>>,
    private val widths: List<Int>,
    private val numeric: List<Boolean>
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        val shown = ShownText(original)
        var start = 0
        original.split('\n')
            .forEachIndexed { row, line ->
                if (row < fieldWidths.size) {
                    val lineBreak = if (row == fieldWidths.lastIndex) "\n\n" else "\n"
                    start = shown.putLabeled(line, start, fieldWidths[row], lineBreak)
                    return@forEachIndexed
                }
                line.split('\t')
                    .forEachIndexed { c, cell ->
                        val right = numeric.getOrElse(c) { false }
                        val pad = " ".repeat((widths.getOrElse(c) { 0 } - cell.length).coerceAtLeast(0))
                        shown.put(if (right) " $pad" else " ", start)
                        val end = shown.putCell(cell, start)
                        if (!right) shown.put(pad, end)
                        if (end < original.length) shown.put(if (original[end] == '\t') " " else "\n", end)
                        start = end + 1
                    }
            }
        return shown.transformed()
    }
}
