package baron

import baron.TabNames.tabKey
import baron.TabNames.tabName
import baron.client.ClientTab
import baron.cost.CostTab
import baron.product.ProductTab
import kotlin.test.Test
import kotlin.test.assertEquals

class TabNamesTest {
    @Test
    fun `reads back the name of every kind of tab`() {
        val tabs = listOf(7L, -1L, ClientTab(3), ProductTab(-2), CostTab("130e6dc4-911e-46bf-9a80-6ce01f6edcc1"))
        assertEquals(tabs, tabs.map { tabKey(tabName(it)) })
    }
}
