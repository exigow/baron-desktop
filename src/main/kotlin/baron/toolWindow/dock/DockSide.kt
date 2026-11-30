package baron.toolWindow.dock

enum class DockSide {
    Left,
    Right,
    Bottom;

    val vertical get() = this != Bottom
}
