package baron.invoice

import baron.invoice.InvoiceText.QUANTITY_COLUMN
import baron.invoice.InvoiceText.SHOP_COLUMN
import baron.invoice.InvoiceText.UNIT_COLUMN
import baron.invoice.InvoiceText.invoiceClientOf
import baron.invoice.InvoiceText.serviceLines
import baron.util.PolishOrder
import java.time.format.DateTimeFormatter

object ShoppingList {
    val TITLE_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    fun groups(texts: List<String>, noShop: String): List<ShoppingGroup> =
        texts.flatMap { text ->
            val client = invoiceClientOf(text).trim()
            serviceLines(text).map { line -> line.split('\t').map { it.trim() } to client }
        }
            .filter { (cells) -> cells.first().isNotEmpty() }
            .groupBy { (cells) -> cells.getOrElse(SHOP_COLUMN) { "" } }
            .entries
            .sortedWith(compareBy<Map.Entry<String, *>> { it.key.isEmpty() }.thenBy(PolishOrder) { it.key })
            .map { group ->
                val items = group.value.map { (cells, client) ->
                    val amount = listOf(QUANTITY_COLUMN, UNIT_COLUMN).mapNotNull(cells::getOrNull)
                        .filter { it.isNotEmpty() }
                        .joinToString(" ")
                    ShoppingItem(cells.first(), amount, client)
                }
                ShoppingGroup(group.key.ifEmpty { noShop }, items)
            }
}
