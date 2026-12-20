package baron.statistics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PriceScaleTest {
    @Test
    fun `fits the axis to the prices instead of starting at zero`() {
        val scale = PriceScale(listOf(18.9, 21.1), intervals = 4)
        assertEquals(listOf("18.00", "19.00", "20.00", "21.00", "22.00"), labels(scale))
        assertEquals(0.5f, scale.fraction(20.0), 0.001f)
    }

    @Test
    fun `draws an axis around a price that never changed`() {
        val scale = PriceScale(listOf(61.48, 61.48, 61.48), intervals = 4)
        assertEquals(listOf("58.00", "60.00", "62.00", "64.00", "66.00"), labels(scale))
        assertEquals(0.435f, scale.fraction(61.48), 0.001f)
    }

    @Test
    fun `keeps every price on the axis`() {
        val prices = listOf(0.01, 0.37, 3.97, 9.99, 61.48, 1234.5)
        for (low in prices) for (high in prices.filter { it >= low }) for (intervals in 2..12) {
            val scale = PriceScale(listOf(low, high), intervals)
            assertTrue(scale.ticks.size >= 2, "$low..$high in $intervals")
            assertTrue(scale.fraction(low) in -0.001f..1.001f, "$low..$high in $intervals")
            assertTrue(scale.fraction(high) in -0.001f..1.001f, "$low..$high in $intervals")
        }
    }

    @Test
    fun `never goes below zero`() {
        assertEquals(0.0, PriceScale(listOf(0.001, 0.004), intervals = 4).low)
        assertEquals(0.0, PriceScale(listOf(0.0), intervals = 4).low)
    }

    private fun labels(scale: PriceScale) =
        scale.ticks.map { "%.2f".format(it) }
}
