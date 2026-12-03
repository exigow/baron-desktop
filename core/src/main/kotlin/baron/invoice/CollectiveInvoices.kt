package baron.invoice

import baron.invoice.InvoiceField.Companion.TYPED_DATE
import baron.invoice.InvoiceText.INVOICE_LINES
import baron.invoice.InvoiceText.serviceLines
import baron.util.PolishOrder
import java.time.LocalDate

object CollectiveInvoices {
    private val DATES_ROW = INVOICE_LINES.indexOfFirst { InvoiceField.IssueDate in it }
    private val ISSUE_DATE_CELL = INVOICE_LINES[DATES_ROW].indexOf(InvoiceField.IssueDate)

    fun date(edited: String) =
        runCatching { LocalDate.parse(edited.trim(), TYPED_DATE) }.getOrNull()

    fun issueDate(text: String) =
        date(
            text.split('\n')
                .getOrElse(DATES_ROW) { "" }
                .split('\t')
                .getOrElse(ISSUE_DATE_CELL) { "" })

    fun issued(texts: List<String>, from: LocalDate, to: LocalDate) =
        texts.mapNotNull { text ->
            issueDate(text)?.takeIf { it in from..to }
                ?.let { it to text }
        }
            .sortedBy { it.first }
            .map { it.second }

    fun rows(texts: List<String>) =
        texts.flatMap(::serviceLines)
            .filter { it.isNotBlank() }
            .sortedWith(compareBy(PolishOrder) {
                it.substringBefore('\t')
                    .trim()
            })
            .ifEmpty { listOf("") }
}
