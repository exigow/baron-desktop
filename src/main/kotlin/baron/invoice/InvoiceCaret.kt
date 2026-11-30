package baron.invoice

import baron.invoice.InvoiceText.CLIENT_ROW
import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.INVOICE_LINES
import baron.invoice.InvoiceText.NOTES_COLUMN
import baron.invoice.InvoiceText.NUMBER_COLUMN
import baron.invoice.InvoiceText.SERVICE_COLUMNS
import baron.invoice.InvoiceText.invoiceClientOf
import baron.invoice.InvoiceText.notesRow
import baron.invoice.service.ServiceLine.Companion.serviceKey

object InvoiceCaret {
    fun clientLineStart(text: String) =
        text.split('\n')
            .take(CLIENT_ROW)
            .sumOf { it.length + 1 }
            .coerceAtMost(text.length)

    fun serviceLineStart(text: String, name: String): Int? {
        val lines = text.split('\n')
        val row = (FIELD_LINES until lines.lastIndex).firstOrNull {
            serviceKey(lines[it].substringBefore('\t')) == serviceKey(name)
        } ?: return null
        return lines.take(row)
            .sumOf { it.length + 1 }
    }

    fun initialCaret(text: String) =
        if (invoiceClientOf(text).isEmpty()) clientLineStart(text) else 0

    fun rowAt(text: String, at: Int) =
        (0 until at).count { text[it] == '\n' }

    fun isNumeric(column: Int) =
        SERVICE_COLUMNS.getOrNull(column)?.numeric == true

    fun columnAt(text: String, at: Int): Int {
        val lineStart = text.lastIndexOf('\n', at - 1) + 1
        val row = rowAt(text, lineStart)
        val cell = (lineStart until at).count { text[it] == '\t' }
        return when {
            row < FIELD_LINES -> NUMBER_COLUMN - INVOICE_LINES.take(row)
                .sumOf { it.size } - cell

            row == notesRow(text) -> NOTES_COLUMN
            else -> cell
        }
    }
}
