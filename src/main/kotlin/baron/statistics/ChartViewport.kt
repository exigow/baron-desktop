package baron.statistics

import kotlin.math.max
import kotlin.math.min

class ChartViewport(
    private val months: Int,
    val width: Float,
    private val fit: Float,
    private val widest: Float,
    zoomed: Float?,
    scrolled: Float
) {
    val slot: Float
    val scroll: Float
    val zoomed: Float?
    val visible: IntRange
    val content get() = months * slot

    init {
        val base = min(width / months, fit)
        slot = (zoomed ?: base).coerceIn(base, max(base, widest))
        scroll = scrolled.coerceIn(0f, max(0f, months * slot - width))
        this.zoomed = slot.takeIf { it > base }
        visible = (scroll / slot).toInt()..min(months - 1, ((scroll + width) / slot).toInt())
    }

    fun zoom(factor: Float, at: Float): ChartViewport {
        val anchor = (scroll + at) / slot
        val next = ChartViewport(months, width, fit, widest, slot * factor, 0f)
        return ChartViewport(months, width, fit, widest, next.zoomed, anchor * next.slot - at)
    }

    fun pan(by: Float): ChartViewport =
        ChartViewport(months, width, fit, widest, zoomed, scroll + by)

    companion object {
        const val ZOOM_STEP = 1.2f
    }
}
