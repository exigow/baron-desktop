package baron.sync.error

import baron.invoice.InvoiceRow

class UnknownPaymentMethodError(
    val invoice: InvoiceRow,
    val number: String,
    val method: String
) : Exception("unknown payment method")
