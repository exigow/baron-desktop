package baron.statistics

import baron.statistics.IncomeScale.Companion.intervals
import baron.statistics.IncomeScale.Companion.monthLabelStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IncomeScaleTest {
    @Test
    fun `rounds the axis to nice steps`() {
        val scale = IncomeScale(listOf(0, 123_456), intervals = 4)
        assertEquals(listOf(0L, 50_000L, 100_000L, 150_000L), scale.ticks)
        assertEquals(0.5f, scale.fraction(75_000))
    }

    @Test
    fun `keeps zero on the axis of negative months`() {
        val scale = IncomeScale(listOf(-1_500, 6_000), intervals = 4)
        assertEquals(listOf(-2_000L, 0L, 2_000L, 4_000L, 6_000L), scale.ticks)
    }

    @Test
    fun `never steps by less than a whole unit`() {
        assertEquals(listOf(0L, 100L), IncomeScale(listOf(0, 30), intervals = 4).ticks)
        assertEquals(listOf(0L, 100L), IncomeScale(emptyList(), intervals = 4).ticks)
    }

    @Test
    fun `draws more lines on a taller chart`() {
        assertEquals(2, intervals(height = 60f, spacing = 44f))
        assertEquals(6, intervals(height = 300f, spacing = 44f))
        assertEquals(12, intervals(height = 5_000f, spacing = 44f))
        assertEquals(listOf(0L, 100_000L, 200_000L), IncomeScale(listOf(0, 123_456), intervals = 2).ticks)
        assertEquals(20_000, IncomeScale(listOf(0, 123_456), intervals = 12).step)
    }

    @Test
    fun `thins out the month labels that do not fit`() {
        assertEquals(1, monthLabelStep(slot = 40f, label = 30f))
        assertEquals(3, monthLabelStep(slot = 12f, label = 30f))
        assertNull(monthLabelStep(slot = 2f, label = 30f))
    }
}
