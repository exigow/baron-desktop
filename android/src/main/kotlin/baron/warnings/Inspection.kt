package baron.warnings

import baron.client.ClientRow
import baron.client.ClientTab
import baron.edits.ClientBinding
import baron.invoice.ClientReference
import baron.invoice.InvoiceRow
import baron.invoice.InvoiceText.invoiceClientOf
import baron.invoice.InvoiceText.issueDateOf
import baron.invoice.InvoiceText.numberOf
import baron.invoice.price.PriceHistory
import baron.invoice.service.VatRates
import baron.product.ProductTab
import baron.warnings.WarningContributor.Companion.clientWarnings
import baron.warnings.WarningContributor.Companion.invoiceWarnings

class Inspection(
    private val products: List<String>,
    private val vatRates: VatRates,
    private val enabled: Map<WarningContributor<*>, Severity>,
    private val byClient: Map<Long?, List<InvoiceRow>>,
    private val knownClients: Map<Long, ClientRow>,
    private val clientReference: ClientReference,
    private val invoicesById: Map<Long, InvoiceRow>,
    private val numberOwners: Map<Pair<String, String>, List<Long>>,
    private val defaultQuantity: Double?,
    private val defaultPrice: Long?
) {
    fun warningsOf(tab: Any, text: String, binding: ClientBinding?): List<Warning> =
        when (tab) {
            is ClientTab -> clientWarnings(text, enabled)
            is ProductTab -> emptyList()
            else -> invoicesById[tab]?.let { invoiceWarnings(it, text, binding) }
                .orEmpty()
        }

    private fun invoiceWarnings(inv: InvoiceRow, text: String, binding: ClientBinding?): List<Warning> {
        val typed = invoiceClientOf(text)
        val client = clientReference.resolve(inv, typed, binding)
        val issueDate = issueDateOf(text, inv)
        val history = if (client == null) PriceHistory(emptyList())
        else PriceHistory.of(byClient[client].orEmpty(), inv, issueDate, clientReference)
        val duplicate = numberOwners[inv.kind to numberOf(text)].orEmpty()
            .any { it != inv.id }
        return invoiceWarnings(
            text,
            products,
            clientReference.names,
            clientReference.match(inv, typed, binding),
            client?.let(knownClients::get),
            history,
            vatRates,
            issueDate,
            defaultQuantity,
            defaultPrice,
            { duplicate },
            enabled
        )
    }
}
