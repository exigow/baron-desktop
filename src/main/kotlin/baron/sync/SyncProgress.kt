package baron.sync

import baron.infakt.InfaktRows.clientRow
import baron.infakt.InfaktRows.invoiceRow
import baron.infakt.InfaktRows.productRow
import baron.infakt.model.InfaktClient
import baron.infakt.model.InfaktInvoice
import baron.infakt.model.InfaktProduct
import baron.sync.cache.CacheContents
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class SyncProgress(
    cached: CacheContents,
    private val onProgress: (CacheContents) -> Unit
) {
    private val invoices = cached.invoices.associateByTo(LinkedHashMap()) { it.id }
    private val products = cached.products.associateByTo(LinkedHashMap()) { it.id }
    private val clients = cached.clients.associateByTo(LinkedHashMap()) { it.id }
    private var publishedAt: TimeMark? = null

    fun invoices(page: List<InfaktInvoice>) {
        for (invoice in page) invoices[invoice.id] = invoiceRow(invoice)
        publish()
    }

    fun products(page: List<InfaktProduct>) {
        for (product in page) products[product.id] = productRow(product)
        publish()
    }

    fun clients(page: List<InfaktClient>) {
        for (client in page) clients[client.id] = clientRow(client)
        publish()
    }

    private fun publish() {
        if (publishedAt?.let { it.elapsedNow() < PUBLISH_INTERVAL } == true) return
        publishedAt = TimeSource.Monotonic.markNow()
        onProgress(CacheContents.sorted(invoices.values, products.values, clients.values))
    }

    companion object {
        val PUBLISH_INTERVAL = 1.seconds
    }
}
