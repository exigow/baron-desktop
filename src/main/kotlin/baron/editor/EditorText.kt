package baron.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.TextFieldValue

object EditorText {
    const val TOOLTIP_DELAY_MILLIS = 500L
    const val CARET_BLINK_MILLIS = 500L
    const val ADDITIONAL_LINES = 5

    fun lineHunks(old: String, new: String): List<LineHunk> {
        val oldLines = old.split('\n')
        val newLines = new.split('\n')
        val prefix = commonLines(oldLines, newLines)
        val suffix = commonLines(
            oldLines.drop(prefix)
                .asReversed(),
            newLines.drop(prefix)
                .asReversed()
        )
        return changedHunks(
            oldLines.subList(prefix, oldLines.size - suffix),
            newLines.subList(prefix, newLines.size - suffix),
            prefix
        )
    }

    fun rollbackHunk(old: String, new: String, hunk: LineHunk): String {
        val a = old.split('\n')
        val b = new.split('\n')
        return (b.subList(0, hunk.new.first) + a.subList(hunk.old.first, hunk.old.last + 1) + b.subList(
            hunk.new.last + 1,
            b.size
        )).joinToString("\n")
    }

    fun isWordChar(c: Char) =
        c.isLetterOrDigit() || c == '_'

    fun nextWordEnd(text: String, from: Int): Int {
        if (from < text.length && text[from] == '\n') return from + 1
        var at = from
        while (at < text.length && !isWordChar(text[at]) && text[at] != '\n') at++
        while (at < text.length && isWordChar(text[at])) at++
        return at
    }

    fun previousWordStart(text: String, from: Int): Int {
        if (from > 0 && text[from - 1] == '\n') return from - 1
        var at = from
        while (at > 0 && !isWordChar(text[at - 1]) && text[at - 1] != '\n') at--
        while (at > 0 && isWordChar(text[at - 1])) at--
        return at
    }

    fun typedChar(before: TextFieldValue, after: TextFieldValue): Boolean {
        val at = after.selection.end
        if (!after.selection.collapsed || at != before.selection.min + 1 || at > after.text.length) return false
        val typed = after.text[at - 1]
        return typed != '\t' && typed != '\n' && after.text.removeRange(
            at - 1,
            at
        ) == before.text.removeRange(before.selection.min, before.selection.max)
    }

    fun DrawScope.drawWave(from: Float, to: Float, y: Float, color: Color, thickness: Float) {
        val step = 2 * thickness
        val path = Path().apply {
            moveTo(from, y)
            var x = from
            var up = true
            while (x < to) {
                x = minOf(x + step, to)
                lineTo(x, if (up) y - step else y)
                up = !up
            }
        }
        drawPath(path, color, style = Stroke(thickness))
    }

    private fun commonLines(a: List<String>, b: List<String>): Int =
        a.zip(b)
            .takeWhile { (x, y) -> x == y }
            .size

    private fun commonLengths(a: List<String>, b: List<String>): Array<IntArray> {
        val common = Array(a.size + 1) { IntArray(b.size + 1) }
        for (i in a.indices.reversed()) for (j in b.indices.reversed()) {
            common[i][j] = if (a[i] == b[j]) common[i + 1][j + 1] + 1 else maxOf(common[i + 1][j], common[i][j + 1])
        }
        return common
    }

    private fun changedHunks(a: List<String>, b: List<String>, offset: Int): List<LineHunk> {
        val common = commonLengths(a, b)
        val hunks = mutableListOf<LineHunk>()
        var i = 0
        var j = 0
        var start: Pair<Int, Int>? = null
        fun close() {
            start?.let { (oldStart, newStart) ->
                hunks += LineHunk(
                    offset + oldStart until offset + i,
                    offset + newStart until offset + j
                )
            }
            start = null
        }
        while (i < a.size || j < b.size) {
            if (i < a.size && j < b.size && a[i] == b[j]) {
                close()
                i++
                j++
                continue
            }
            if (start == null) start = i to j
            if (i < a.size && (j >= b.size || common[i + 1][j] >= common[i][j + 1])) i++ else j++
        }
        close()
        return hunks
    }
}
