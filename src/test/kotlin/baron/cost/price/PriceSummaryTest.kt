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
    fun `averages the price of a day by the bought quantity`() {
        val purchases = listOf(
            purchase("2026-10-03", "200", "3800"),
            purchase("2026-12-07", "5", "110"),
            purchase("2026-10-03", "5", "120"),
            purchase("2026-10-20", "5", "120"),
            Purchase(wings, "2026-12-07", BigDecimal("1"), BigDecimal("999"))
        )
        val points = PriceSummary.of(purchases, target)!!.points
        assertEquals(listOf("2026-10-03", "2026-10-20", "2026-12-07"), points.map { it.day.toString() })
        assertEquals(
            listOf("19.12", "24.00", "22.00"),
            points.map { it.price.setScale(2, RoundingMode.HALF_UP).toString() }
        )
    }

    @Test
    fun `remembers the costs behind a day`() {
        val purchases = listOf(
            purchase("2026-10-03", "10", "200").copy(cost = "a"),
            purchase("2026-10-03", "30", "720").copy(cost = "b"),
            purchase("2026-10-03", "1", "20").copy(cost = "a"),
            purchase("2026-10-04", "1", "20").copy(cost = "c")
        )
        val points = PriceSummary.of(purchases, target)!!.points
        assertEquals(listOf(listOf("a", "b"), listOf("c")), points.map { it.costs })
    }

    @Test
    fun `shows what a correction left on the day it was issued`() {
        val purchases = listOf(
            purchase("2026-11-03", "10", "200"),
            purchase("2026-11-09", "-10", "-200"),
            purchase("2026-11-09", "10", "180")
        )
        val points = PriceSummary.of(purchases, target)!!.points
        assertEquals(listOf("2026-11-03", "2026-11-09"), points.map { it.day.toString() })
        assertEquals(listOf("20", "18"), points.map { plain(it.price) })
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
