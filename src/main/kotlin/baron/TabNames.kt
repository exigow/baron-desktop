package baron

import baron.client.ClientTab
import baron.product.ProductTab

object TabNames {
    fun tabName(tab: Any) =
        when (tab) {
            is ClientTab -> "c${tab.id}"
            is ProductTab -> "p${tab.id}"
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

            else -> name.toLongOrNull()
        }
}
