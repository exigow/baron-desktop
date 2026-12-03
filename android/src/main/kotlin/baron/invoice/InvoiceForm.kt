package baron.invoice

import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.INVOICE_LINES
import baron.invoice.InvoiceText.NEW_ROW
import baron.invoice.InvoiceText.SERVICE_COLUMNS
import baron.text.TextCells

class InvoiceForm(
    val text: String
) {
    val services: List<List<String>>
    val notes: String get() = lines.last()
    private val lines = text.split('\n')
    private val notesRow get() = lines.lastIndex

    init {
        services = lines.drop(FIELD_LINES)
            .dropLast(1)
            .map { line ->
                val cells = line.split('\t')
                cells + List((SERVICE_COLUMNS.size - cells.size).coerceAtLeast(0)) { "" }
            }
    }

    fun field(field: InvoiceField): String =
        TextCells.cell(text, row(field), column(field))

    fun withField(field: InvoiceField, value: String): String =
        TextCells.withCell(text, row(field), column(field), value)

    fun fieldCell(field: InvoiceField): Pair<Int, Int> =
        row(field) to column(field)

    fun fieldEnd(field: InvoiceField): Int =
        TextCells.cellEnd(text, row(field), column(field))

    fun withService(service: Int, column: Int, value: String): String =
        TextCells.withCell(text, FIELD_LINES + service, column, value, SERVICE_COLUMNS.size)

    fun padded(service: Int): InvoiceForm =
        InvoiceForm(withService(service, 0, services[service][0]))

    fun serviceEnd(service: Int, column: Int): Int =
        TextCells.cellEnd(text, FIELD_LINES + service, column)

    fun withNewService(): String =
        (lines.dropLast(1) + NEW_ROW + lines.last()).joinToString("\n")

    fun withoutService(service: Int): String {
        val kept = lines.filterIndexed { row, _ -> row != FIELD_LINES + service }
        val blank = kept.size == FIELD_LINES + 1
        return (if (blank) kept.dropLast(1) + "" + kept.last() else kept).joinToString("\n")
    }

    private fun row(field: InvoiceField): Int =
        if (field == InvoiceField.Notes) notesRow else INVOICE_LINES.indexOfFirst { field in it }

    private fun column(field: InvoiceField): Int =
        if (field == InvoiceField.Notes) 0 else INVOICE_LINES[row(field)].indexOf(field)
}
