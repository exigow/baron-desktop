package baron.projectView.model

import baron.client.ClientRow
import baron.client.ClientTab
import baron.cost.CostRow
import baron.cost.CostTab
import baron.cost.price.Good
import baron.invoice.InvoiceRow
import baron.product.ProductRow
import baron.product.ProductTab
import baron.projectView.model.TreeItem.CalendarFolder
import baron.projectView.model.TreeItem.ClientFolder
import baron.projectView.model.TreeItem.ClientLeaf
import baron.projectView.model.TreeItem.ClientsFolder
import baron.projectView.model.TreeItem.CostLeaf
import baron.projectView.model.TreeItem.DayFolder
import baron.projectView.model.TreeItem.GoodLeaf
import baron.projectView.model.TreeItem.InvoiceLeaf
import baron.projectView.model.TreeItem.MonthFolder
import baron.projectView.model.TreeItem.ProductLeaf
import baron.projectView.model.TreeItem.ProductsFolder
import baron.projectView.model.TreeItem.SellerItem
import baron.projectView.model.TreeItem.WarningLeaf
import baron.projectView.model.TreeItem.YearFolder
import baron.usages.UsageGroup
import baron.util.NaturalOrder
import baron.util.PolishOrder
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
        ): List<FileNode> =
            calendar(invoices, { it.date }, compareByDescending(NaturalOrder, name), { it }, leaf)

        fun costNodes(costs: List<CostRow>): List<FileNode> =
            calendar(
                costs,
                { it.date },
                compareByDescending(NaturalOrder, CostRow::title),
                ::CostFolder
            ) { FileNode(CostTab(it.uuid), CostLeaf(it)) }

        fun goodNodes(goods: List<Good>, sellers: Map<String, String>): List<FileNode> =
            goods.groupBy { it.product.seller }
                .map { (seller, sold) ->
                    FileNode(
                        SellerFolder(seller),
                        SellerItem(sellers[seller] ?: seller, sold.sumOf { it.purchases }),
                        sold.sortedWith(compareByDescending<Good> { it.purchases }.thenBy(PolishOrder) { it.name })
                            .map { FileNode(it.product, GoodLeaf(it)) }
                    )
                }
                .sortedWith(
                    compareByDescending<FileNode> { (it.item as SellerItem).purchases }
                        .thenBy(PolishOrder) { (it.item as SellerItem).name }
                )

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

        private fun <T> calendar(
            rows: List<T>,
            date: (T) -> String,
            order: Comparator<T>,
            folder: (String) -> Any,
            leaf: (T) -> FileNode
        ): List<FileNode> {
            val days = rows.groupBy(date)
                .toSortedMap(reverseOrder())
                .mapValues { (_, onDay) ->
                    onDay.sortedWith(order)
                        .map(leaf)
                }
            return days.entries.groupBy { it.key.take(YEAR_LENGTH) }
                .map { (year, inYear) ->
                    FileNode(
                        folder(year),
                        YearFolder(year),
                        inYear.groupBy { it.key.take(MONTH_LENGTH) }
                            .map { (month, inMonth) ->
                                FileNode(
                                    folder(month),
                                    MonthFolder(month),
                                    inMonth.map { (date, onDay) -> FileNode(folder(date), DayFolder(date), onDay) })
                            })
                }
        }
    }
}
