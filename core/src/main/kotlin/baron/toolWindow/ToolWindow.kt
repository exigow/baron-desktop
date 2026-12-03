package baron.toolWindow

import androidx.compose.ui.input.key.Key
import baron.language.Strings
import baron.toolWindow.dock.DockSide

enum class ToolWindow(
    val number: Int,
    val side: DockSide,
    val secondary: Boolean,
    val shown: Boolean
) {
    Invoices(
        number = 1,
        DockSide.Left,
        secondary = false,
        shown = true
    ),
    Clients(
        number = 2,
        DockSide.Bottom,
        secondary = false,
        shown = false
    ),
    Products(
        number = 3,
        DockSide.Bottom,
        secondary = false,
        shown = false
    ),
    Usages(
        number = 4,
        DockSide.Bottom,
        secondary = false,
        shown = false
    ),
    Warnings(
        number = 5,
        DockSide.Bottom,
        secondary = false,
        shown = false
    ),
    Statistics(
        number = 6,
        DockSide.Bottom,
        secondary = false,
        shown = false
    );

    val key get() = NUMBER_KEYS[number]

    fun title(strings: Strings) =
        when (this) {
            Invoices -> strings.message("invoices.title")
            Clients -> strings.message("clients.title")
            Products -> strings.message("products.title")
            Usages -> strings.message("usages.title")
            Warnings -> strings.message("warnings.title")
            Statistics -> strings.message("statistics.title")
        }

    companion object {
        val NUMBER_KEYS =
            listOf(Key.Zero, Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine)
    }
}
