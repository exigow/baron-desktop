package baron.usages

import baron.invoice.InvoiceRow

data class ServiceUsage(
    val name: String,
    val count: Int
) {
    companion object {
        fun serviceUsages(invoices: List<InvoiceRow>): List<ServiceUsage> =
            invoices.flatMap { inv -> inv.services.map { it.name to inv } }
                .groupBy({ it.first }, { it.second })
                .map { (name, usedIn) -> ServiceUsage(name, usedIn.size) }
    }
}
