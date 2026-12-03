package baron.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import baron.client.ClientTab
import baron.product.ProductTab

class Navigation {
    var tab by mutableStateOf(HomeTab.Invoices)
    val stack = mutableStateListOf<Screen>()
    val current: Screen? get() = stack.lastOrNull()

    fun open(screen: Screen) {
        stack.remove(screen)
        stack += screen
    }

    fun openTab(tab: Any) =
        open(
            when (tab) {
                is ClientTab -> Screen.Client(tab.id)
                is ProductTab -> Screen.Product(tab.id)
                else -> Screen.Invoice(tab as Long)
            }
        )

    fun back(): Boolean =
        stack.removeLastOrNull() != null

    fun replace(old: Screen, new: Screen) {
        val at = stack.indexOf(old)
        if (at >= 0) stack[at] = new
    }

    fun close(screens: Collection<Screen>) {
        stack.removeAll(screens)
    }
}
