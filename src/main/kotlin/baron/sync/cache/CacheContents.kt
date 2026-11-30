package baron.sync.cache

import baron.client.ClientRow
import baron.invoice.InvoiceRow
import baron.product.ProductRow

data class CacheContents(
    val invoices: List<InvoiceRow>,
    val products: List<ProductRow>,
    val clients: List<ClientRow>
) {
    companion object {
        fun sorted(
            invoices: Collection<InvoiceRow>,
            products: Collection<ProductRow>,
            clients: Collection<ClientRow>
        ): CacheContents =
            CacheContents(
                invoices.sortedWith(compareByDescending<InvoiceRow> { it.date }.thenByDescending { it.id }),
                products.sortedWith(compareBy<ProductRow> { it.line.name }.thenBy { it.id }),
                clients.toList()
            )
    }
}
