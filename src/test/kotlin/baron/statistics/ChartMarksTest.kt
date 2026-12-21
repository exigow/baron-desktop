package baron.statistics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChartMarksTest {
    private val marks = ChartMarks().apply {
        drawn = listOf(Rect(0f, 0f, 10f, 10f), Rect(8f, 0f, 18f, 10f), Rect(40f, 0f, 50f, 10f))
            .map { mark(it) }
    }

    @Test
    fun `finds the mark nearest sideways at any height`() {
        assertEquals(0, marks.at(Offset(2f, 5f), reach = 5f))
        assertEquals(0, marks.at(Offset(2f, 300f), reach = 5f))
        assertEquals(2, marks.at(Offset(36f, -80f), reach = 5f))
        assertEquals(2, marks.at(Offset(54f, 5f), reach = 5f))
        assertNull(marks.at(Offset(30f, 5f), reach = 5f))
    }

    @Test
    fun `tells stacked marks apart by the height of the pointer`() {
        val stacked = ChartMarks().apply {
            drawn = listOf(Rect(0f, 50f, 10f, 100f), Rect(0f, 0f, 10f, 50f)).map { mark(it, "month") }
        }
        assertEquals(0, stacked.at(Offset(5f, 80f), reach = 5f))
        assertEquals(1, stacked.at(Offset(5f, 20f), reach = 5f))
        assertEquals(1, stacked.at(Offset(5f, -40f), reach = 5f))
    }

    @Test
    fun `reaches a dot between two close ones`() {
        val close = ChartMarks().apply {
            drawn = listOf(100f, 103f, 106f).map { mark(Rect(0f, it - 10f, 20f, it + 10f), "month") }
        }
        assertEquals(listOf(0, 0, 1, 1, 2, 2), listOf(95f, 101f, 102f, 104f, 105f, 130f).map {
            close.at(Offset(10f, it), reach = 5f)
        })
    }

    @Test
    fun `keeps the place when the pointer only moves up or down`() {
        val apart = ChartMarks().apply {
            drawn = listOf(mark(Rect(0f, 0f, 10f, 10f)), mark(Rect(14f, 200f, 24f, 210f)))
        }
        for (y in listOf(-50f, 5f, 100f, 205f, 400f)) assertEquals(0, apart.at(Offset(11f, y), reach = 5f))
        for (y in listOf(-50f, 5f, 100f, 205f, 400f)) assertEquals(1, apart.at(Offset(13f, y), reach = 5f))
    }

    @Test
    fun `steps through the marks and stops at the ends`() {
        assertEquals(0, marks.next(null, forward = true))
        assertEquals(2, marks.next(null, forward = false))
        assertEquals(2, marks.next(1, forward = true))
        assertEquals(2, marks.next(2, forward = true))
        assertEquals(0, marks.next(0, forward = false))
        assertNull(ChartMarks().next(null, forward = true))
    }

    private fun mark(area: Rect, place: Any = area) =
        ChartMark(area, "", Color.Black, place, 0f) { emptyList() }
}
