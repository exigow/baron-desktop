package baron.product

import baron.invoice.service.ServiceLine
import kotlinx.serialization.Serializable

@Serializable
data class ProductRow(
    val id: Long,
    val line: ServiceLine
)
