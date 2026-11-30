package baron.sync.conflict

import baron.infakt.InfaktRows.invoiceRow
import baron.infakt.model.InfaktInvoice
import baron.invoice.InvoiceRow
import baron.invoice.InvoiceText.detailsText

class InvoiceConflict(
    val invoice: InvoiceRow,
    val remote: InfaktInvoice?
) {
    val remoteText
        get() = remote?.let(::invoiceRow)
            ?.let(::detailsText)
}
