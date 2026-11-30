package baron.toolWindow

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import baron.toolWindow.ToolWindows.INITIAL_BOTTOM_DOCK
import baron.toolWindow.ToolWindows.INITIAL_DOCK
import baron.toolWindow.ToolWindows.INITIAL_SPLIT
import baron.toolWindow.dock.DockDropTarget
import baron.toolWindow.dock.DockSide

class ToolWindowLayout(
    placements: List<ToolWindowPlacement>,
    visible: Set<ToolWindow>,
    sizes: Map<DockSide, Dp>,
    splits: Map<DockSide, Float>
) {
    var placements by mutableStateOf(placements)
        private set
    var visible by mutableStateOf(visible)
        private set
    val sizes = mutableStateMapOf<DockSide, Dp>().apply { putAll(sizes) }
    val splits = mutableStateMapOf<DockSide, Float>().apply { putAll(splits) }
    var focused by mutableStateOf<ToolWindow?>(null)
    var focusRequest by mutableStateOf<ToolWindow?>(null)

    fun placement(window: ToolWindow) =
        placements.first { it.window == window }

    fun group(side: DockSide, secondary: Boolean) =
        placements.filter { it.side == side && it.secondary == secondary }
            .map { it.window }

    fun shown(side: DockSide, secondary: Boolean) =
        group(side, secondary).firstOrNull { it in visible }

    fun size(side: DockSide) =
        sizes[side] ?: if (side == DockSide.Bottom) INITIAL_BOTTOM_DOCK else INITIAL_DOCK

    fun split(side: DockSide) =
        splits[side] ?: INITIAL_SPLIT

    fun show(window: ToolWindow) {
        val at = placement(window)
        visible = visible - group(at.side, at.secondary).toSet() + window
    }

    fun hide(window: ToolWindow) {
        visible = visible - window
        if (focused == window) focused = null
    }

    fun activate(window: ToolWindow) {
        show(window)
        focusRequest = window
    }

    fun move(window: ToolWindow, to: DockDropTarget) {
        val rest = placements.filter { it.window != window }
        val group = rest.filter { it.side == to.side && it.secondary == to.secondary }
        val at = group.getOrNull(to.index)
            ?.let(rest::indexOf) ?: rest.size
        placements = rest.toMutableList()
            .apply { add(at, ToolWindowPlacement(window, to.side, to.secondary)) }
        if (window in visible) show(window)
    }

    fun reset() {
        placements = ToolWindow.entries.map { ToolWindowPlacement(it, it.side, it.secondary) }
        visible = placements.filter { it.window.shown }
            .distinctBy { it.side to it.secondary }
            .map { it.window }
            .toSet()
        if (focused !in visible) focused = null
        sizes.clear()
        splits.clear()
    }

    fun encode() =
        ToolWindowLayoutState(
            placements.map { ToolWindowState(it.window, it.side, it.secondary, it.window in visible) },
            sizes.mapValues { it.value.value },
            splits.toMap()
        )

    companion object {
        fun decode(saved: ToolWindowLayoutState?): ToolWindowLayout {
            val restored = saved?.windows.orEmpty()
                .mapNotNull { w ->
                    val window = w.window ?: return@mapNotNull null
                    ToolWindowPlacement(window, w.side ?: window.side, w.secondary ?: window.secondary) to
                        (w.visible ?: window.shown)
                }
                .distinctBy { it.first.window }
            val missing = ToolWindow.entries.filter { w -> restored.none { it.first.window == w } }
                .map { ToolWindowPlacement(it, it.side, it.secondary) to it.shown }
            val all = restored + missing
            val visible =
                all.filter { it.second }
                    .map { it.first }
                    .distinctBy { it.side to it.secondary }
                    .map { it.window }
                    .toSet()
            return ToolWindowLayout(
                all.map { it.first },
                visible,
                saved?.sizes.orEmpty()
                    .mapValues { it.value.dp },
                saved?.splits.orEmpty()
            )
        }
    }
}
