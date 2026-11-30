package baron.invoice.price

import baron.invoice.service.ServiceLine

data class PastPrice(
    val line: ServiceLine,
    val date: String,
    val client: String,
    val clientId: Long?,
    val frozen: Boolean = false
)
