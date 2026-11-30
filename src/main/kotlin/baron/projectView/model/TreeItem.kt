package baron.projectView.model

import baron.client.ClientRow
import baron.invoice.InvoiceRow
import baron.product.ProductRow
import baron.warnings.Warning

sealed interface TreeItem {
    data object CalendarFolder : TreeItem

    data class YearFolder(val year: String) : TreeItem

    data class MonthFolder(val month: String) : TreeItem

    data class DayFolder(val date: String) : TreeItem

    data class InvoiceLeaf(val invoice: InvoiceRow) : TreeItem

    data object ClientsFolder : TreeItem

    data class ClientFolder(
        val client: ClientRow,
        val lastUsage: String
    ) : TreeItem

    data class ClientLeaf(val client: ClientRow) : TreeItem

    data object ProductsFolder : TreeItem

    data class ProductLeaf(val product: ProductRow) : TreeItem

    data class WarningLeaf(val warning: Warning) : TreeItem
}
