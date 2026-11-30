package baron.invoice

import baron.client.ClientRow
import baron.invoice.InvoiceField.Companion.EDITED_DATE
import baron.invoice.InvoiceField.Companion.TYPED_DATE
import baron.invoice.InvoiceText.INVOICE_LINES
import java.time.LocalDate

object PaymentTerm {
    fun dueDate(issueDate: String, client: ClientRow?): String {
        val days = daysOf(client) ?: return ""
        return runCatching {
            LocalDate.parse(issueDate)
                .plusDays(days)
                .toString()
        }.getOrDefault("")
    }

    fun applied(text: String, client: ClientRow): String {
        val row = INVOICE_LINES.indexOfFirst { InvoiceField.PaymentDate in it }
        val lines = text.split('\n')
        val filled = lines.getOrNull(row)
            ?.let { withDueDate(it, INVOICE_LINES[row], client) } ?: return text
        return (lines.take(row) + filled + lines.drop(row + 1)).joinToString("\n")
    }

    fun editedDueDate(issued: String, client: ClientRow?): String? {
        val days = daysOf(client) ?: return null
        return runCatching {
            LocalDate.parse(issued.trim(), TYPED_DATE)
                .plusDays(days)
                .format(EDITED_DATE)
        }.getOrNull()
    }

    private fun withDueDate(line: String, fields: List<InvoiceField>, client: ClientRow): String? {
        val cells = line.split('\t')
        val column = fields.indexOf(InvoiceField.PaymentDate)
        val issued = cells.getOrNull(fields.indexOf(InvoiceField.IssueDate))
            .orEmpty()
        val due = cells.getOrNull(column)
            ?.takeIf { it.isBlank() }
            ?.let { editedDueDate(issued, client) } ?: return null
        return cells.toMutableList()
            .apply { set(column, due) }
            .joinToString("\t")
    }

    private fun daysOf(client: ClientRow?) =
        client?.daysToPayment?.trim()
            ?.toLongOrNull()
            ?.takeIf { it >= 0 }
}
