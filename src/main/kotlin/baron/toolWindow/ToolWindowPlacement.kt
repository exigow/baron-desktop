package baron.toolWindow

import baron.toolWindow.dock.DockSide

data class ToolWindowPlacement(
    val window: ToolWindow,
    val side: DockSide,
    val secondary: Boolean
)
