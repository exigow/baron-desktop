package baron.toolWindow.dock

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import baron.toolWindow.ToolWindow
import baron.toolWindow.ToolWindowLayout
import kotlin.math.hypot

class DockDrag {
    var area: LayoutCoordinates? = null
    val stripes = mutableMapOf<DockSide, LayoutCoordinates>()
    val buttons = mutableMapOf<ToolWindow, LayoutCoordinates>()
    var window by mutableStateOf<ToolWindow?>(null)
        private set
    var pointer by mutableStateOf(Offset.Zero)
        private set
    var target by mutableStateOf<DockDropTarget?>(null)
        private set

    fun bounds(of: LayoutCoordinates?): Rect? {
        val area = area?.takeIf { it.isAttached } ?: return null
        return of?.takeIf { it.isAttached }
            ?.let { area.localBoundingBoxOf(it, clipBounds = false) }
    }

    fun start(dragged: ToolWindow, from: LayoutCoordinates, at: Offset) {
        val area = area?.takeIf { it.isAttached && from.isAttached } ?: return
        window = dragged
        pointer = area.localPositionOf(from, at)
        target = null
    }

    fun move(from: LayoutCoordinates, at: Offset, layout: ToolWindowLayout) {
        val area = area?.takeIf { it.isAttached && from.isAttached } ?: return
        pointer = area.localPositionOf(from, at)
        target = targetAt(pointer, layout)
    }

    fun drop(layout: ToolWindowLayout) {
        val dragged = window
        val to = target
        cancel()
        if (dragged != null && to != null) layout.move(dragged, to)
    }

    fun cancel() {
        window = null
        target = null
    }

    fun markAt(layout: ToolWindowLayout): Float? {
        val to = target ?: return null
        val stripe = bounds(stripes[to.side])
        val group = (layout.group(to.side, to.secondary) - setOfNotNull(window)).mapNotNull { w -> bounds(buttons[w]) }
        fun start(r: Rect) =
            if (to.side.vertical) r.top else r.left

        fun end(r: Rect) =
            if (to.side.vertical) r.bottom else r.right
        return when {
            stripe == null -> null
            to.index < group.size -> start(group[to.index])
            group.isNotEmpty() -> end(group.last())
            to.secondary -> end(stripe)
            else -> start(stripe)
        }
    }

    private fun nearestStripe(p: Offset): Pair<DockSide, Rect>? {
        val size = area?.size ?: return null
        return DockSide.entries.mapNotNull { side -> bounds(stripes[side])?.let { side to it } }
            .map { (side, rect) -> Triple(side, rect, distance(p, rect)) }
            .filter { (side, _, d) ->
                d <= if (side.vertical) size.width * SIDE_STRIPE_REACH else size.height * BOTTOM_STRIPE_REACH
            }
            .minByOrNull { it.third }
            ?.let { it.first to it.second }
    }

    private fun targetAt(p: Offset, layout: ToolWindowLayout): DockDropTarget? {
        val (side, stripe) = nearestStripe(p) ?: return null
        fun along(o: Offset) =
            if (side.vertical) o.y else o.x

        val start = if (side.vertical) stripe.top else stripe.left
        val length = if (side.vertical) stripe.height else stripe.width
        val secondary = along(p) - start > length / 2
        val group = layout.group(side, secondary) - setOfNotNull(window)
        val index = group.count { w -> bounds(buttons[w])?.let { along(it.center) < along(p) } ?: false }
        return DockDropTarget(side, secondary, index)
    }

    private fun distance(p: Offset, r: Rect): Float {
        val dx = maxOf(r.left - p.x, 0f, p.x - r.right)
        val dy = maxOf(r.top - p.y, 0f, p.y - r.bottom)
        return hypot(dx, dy)
    }

    companion object {
        private const val SIDE_STRIPE_REACH = 0.25f
        private const val BOTTOM_STRIPE_REACH = 1f / 3
    }
}
