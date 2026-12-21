package baron.statistics

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.round

class ChartFrame(
    val origin: Float,
    val slot: Float,
    val top: Float,
    val bottom: Float,
    val visible: IntRange,
    private val axis: ChartAxis
) {
    fun x(month: Int, part: Float = HALF): Float =
        origin + slot * (month + part)

    fun x(month: Int, day: Int, days: Int): Float =
        x(month, (day - HALF) / days)

    fun y(fraction: Float): Float =
        bottom - fraction * (bottom - top)

    fun y(value: Double): Float =
        y(axis.position(value))

    companion object {
        val OUTLINE = 1.dp
        private const val HALF = 0.5f

        // important detail: a thin line is sharp only through the middle of a pixel, and a shape only on its edges
        fun crisp(at: Float): Float =
            floor(at) + HALF

        fun crisp(area: Rect): Rect {
            val top = round(area.top)
            return Rect(round(area.left), top, round(area.right), max(round(area.bottom), top + 1))
        }

        fun crispWidth(width: Float): Float =
            max(round(width), 1f)
    }
}
