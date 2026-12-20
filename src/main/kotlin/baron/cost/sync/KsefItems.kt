package baron.cost.sync

import baron.cost.CostRow
import baron.cost.ksef.KsefNumbers
import baron.infakt.InfaktCosts

class KsefItems(private val cache: CostCache) {
    // important detail: inFakt names the attachment of a cost after its KSeF invoice, nothing else links the two
    fun xml(cost: CostRow): String? {
        val items = cache.items
        if (!items.known(cost.uuid)) {
            val attachments = InfaktCosts.fetchCost(cost.uuid)?.attachments.orEmpty()
            items.link(cost.uuid, attachments.firstNotNullOfOrNull { KsefNumbers.ofAttachment(it.fileName) })
        }
        val number = items.number(cost.uuid) ?: return null
        val xml = items.xml(cost.uuid) ?: InfaktCosts.fetchKsefXml(number)
            .orEmpty()
            .also { items.store(cost.uuid, it) }
        return xml.ifEmpty { null }
    }
}
