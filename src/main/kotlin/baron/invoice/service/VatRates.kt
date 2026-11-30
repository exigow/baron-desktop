package baron.invoice.service

import baron.invoice.InvoiceRow
import baron.invoice.service.ServiceLine.Companion.serviceKey
import baron.warnings.SimilarNames.similarName

class VatRates(
    private val lines: Map<String, ServiceLine>
) {
    fun of(service: String): String? =
        lines[serviceKey(service)]?.taxSymbol

    fun similar(service: String): ServiceLine? =
        similarName(service, lines.keys)?.let(lines::get)

    companion object {
        val STANDARD = listOf("23", "8", "5", "0")

        fun of(invoices: List<InvoiceRow>, products: List<ServiceLine>) =
            VatRates(
                (invoices.sortedBy { it.date }
                    .flatMap { it.services } + products).filter { it.name.isNotBlank() && it.taxSymbol.isNotBlank() }
                    .associateBy { serviceKey(it.name) }
            )
    }
}
