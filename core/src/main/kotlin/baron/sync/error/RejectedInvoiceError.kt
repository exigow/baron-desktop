package baron.sync.error

import baron.invoice.InvoiceRow

class RejectedInvoiceError(
    val invoice: InvoiceRow,
    val number: String,
    val reasons: List<String>,
    cause: Throwable
) : Exception("rejected invoice", cause)
