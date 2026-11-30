package baron.sync.error

import baron.invoice.InvoiceRow

class UnresolvedClientError(
    val invoice: InvoiceRow,
    val number: String
) : Exception("unresolved client")
