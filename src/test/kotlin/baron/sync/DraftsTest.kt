package baron.sync

import baron.invoice.service.ServiceLine
import baron.product.ProductRow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DraftsTest {
    private val drafts = Drafts(
        products = listOf(product(-1, "Sandacz filet", "5"), product(-2, "Bez stawki", ""), product(-3, "", "23"))
    )

    @Test
    fun `finds a new product by the name of a service`() {
        assertEquals(-1, drafts.product(" sandacz FILET ")?.id)
        assertNull(drafts.product("Schab"))
    }

    @Test
    fun `leaves out products without a name or a tax rate`() {
        assertNull(drafts.product("Bez stawki"))
        assertEquals(-1, drafts.product("Sandacz filet")?.id)
    }

    private fun product(id: Long, name: String, taxSymbol: String) =
        ProductRow(id, ServiceLine(name, 0.0, "kg", 100, 0, taxSymbol))
}
