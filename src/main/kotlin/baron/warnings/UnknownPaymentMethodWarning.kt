package baron.warnings

import baron.invoice.InvoiceField
import baron.invoice.InvoiceText.DATES_ROW
import baron.invoice.InvoiceText.INVOICE_LINES
import baron.invoice.PaymentMethods
import baron.language.Strings
import baron.warnings.WarningContributor.InvoiceContext

object UnknownPaymentMethodWarning : WarningContributor<InvoiceContext> {
    private val METHOD_COLUMN = INVOICE_LINES[DATES_ROW].indexOf(InvoiceField.PaymentMethod)
    override val severity = Severity.Error

    override fun label(strings: Strings) =
        strings.message("warning.unknown.payment.method.title")

    override fun description(strings: Strings) =
        strings.message("warning.unknown.payment.method.description")

    override fun warning(context: InvoiceContext): Warning? {
        if (context.row != DATES_ROW || PaymentMethods.isOffered(context.cell(METHOD_COLUMN))) return null
        return context.warning(METHOD_COLUMN) { message("warning.unknown.payment.method.message") }
    }
}
