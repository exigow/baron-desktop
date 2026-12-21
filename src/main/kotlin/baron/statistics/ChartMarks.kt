package baron.statistics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.abs
import kotlin.math.max

class ChartMarks {
    var drawn: List<ChartMark> = emptyList()

    // important detail: the place is chosen sideways only, so moving the pointer up or down never changes it,
    // important detail: and the height only chooses among the marks of that place, the nearest centre of those
    // important detail: that overlap, or a dot between two close ones could never be reached
    fun at(position: Offset, reach: Float): Int? {
        val place = drawn.filter { beside(it.area, position.x) <= reach }
            .minByOrNull { beside(it.area, position.x) }?.place ?: return null
        return drawn.indices.filter { drawn[it].place == place }
            .minWithOrNull(
                compareBy<Int> { max(max(drawn[it].area.top - position.y, position.y - drawn[it].area.bottom), 0f) }
                    .thenBy { abs(drawn[it].area.center.y - position.y) }
            )
    }

    fun next(marked: Int?, forward: Boolean): Int? =
        when {
            drawn.isEmpty() -> null
            marked == null -> if (forward) 0 else drawn.lastIndex
            else -> (marked + if (forward) 1 else -1).coerceIn(drawn.indices)
        }

    private fun beside(area: Rect, x: Float): Float =
        max(max(area.left - x, x - area.right), 0f)
}
