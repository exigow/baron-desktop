package baron.editor.fields

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import baron.editor.ShownText.Companion.CELL_GAP
import baron.editor.fields.LabelLines.Companion.labeledLine
import kotlin.math.floor

object FieldLabels {
    fun DrawScope.drawLabels(
        titles: List<List<TextLayoutResult>>,
        widths: List<List<Int>>,
        lines: TextLayoutResult,
        charWidth: Float,
        separator: Color
    ) {
        titles.forEachIndexed { row, cells ->
            val at = labeledLine(row, titles.size) - 1
            if (at + 1 >= lines.lineCount) return
            val edges = widths.getOrNull(row)
                .orEmpty()
                .runningFold(1) { x, w -> x + w + CELL_GAP }
            for (c in 1 until cells.size) {
                val x = floor((edges.getOrElse(c) { 1 } - CELL_GAP / 2f) * charWidth) + 0.5f
                drawLine(separator, Offset(x, lines.getLineTop(at)), Offset(x, lines.getLineBottom(at + 1)), 1f)
            }
            cells.forEachIndexed { c, title ->
                val top =
                    lines.getLineTop(at) + (lines.getLineBottom(at) - lines.getLineTop(at) - title.size.height) / 2f
                drawText(title, topLeft = Offset(edges.getOrElse(c) { 1 } * charWidth, top))
            }
        }
    }
}
