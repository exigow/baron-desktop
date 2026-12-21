package baron.statistics

import androidx.compose.ui.geometry.Rect
import baron.statistics.ChartFrame.Companion.crisp
import baron.statistics.ChartFrame.Companion.crispWidth
import kotlin.test.Test
import kotlin.test.assertEquals

class ChartFrameTest {
    @Test
    fun `puts a day in the middle of its share of the month`() {
        val frame = ChartFrame(100f, 300f, 0f, 100f, 0..1, ChartAxis(emptyList(), emptyList(), null) { 0f })
        assertEquals(listOf(105f, 395f, 405f), listOf(0 to 1, 0 to 30, 1 to 1).map { (month, day) ->
            frame.x(month, day = day, days = 30)
        })
    }

    @Test
    fun `draws a thin line through the middle of a pixel`() {
        assertEquals(listOf(10.5f, 10.5f, 10.5f, 11.5f), listOf(10f, 10.49f, 10.99f, 11f).map(::crisp))
    }

    @Test
    fun `puts the edges of a shape on whole pixels`() {
        assertEquals(Rect(10f, 21f, 58f, 100f), crisp(Rect(10.4f, 20.6f, 58.3f, 99.5f)))
    }

    @Test
    fun `keeps a sliver a pixel tall and an outline a pixel wide`() {
        assertEquals(Rect(10f, 20f, 58f, 21f), crisp(Rect(10f, 20.2f, 58f, 20.4f)))
        assertEquals(listOf(1f, 1f, 2f, 3f), listOf(0.3f, 1.25f, 1.5f, 3f).map(::crispWidth))
    }
}
