package baron.invoice

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import baron.editor.EditingKeys.skipSeparator
import baron.editor.EditingKeys.withSeparators
import baron.invoice.InvoiceCaret.columnAt
import baron.invoice.InvoiceCaret.rowAt
import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.INVOICE_LINES
import baron.invoice.InvoiceText.PRICE_COLUMN
import baron.invoice.InvoiceText.QUANTITY_COLUMN
import baron.invoice.InvoiceText.SERVICE_COLUMNS
import baron.invoice.InvoiceText.SHOP_COLUMN
import baron.invoice.InvoiceText.UNIT_COLUMN
import baron.invoice.InvoiceText.VAT_COLUMN
import baron.invoice.InvoiceText.money
import baron.invoice.InvoiceText.notesRow
import baron.invoice.InvoiceText.quantity
import baron.invoice.service.ServiceLine
import baron.invoice.service.Shops
import baron.text.CellText.cellAround

object InvoiceEditing {
    fun nextCell(text: String, cell: TextRange): TextFieldValue? {
        val lineStart = text.lastIndexOf('\n', cell.start - 1) + 1
        val lineEnd = text.indexOf('\n', cell.start)
            .takeIf { it >= 0 } ?: text.length
        val cells = text.substring(lineStart, lineEnd)
            .count { it == '\t' } + 1
        val field = rowAt(text, lineStart) < FIELD_LINES
        return when {
            field && cell.end < lineEnd -> TextFieldValue(text, cellAround(text, cell.end + 1))
            field && lineEnd < text.length -> TextFieldValue(text, cellAround(text, lineEnd + 1))
            field || lineEnd == text.length -> null
            cell.end < text.length && text[cell.end] == '\t' -> TextFieldValue(text, cellAround(text, cell.end + 1))
            cells < SERVICE_COLUMNS.size -> TextFieldValue(
                text.replaceRange(cell.end, cell.end, "\t"),
                TextRange(cell.end + 1)
            )

            cell.end < text.length -> TextFieldValue(text, cellAround(text, cell.end + 1))
            else -> null
        }
    }

    fun cellAfterRow(text: String, at: Int): TextFieldValue? {
        val lineStart = text.lastIndexOf('\n', at - 1) + 1
        val lineEnd = text.indexOf('\n', at)
            .takeIf { it >= 0 } ?: text.length
        val cells = text.substring(lineStart, lineEnd)
            .count { it == '\t' } + 1
        val incompleteService = rowAt(text, lineStart) >= FIELD_LINES && cells < SERVICE_COLUMNS.size
        if (at != lineEnd || lineEnd == text.length || !incompleteService) return null
        return TextFieldValue(text.replaceRange(at, at, "\t"), TextRange(at + 1))
    }

    fun endsRow(text: String, at: Int): Boolean {
        val column = columnAt(text, at)
        val last = if (Shops.enabled) SHOP_COLUMN else VAT_COLUMN
        if (Shops.enabled || column != PRICE_COLUMN) return column >= last
        val lineStart = text.lastIndexOf('\n', at - 1) + 1
        val lineEnd = text.indexOf('\n', at)
            .takeIf { it >= 0 } ?: text.length
        return text.substring(lineStart, lineEnd)
            .split('\t')
            .getOrNull(VAT_COLUMN)
            ?.isNotBlank() == true
    }

    fun padRow(text: String, row: Int, column: Int): String? {
        val lines = text.split('\n')
        val line = lines.getOrNull(row)
            ?.takeIf { row >= FIELD_LINES && row < lines.lastIndex } ?: return null
        val cells = line.count { it == '\t' } + 1
        return if (column < cells) null
        else lines.toMutableList()
            .apply { set(row, line + "\t".repeat(column - cells + 1)) }
            .joinToString("\n")
    }

    fun prefilledRow(
        line: String,
        product: ServiceLine,
        past: ServiceLine? = null,
        defaultQuantity: Double? = null,
        defaultPrice: Long? = null
    ): String {
        val cells = line.split('\t')
            .toMutableList()
        while (cells.size < SHOP_COLUMN) cells += ""
        if (cells[QUANTITY_COLUMN].isBlank()) defaultQuantity?.let { cells[QUANTITY_COLUMN] = quantity(it) }
        val unit = past?.unit?.takeIf { it.isNotBlank() } ?: product.unit
        if (unit.isNotBlank()) cells[UNIT_COLUMN] = unit
        if (past != null) cells[PRICE_COLUMN] = money(past.unitNet)
        else if (cells[PRICE_COLUMN].isBlank()) defaultPrice?.let { cells[PRICE_COLUMN] = money(it) }
        val vat = product.taxSymbol.ifBlank { past?.taxSymbol.orEmpty() }
        if (vat.isNotBlank()) cells[VAT_COLUMN] = vat
        return cells.joinToString("\t")
    }

    fun deleteBetweenCells(value: TextFieldValue, backward: Boolean, newRow: String): TextFieldValue? {
        val past = skipSeparator(value, backward) ?: return null
        val text = value.text
        val at = if (backward) value.selection.end - 1 else value.selection.end
        val start = text.lastIndexOf('\n', at - 1) + 1
        val end = text.indexOf('\n', at + 1)
            .takeIf { it >= 0 } ?: text.length

        fun empty(from: Int, to: Int) =
            (from until to).all { text[it] == '\t' } || text.substring(from, to) == newRow

        val row = rowAt(text, at)
        val notes = notesRow(text)
        return when {
            text[at] == '\t' || notes - FIELD_LINES <= 1 -> past
            row + 1 in FIELD_LINES until notes && empty(at + 1, end) -> TextFieldValue(
                text.removeRange(at, end),
                TextRange(at)
            )

            row >= FIELD_LINES && empty(start, at) -> TextFieldValue(text.removeRange(start, at + 1), TextRange(start))
            else -> past
        }
    }

    fun fieldsIntact(text: String): Boolean {
        val lines = text.split('\n')
        return lines.size > FIELD_LINES + 1 && '\t' !in lines.last() && INVOICE_LINES.withIndex()
            .all { (row, fields) ->
                lines[row].count { it == '\t' } == fields.size - 1
            }
    }

    fun withFieldSeparators(before: String, after: TextFieldValue): TextFieldValue {
        val fieldsEnd = before.split('\n')
            .take(FIELD_LINES)
            .sumOf { it.length + 1 }
        val notesStart = before.lastIndexOf('\n')
        return withSeparators(before, after, { it < fieldsEnd || it == notesStart }, ::fieldsIntact)
    }
}
