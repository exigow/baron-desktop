package baron.sync

import baron.client.ClientRow
import baron.invoice.service.ServiceLine.Companion.serviceKey
import baron.product.ProductRow

class Drafts(
    val clients: Map<Long, ClientRow> = emptyMap(),
    products: List<ProductRow> = emptyList()
) {
    private val products = products.filter { it.line.name.isNotBlank() && it.line.taxSymbol.isNotBlank() }
        .associateBy { serviceKey(it.line.name) }

    fun product(service: String): ProductRow? =
        products[serviceKey(service)]
}
