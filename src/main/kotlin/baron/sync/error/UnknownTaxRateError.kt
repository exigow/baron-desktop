package baron.sync.error

import baron.invoice.InvoiceRow

class UnknownTaxRateError(
    val invoice: InvoiceRow,
    val number: String,
    val service: String
) : Exception("unknown tax rate")
