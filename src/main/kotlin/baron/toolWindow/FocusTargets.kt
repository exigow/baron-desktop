package baron.toolWindow

import androidx.compose.ui.focus.FocusRequester

class FocusTargets {
    val tree = FocusRequester()
    val costs = FocusRequester()
    val clients = FocusRequester()
    val products = FocusRequester()
    val goods = FocusRequester()
    val usages = FocusRequester()
    val statistics = FocusRequester()
    val warnings = FocusRequester()
    val editor = FocusRequester()

    fun of(window: ToolWindow) =
        when (window) {
            ToolWindow.Invoices -> tree
            ToolWindow.Costs -> costs
            ToolWindow.Clients -> clients
            ToolWindow.Products -> products
            ToolWindow.Goods -> goods
            ToolWindow.Usages -> usages
            ToolWindow.Statistics -> statistics
            ToolWindow.Warnings -> warnings
        }
}
