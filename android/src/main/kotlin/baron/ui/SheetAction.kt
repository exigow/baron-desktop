package baron.ui

class SheetAction(
    val label: String,
    val tag: String,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)
