package baron.toolWindow

import baron.toolWindow.dock.DockSide
import kotlin.test.Test
import kotlin.test.assertEquals

class ToolWindowLayoutTest {
    @Test
    fun `adds a new tool window to a saved layout`() {
        val saved = ToolWindowLayoutState(
            listOf(
                ToolWindowState(ToolWindow.Invoices, DockSide.Right, secondary = false, visible = true),
                ToolWindowState(ToolWindow.Clients, DockSide.Left, secondary = false, visible = true)
            )
        )
        val layout = ToolWindowLayout.decode(saved)
        assertEquals(
            listOf(ToolWindow.Clients, ToolWindow.Costs, ToolWindow.Products, ToolWindow.Goods),
            layout.group(DockSide.Left, secondary = false)
        )
        assertEquals(setOf(ToolWindow.Invoices, ToolWindow.Clients), layout.visible)
    }

    @Test
    fun `puts costs, products and goods next to invoices by default`() {
        val layout = ToolWindowLayout.decode(null)
        assertEquals(
            listOf(ToolWindow.Invoices, ToolWindow.Costs, ToolWindow.Products, ToolWindow.Goods),
            layout.group(DockSide.Left, secondary = false)
        )
        assertEquals(setOf(ToolWindow.Invoices), layout.visible)
    }
}
