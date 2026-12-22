package baron.invoice.completion

import baron.client.ClientRow
import baron.completion.lookup.LookupElement
import baron.invoice.InvoiceRow
import baron.invoice.InvoiceText.CLIENT_COLUMN
import baron.invoice.InvoiceText.PAYMENT_METHOD_COLUMN
import baron.invoice.InvoiceText.SERVICE_COLUMNS
import baron.invoice.InvoiceText.SHOP_COLUMN
import baron.invoice.InvoiceText.VAT_COLUMN
import baron.invoice.PaymentMethods
import baron.invoice.service.ServiceLine
import baron.invoice.service.VatRates
import baron.util.PolishOrder

object ColumnLookups {
    fun of(
        invoices: List<InvoiceRow>,
        products: List<ServiceLine>,
        clients: Collection<ClientRow>
    ): Map<Int, List<LookupElement>> {
        val lines = invoices.flatMap { it.services }
        val saved = SERVICE_COLUMNS.withIndex()
            .filter { it.value.completed }
            .associate { (c, column) ->
                val counts = lines.map(column::text)
                    .groupingBy { it }
                    .eachCount()
                c to products.map(column::text)
                    .filterNot { it.isBlank() }
                    .distinct()
                    .sortedWith(compareByDescending<String> { counts[it] ?: 0 }.thenBy(PolishOrder) { it })
                    .map { LookupElement(it) }
            }
        val rates = (saved[VAT_COLUMN].orEmpty() + VatRates.STANDARD.map { LookupElement(it) })
            .distinctBy { it.lookupString }
        val lastUsed = invoices.sortedBy { it.date }
            .flatMap { invoice -> invoice.services.map { it.shop to invoice.date } }
            .toMap()
        val shops = lines.map { it.shop }
            .filterNot { it.isBlank() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy(PolishOrder) { it.key })
            .map { LookupElement(it.key, target = lastUsed[it.key]) }
        return saved + (VAT_COLUMN to rates) + (SHOP_COLUMN to shops) + (CLIENT_COLUMN to clients(invoices, clients)) +
            (PAYMENT_METHOD_COLUMN to PaymentMethods.lookups(invoices))
    }

    fun withShops(lookups: Map<Int, List<LookupElement>>, typed: List<String>): Map<Int, List<LookupElement>> {
        val saved = lookups[SHOP_COLUMN].orEmpty()
        val known = saved.map { it.lookupString }
            .toSet()
        return lookups + (SHOP_COLUMN to saved + typed.filterNot { it in known }.map { LookupElement(it) })
    }

    private fun clients(invoices: List<InvoiceRow>, clients: Collection<ClientRow>): List<LookupElement> {
        val invoiced = invoices.mapNotNull { it.clientData?.id }
            .groupingBy { it }
            .eachCount()
        val named = clients.filterNot { it.name.isBlank() }
        val repeated = named.groupingBy { it.name.trim() }
            .eachCount()
            .filterValues { it > 1 }.keys
        return named.sortedWith(compareByDescending<ClientRow> { invoiced[it.id] ?: 0 }.thenBy(PolishOrder) { it.name })
            .map { client ->
                val details = listOf(client.taxCode, client.city).filterNot { it.isBlank() }
                    .joinToString(", ")
                val tail = details.takeIf { it.isNotEmpty() && client.name.trim() in repeated }
                LookupElement(client.name.trim(), tailText = tail?.let { " $it" }, target = client)
            }
    }
}
