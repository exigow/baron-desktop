package baron.projectView.model

import baron.client.ClientRow
import baron.client.ClientTab
import baron.invoice.InvoiceRow
import baron.product.ProductRow
import baron.product.ProductTab
import baron.projectView.model.TreeItem.CalendarFolder
import baron.projectView.model.TreeItem.ClientFolder
import baron.projectView.model.TreeItem.ClientLeaf
import baron.projectView.model.TreeItem.ClientsFolder
import baron.projectView.model.TreeItem.DayFolder
import baron.projectView.model.TreeItem.InvoiceLeaf
import baron.projectView.model.TreeItem.MonthFolder
import baron.projectView.model.TreeItem.ProductLeaf
import baron.projectView.model.TreeItem.ProductsFolder
import baron.projectView.model.TreeItem.WarningLeaf
import baron.projectView.model.TreeItem.YearFolder
import baron.usages.UsageGroup
import baron.util.NaturalOrder
import baron.warnings.Warning
import baron.warnings.WarningKey

class FileNode(
    val id: Any,
    val item: TreeItem,
    val children: List<FileNode>? = null
) {
    companion object {
        const val YEAR_LENGTH = 4
        const val MONTH_LENGTH = 7

        fun calendarNodes(
            invoices: List<InvoiceRow>,
            name: (InvoiceRow) -> String = { it.number },
            leaf: (InvoiceRow) -> FileNode = { FileNode(it.id, InvoiceLeaf(it)) }
        ): List<FileNode> {
            val days = invoices.groupBy { it.date }
                .toSortedMap(reverseOrder())
                .mapValues { (_, onDay) ->
                    onDay.sortedWith(compareByDescending(NaturalOrder, name))
                        .map(leaf)
                }
            return days.entries.groupBy { it.key.take(YEAR_LENGTH) }
                .map { (year, inYear) ->
                    FileNode(
                        year,
                        YearFolder(year),
                        inYear.groupBy { it.key.take(MONTH_LENGTH) }
                            .map { (month, inMonth) ->
                                FileNode(
                                    month,
                                    MonthFolder(month),
                                    inMonth.map { (date, onDay) -> FileNode(date, DayFolder(date), onDay) })
                            })
                }
        }

        fun clientNodes(clients: List<ClientRow>): List<FileNode> =
            clients.map { FileNode(ClientTab(it.id), ClientLeaf(it)) }

        fun productNodes(products: List<ProductRow>): List<FileNode> =
            products.map { FileNode(ProductTab(it.id), ProductLeaf(it)) }

        fun usageNodes(found: List<Triple<Any, TreeItem, List<InvoiceRow>>>) =
            found.map { (target, item, invoices) ->
                val children = if (target is ProductTab) {
                    val (known, unknown) = invoices.partition { it.clientData != null }
                    known.groupBy { it.clientData!!.id }
                        .map { (id, ofClient) ->
                            val folder = ClientFolder(ofClient.first().clientData!!, ofClient.maxOf { it.date })
                            FileNode(UsageGroup(target, id), folder, ofClient.map { FileNode(it.id, InvoiceLeaf(it)) })
                        } + unknown.map { FileNode(it.id, InvoiceLeaf(it)) }
                } else invoices.map { FileNode(it.id, InvoiceLeaf(it)) }
                FileNode(target, item, children)
            }

        fun warningNodes(
            name: (InvoiceRow) -> String,
            found: List<Pair<Any, TreeItem>>,
            warnings: Map<Any, List<Warning>>
        ): List<FileNode> {
            fun warningNode(tab: Any, item: TreeItem) =
                FileNode(
                    tab,
                    item,
                    warnings[tab].orEmpty()
                        .mapIndexed { index, warning -> FileNode(WarningKey(tab, index), WarningLeaf(warning)) })

            val invoices = found.mapNotNull { (it.second as? InvoiceLeaf)?.invoice }
            return listOf(
                CalendarFolder to calendarNodes(invoices, name) { warningNode(it.id, InvoiceLeaf(it)) },
                ClientsFolder to found.filter { it.second is ClientLeaf }
                    .map { (tab, item) -> warningNode(tab, item) },
                ProductsFolder to found.filter { it.second is ProductLeaf }
                    .map { (tab, item) -> warningNode(tab, item) }
            ).filter { it.second.isNotEmpty() }
                .map { (folder, children) -> FileNode(folder, folder, children) }
        }
    }
}
