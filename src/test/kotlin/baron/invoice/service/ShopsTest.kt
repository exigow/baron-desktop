package baron.invoice.service

import baron.invoice.service.Shops.shopsOf
import baron.invoice.service.Shops.withShops
import kotlin.test.Test
import kotlin.test.assertEquals

class ShopsTest {
    private val text =
        "1\n\t\t\t\nJan\nSchab\t2\tkg\t28.90\t5\t\nKura\t1\tkg\t9.00\t5\t Drobiowy \nschab\t1\tkg\t28.90\t5\tMięsny\n"

    @Test
    fun `keeps the shops of rows by product name and its occurrence`() {
        assertEquals(mapOf("schab" to listOf("", "Mięsny"), "kura" to listOf("Drobiowy")), shopsOf(text))
    }

    @Test
    fun `puts the shops back on reordered rows`() {
        val rows = listOf("Kura", "Schab", "Dorsz", "Schab").map { ServiceLine(it, 1.0, "kg", 100, 0, "5") }
        assertEquals(listOf("Drobiowy", "", "", "Mięsny"), withShops(rows, shopsOf(text)).map { it.shop })
    }

    @Test
    fun `stores and joins the shops of a sent invoice`() {
        Shops.keep(7, text)
        val joined = Shops.joined(7, listOf(ServiceLine("Kura", 1.0, "kg", 900, 0, "5")))
        assertEquals("Drobiowy", joined.single().shop)
        Shops.keep(7, "1\n\t\t\t\nJan\nKura\t1\tkg\t9.00\t5\t\n")
        assertEquals("", Shops.joined(7, joined).single().shop)
    }

    @Test
    fun `forgets the shops when local data is deleted`() {
        Shops.keep(8, text)
        Shops.erase()
        assertEquals("", Shops.joined(8, listOf(ServiceLine("Kura", 1.0, "kg", 900, 0, "5"))).single().shop)
        Shops.keep(8, text)
        assertEquals("Drobiowy", Shops.joined(8, listOf(ServiceLine("Kura", 1.0, "kg", 900, 0, "5"))).single().shop)
    }
}
