package baron.invoice

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import baron.invoice.InvoiceCaret.columnAt
import baron.invoice.InvoiceCaret.rowAt
import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.SERVICE_COLUMNS
import baron.invoice.InvoiceText.SHOP_COLUMN
import baron.invoice.InvoiceText.notesRow
import baron.invoice.paste.SmartPaste

object InvoicePaste {
    private val SEPARATORS = Regex("[\\t\\r\\n]+")

    fun pasted(before: TextFieldValue, after: TextFieldValue, units: List<String> = emptyList()): TextFieldValue? {
        // important detail: a selection collapsing to its end looks like pasting the selected text over itself
        if (after.text == before.text) return null
        val start = before.selection.min
        val end = after.selection.end
        val head = before.text.take(start)
        val tail = before.text.substring(before.selection.max)
        val inserted = after.text.takeIf { end >= start && it.length == end + tail.length }
            ?.takeIf { it.startsWith(head) && it.endsWith(tail) }
            ?.substring(start, end)
            ?.takeIf { text -> text.any { it == '\t' || it == '\n' || it == '\r' } }
        return inserted?.let { pastedCells(head, it, tail, units) }
    }

    fun withRows(text: String, at: Int, rows: List<String>): TextFieldValue {
        val lines = text.split('\n')
        val notes = lines.lastIndex
        val row = rowAt(text, at).takeIf { it in FIELD_LINES until notes } ?: (notes - 1)
        val replaced = row >= FIELD_LINES && lines[row].all { it == '\t' || it == ' ' }
        val kept = lines.take(if (replaced) row else row + 1) + rows
        return TextFieldValue(
            (kept + lines.drop(row + 1)).joinToString("\n"),
            TextRange(kept.joinToString("\n").length)
        )
    }

    private fun pastedCells(head: String, inserted: String, tail: String, units: List<String>): TextFieldValue {
        val base = head + tail
        val row = rowAt(base, head.length)
        val column = columnAt(base, head.length)
        val rows = inserted.split('\n')
            .map {
                it.trimEnd('\r')
                    .split('\t')
            }
            .filter { cells -> cells.any { it.isNotBlank() } }
        val cells = rows.singleOrNull()
            ?.takeIf { it.size < SHOP_COLUMN && column + it.size <= SERVICE_COLUMNS.size }
        return when {
            row < FIELD_LINES || row >= notesRow(base) -> {
                val flat = inserted.replace(SEPARATORS, " ")
                TextFieldValue(head + flat + tail, TextRange(head.length + flat.length))
            }

            cells != null && '\n' !in inserted -> withCells(base, head.length, cells)
            SmartPaste.enabled && '\t' !in inserted -> withRows(base, head.length, SmartPaste.rows(inserted, units))
            else -> withRows(base, head.length, rows.map(::fittedRow))
        }
    }

    private fun withCells(text: String, at: Int, cells: List<String>): TextFieldValue {
        val lineStart = text.lastIndexOf('\n', at - 1) + 1
        val lineEnd = text.indexOf('\n', at)
            .takeIf { it >= 0 } ?: text.length
        val column = columnAt(text, at)
        val line = text.substring(lineStart, lineEnd)
            .split('\t')
            .toMutableList()
        while (line.size < column + cells.size) line += ""
        cells.forEachIndexed { index, cell -> line[column + index] = cell }
        val caret = lineStart + line.take(column + cells.size)
            .joinToString("\t").length
        return TextFieldValue(text.replaceRange(lineStart, lineEnd, line.joinToString("\t")), TextRange(caret))
    }

    private fun fittedRow(cells: List<String>): String {
        val last = SERVICE_COLUMNS.size - 1
        val fitted = cells.take(last) + cells.drop(last)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        return (fitted + List(SERVICE_COLUMNS.size - fitted.size) { "" }).joinToString("\t")
    }
}
