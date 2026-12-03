package baron.edits

import baron.AppModel
import baron.client.ClientTab
import baron.navigation.Screen
import baron.product.ProductTab

class Rollback(
    private val model: AppModel
) {
    fun rollback(tabs: List<Any>) {
        val ids = tabs.filterIsInstance<Long>()
        model.edits.rollback(ids)
        model.newInvoices.discard(ids)
        val clients = tabs.filterIsInstance<ClientTab>()
            .map { it.id }
        model.clientEdits.rollback(clients)
        model.newClients.discard(clients)
        val products = tabs.filterIsInstance<ProductTab>()
            .map { it.id }
        model.productEdits.rollback(products)
        model.newProducts.discard(products)
        model.navigation.close(
            ids.filter { it < 0 }.map(Screen::Invoice) + clients.filter { it < 0 }.map(Screen::Client) +
                products.filter { it < 0 }.map(Screen::Product)
        )
    }

    fun hint(tab: Any): String =
        when (tab) {
            is ClientTab -> model.strings.prompts.rollbackClientHint(1, model.titleOf(tab))
            is ProductTab -> model.strings.prompts.rollbackProductHint(1, model.titleOf(tab))
            else -> model.strings.prompts.rollbackHint(1, model.titleOf(tab))
        }
}
