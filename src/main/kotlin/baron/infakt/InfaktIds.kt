package baron.infakt

import baron.infakt.InfaktApi.NEWEST_FIRST
import baron.infakt.InfaktApi.fetchAll
import baron.infakt.model.InfaktId

object InfaktIds {
    fun fetchInvoiceIds(): Set<Long>? =
        fetchIds("invoices")

    fun fetchProductIds(): Set<Long>? =
        fetchIds("products")

    fun fetchClientIds(): Set<Long>? =
        fetchIds("clients")

    private fun fetchIds(resource: String): Set<Long>? {
        var total = -1
        val ids = fetchAll(resource, "fields=id$NEWEST_FIRST", InfaktId.serializer()) { total = it }
            .flatten()
            .mapTo(HashSet()) { it.id }
        return ids.takeIf { it.size == total }
    }
}
