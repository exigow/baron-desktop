package baron

import baron.client.ClientTab
import baron.cost.CostTab
import baron.product.ProductTab

object TabNames {
    fun tabName(tab: Any) =
        when (tab) {
            is ClientTab -> "c${tab.id}"
            is ProductTab -> "p${tab.id}"
            is CostTab -> "k${tab.uuid}"
            else -> tab.toString()
        }

    fun tabKey(name: String): Any? =
        when (name.firstOrNull()) {
            'c' -> name.drop(1)
                .toLongOrNull()
                ?.let(::ClientTab)

            'p' -> name.drop(1)
                .toLongOrNull()
                ?.let(::ProductTab)

            'k' -> CostTab(name.drop(1))

            else -> name.toLongOrNull()
        }
}
