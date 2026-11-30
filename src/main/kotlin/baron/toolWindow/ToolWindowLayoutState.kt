package baron.toolWindow

import baron.toolWindow.dock.DockSide
import kotlinx.serialization.Serializable

@Serializable
data class ToolWindowLayoutState(
    val windows: List<ToolWindowState> = emptyList(),
    val sizes: Map<DockSide, Float> = emptyMap(),
    val splits: Map<DockSide, Float> = emptyMap()
)
