package baron.toolWindow

import baron.ui.BaronIcons
import org.jetbrains.jewel.ui.icon.IconKey

object ToolWindowIcon {
    fun of(window: ToolWindow): IconKey =
        when (window) {
            ToolWindow.Invoices -> BaronIcons.Invoice
            ToolWindow.Clients -> BaronIcons.Client
            ToolWindow.Products -> BaronIcons.Product
            ToolWindow.Usages -> BaronIcons.ToolWindowUsages
            ToolWindow.Warnings -> BaronIcons.ToolWindowWarnings
            ToolWindow.Statistics -> BaronIcons.ToolWindowStatistics
        }
}
