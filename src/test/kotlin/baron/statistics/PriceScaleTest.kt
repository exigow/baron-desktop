package baron.statistics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PriceScaleTest {
    @Test
    fun `fits the axis to the prices instead of starting at zero`() {
        val scale = PriceScale(listOf(18.9, 21.1), intervals = 4)
        assertEquals(listOf("18", "19", "20", "21", "22"), labels(scale))
        assertEquals(0.5f, scale.fraction(20.0), 0.001f)
    }

    @Test
    fun `draws an axis around a price that never changed`() {
        val scale = PriceScale(listOf(61.48, 61.48, 61.48), intervals = 4)
        assertEquals(listOf("58", "60", "62", "64", "66"), labels(scale))
        assertEquals(0.435f, scale.fraction(61.48), 0.001f)
    }

    @Test
    fun `steps by halves and tenths rather than by fifths`() {
        assertEquals(listOf("13.0", "13.5", "14.0", "14.5", "15.0"), labels(PriceScale(listOf(13.1, 14.9), 9)))
        assertEquals(listOf("0.30", "0.35", "0.40", "0.45"), labels(PriceScale(listOf(0.31, 0.44), 7)))
        assertEquals(listOf("12", "14", "16", "18"), labels(PriceScale(listOf(12.5, 17.5), 3)))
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
        scale.labels
}
