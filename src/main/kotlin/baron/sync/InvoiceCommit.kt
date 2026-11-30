package baron.sync

import baron.infakt.model.InfaktClient
import baron.infakt.model.InfaktInvoice
import baron.infakt.model.InfaktProduct
import baron.sync.conflict.InvoiceConflict

class InvoiceCommit(
    val sent: Map<Long, InfaktInvoice>,
    val conflicts: List<InvoiceConflict>,
    val failure: Throwable?,
    val clients: Map<Long, InfaktClient> = emptyMap(),
    val products: Map<Long, InfaktProduct> = emptyMap()
)
