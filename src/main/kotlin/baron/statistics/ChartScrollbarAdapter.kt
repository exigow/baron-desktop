package baron.statistics

import androidx.compose.foundation.v2.ScrollbarAdapter

class ChartScrollbarAdapter(
    private val viewport: () -> ChartViewport,
    private val onScroll: (Float) -> Unit
) : ScrollbarAdapter {
    override val scrollOffset: Double get() = viewport().scroll.toDouble()
    override val contentSize: Double get() = viewport().content.toDouble()
    override val viewportSize: Double get() = viewport().width.toDouble()

    override suspend fun scrollTo(scrollOffset: Double) {
        onScroll(scrollOffset.toFloat())
    }
}
