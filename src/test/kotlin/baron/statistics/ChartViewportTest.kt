package baron.statistics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChartViewportTest {
    private val fitted =
        ChartViewport(months = 100, width = 1000f, widest = 120f, zoomed = null, scrolled = 0f)

    @Test
    fun `fits every month until zoomed`() {
        assertEquals(10f, fitted.slot)
        assertEquals(0f, fitted.pan(by = 500f).scroll)
        assertEquals(0..99, fitted.visible)
    }

    @Test
    fun `zooms around the pointer`() {
        val zoomed = fitted.zoom(factor = 2f, at = 500f)
        assertEquals(20f, zoomed.slot)
        assertEquals(500f, zoomed.scroll)
        assertEquals(25..75, zoomed.visible)
    }

    @Test
    fun `keeps the zoom and the pan inside the chart`() {
        val zoomed = fitted.zoom(factor = 100f, at = 0f)
        assertEquals(120f, zoomed.slot)
        assertEquals(0f, zoomed.pan(by = -50f).scroll)
        assertEquals(11_000f, zoomed.pan(by = 1_000_000f).scroll)
        assertNull(zoomed.zoom(factor = 0.001f, at = 300f).zoomed)
    }

    @Test
    fun `spreads a few months over the whole chart`() {
        val few = ChartViewport(months = 4, width = 1000f, widest = 720f, zoomed = null, scrolled = 0f)
        assertEquals(250f, few.slot)
        assertEquals(0..3, few.visible)
        assertNull(few.zoomed)
        assertEquals(720f, few.zoom(factor = 100f, at = 0f).slot)
    }
}
