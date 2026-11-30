package baron.toolWindow.dock

data class DockDropTarget(
    val side: DockSide,
    val secondary: Boolean,
    val index: Int
)
