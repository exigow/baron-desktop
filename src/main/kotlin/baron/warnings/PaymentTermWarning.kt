package baron.warnings

import baron.invoice.InvoiceField
import baron.invoice.InvoiceText.DATES_ROW
import baron.invoice.InvoiceText.INVOICE_LINES
import baron.invoice.PaymentTerm
import baron.language.Strings
import baron.warnings.WarningContributor.InvoiceContext

object PaymentTermWarning : WarningContributor<InvoiceContext> {
    private val ISSUE_COLUMN = INVOICE_LINES[DATES_ROW].indexOf(InvoiceField.IssueDate)
    private val PAYMENT_COLUMN = INVOICE_LINES[DATES_ROW].indexOf(InvoiceField.PaymentDate)
    override val severity = Severity.Error

    override fun label(strings: Strings) =
        strings.message("warning.payment.term.title")

    override fun description(strings: Strings) =
        strings.message("warning.payment.term.description")

    override fun warning(context: InvoiceContext): Warning? {
        val payment = context.cell(PAYMENT_COLUMN)
            .trim()
        val expected = context.takeIf { it.row == DATES_ROW && payment.isNotEmpty() }
            ?.let { PaymentTerm.editedDueDate(it.cell(ISSUE_COLUMN), it.client) }
            ?.takeIf { it != payment } ?: return null
        return context.warning(PAYMENT_COLUMN) { inspection.differentFromPaymentTerm(expected) }
    }
}
