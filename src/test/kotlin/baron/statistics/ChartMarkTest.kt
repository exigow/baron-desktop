package baron.statistics

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals

class ChartMarkTest {
    @Test
    fun `groups the thousands of a value`() {
        assertEquals("12 345.78", text("12345.78"))
        assertEquals("1 234 567.00", text("1234567"))
        assertEquals("20.35", text("20.345"))
        assertEquals("0.04", text("0.035"))
    }

    @Test
    fun `keeps the sign of a value taken back`() {
        assertEquals("-1 500.25", text("-1500.25"))
        assertEquals("-0.50", text("-0.5"))
    }

    private fun text(value: String): String =
        ChartMark.of(Rect.Zero, BigDecimal(value), Color.Black, 0) { emptyList() }.text
}
