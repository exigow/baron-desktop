package baron.cost.price

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PriceSummaryTest {
    private val fillet = CostProduct("5260001234", "index:382667", "kg", "PLN")
    private val target = PriceTarget(fillet, "Filet")
    private val wings = fillet.copy(code = "index:1")

    @Test
    fun `averages the price of a month by the bought quantity`() {
        val purchases = listOf(
            purchase("2026-10-03", "200", "3800"),
            purchase("2026-12-07", "5", "110"),
            purchase("2026-10-20", "5", "120"),
            Purchase(wings, "2026-12-07", BigDecimal("1"), BigDecimal("999"))
        )
        val points = PriceSummary.of(purchases, target)!!.points
        assertEquals(listOf("2026-10", "2026-12"), points.map { it.month.toString() })
        assertEquals(listOf("19.12", "22.00"), points.map { it.price.setScale(2, RoundingMode.HALF_UP).toString() })
    }

    @Test
    fun `remembers the costs behind a month`() {
        val purchases = listOf(
            purchase("2026-10-03", "10", "200").copy(cost = "a"),
            purchase("2026-10-20", "30", "720").copy(cost = "b"),
            purchase("2026-10-21", "1", "20").copy(cost = "a")
        )
        assertEquals(listOf("a", "b"), PriceSummary.of(purchases, target)!!.points.single().costs)
    }

    @Test
    fun `counts a correction into the month it was issued in`() {
        val purchases = listOf(
            purchase("2026-11-03", "10", "200"),
            purchase("2026-11-09", "-10", "-200"),
            purchase("2026-11-09", "10", "180")
        )
        assertEquals("18", plain(PriceSummary.of(purchases, target)!!.points.single().price))
    }

    @Test
    fun `has nothing to show for a product never bought`() {
        assertNull(PriceSummary.of(listOf(purchase("2026-10-03", "10", "200")), PriceTarget(wings, "x")))
        assertNull(PriceSummary.of(listOf(purchase("", "10", "200")), target))
        assertNull(PriceSummary.of(listOf(purchase("2026-10-03", "-10", "-200")), target))
    }

    private fun purchase(date: String, quantity: String, net: String) =
        Purchase(fillet, date, BigDecimal(quantity), BigDecimal(net))

    private fun plain(value: BigDecimal?) =
        value?.stripTrailingZeros()
            ?.toPlainString()
}
