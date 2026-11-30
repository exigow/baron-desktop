package baron.invoice.price

import baron.invoice.ClientReference
import baron.invoice.InvoiceRow
import baron.invoice.service.ServiceLine.Companion.serviceKey
import baron.invoice.service.ServiceLine.Companion.unitStem
import java.time.LocalDate

class PriceHistory(
    val prices: List<PastPrice>
) {
    fun forService(service: String, unit: String?): List<PastPrice> {
        val name = service.trim()
        val stem = unit?.let(::unitStem)
        return prices.filter {
            it.line.name.equals(name, ignoreCase = true) && (stem == null || unitStem(it.line.unit) == stem)
        }
    }

    fun forClient(client: Long?) =
        if (client == null) emptyList() else prices.filter { it.clientId == client }

    fun latestByService(client: Long?): Map<String, PastPrice> =
        forClient(client).distinctBy { serviceKey(it.line.name) }
            .associateBy { serviceKey(it.line.name) }

    companion object {
        fun of(invoices: List<InvoiceRow>, inv: InvoiceRow, issueDate: LocalDate, clients: ClientReference) =
            PriceHistory(
                invoices.filter { it.id != inv.id && it.date <= issueDate.toString() }
                    .sortedByDescending { it.date }
                    .flatMap { past ->
                        clients.resolve(past)
                            .let { id -> past.services.map { PastPrice(it, past.date, past.client, id, past.frozen) } }
                    }
            )
    }
}
