package baron.cost.price

import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PriceSummaryTest {
    private val fillet = CostProduct("5260001234", "index:382667", "kg", "PLN")
    private val wings = fillet.copy(code = "index:1")

    @Test
    fun `puts a point at each day a product was bought`() {
        val purchases = listOf(
            purchase("2026-10-03", "10", "200"),
            purchase("2026-12-07", "5", "110"),
            purchase("2026-10-20", "30", "720"),
            Purchase(wings, "2026-12-07", BigDecimal("1"), BigDecimal("999"))
        )
        assertEquals(
            listOf("2026-10-03" to "20", "2026-10-20" to "24", "2026-12-07" to "22"),
            PriceSummary.of(purchases, fillet)!!.points.map { it.date.toString() to plain(it.price) }
        )
    }

    @Test
    fun `joins the purchases of a day into one point`() {
        val purchases = listOf(purchase("2026-10-03", "10", "200"), purchase("2026-10-03", "30", "720"))
        assertEquals("23", plain(PriceSummary.of(purchases, fillet)!!.points.single().price))
    }

    @Test
    fun `shows a corrected price as a new point`() {
        val purchases = listOf(
            purchase("2026-11-03", "10", "200"),
            purchase("2026-11-09", "-10", "-200"),
            purchase("2026-11-09", "10", "180")
        )
        assertEquals(
            listOf("2026-11-03" to "20", "2026-11-09" to "18"),
            PriceSummary.of(purchases, fillet)!!.points.map { it.date.toString() to plain(it.price) }
        )
    }

    @Test
    fun `has nothing to show for a product never bought`() {
        assertNull(PriceSummary.of(listOf(purchase("2026-10-03", "10", "200")), wings))
        assertNull(PriceSummary.of(listOf(purchase("", "10", "200")), fillet))
        assertNull(PriceSummary.of(listOf(purchase("2026-10-03", "-10", "-200")), fillet))
    }

    private fun purchase(date: String, quantity: String, net: String) =
        Purchase(fillet, date, BigDecimal(quantity), BigDecimal(net))

    private fun plain(value: BigDecimal?) =
        value?.stripTrailingZeros()
            ?.toPlainString()
}
