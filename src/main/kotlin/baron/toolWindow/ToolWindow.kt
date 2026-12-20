package baron.toolWindow

import androidx.compose.ui.input.key.Key
import baron.language.Strings
import baron.toolWindow.dock.DockSide
import baron.ui.BaronIcons
import com.intellij.platform.icons.IconDescriptor
import org.jetbrains.jewel.ui.icon.IconKey

enum class ToolWindow(
    val number: Int,
    val icon: IconKey,
    val side: DockSide,
    val secondary: Boolean,
    val shown: Boolean,
    val layered: IconDescriptor? = null
) {
    Invoices(
        number = 1,
        BaronIcons.Invoice,
        DockSide.Left,
        secondary = false,
        shown = true
    ),
    Costs(
        number = 7,
        BaronIcons.Invoice,
        DockSide.Left,
        secondary = false,
        shown = false,
        layered = BaronIcons.CostFile
    ),
    Clients(
        number = 2,
        BaronIcons.Client,
        DockSide.Bottom,
        secondary = false,
        shown = false
    ),
    Products(
        number = 3,
        BaronIcons.Product,
        DockSide.Bottom,
        secondary = false,
        shown = false
    ),
    Goods(
        number = 8,
        BaronIcons.Invoice,
        DockSide.Bottom,
        secondary = false,
        shown = false,
        layered = BaronIcons.CostFile
    ),
    Usages(
        number = 4,
        BaronIcons.ToolWindowUsages,
        DockSide.Bottom,
        secondary = false,
        shown = false
    ),
    Warnings(
        number = 5,
        BaronIcons.ToolWindowWarnings,
        DockSide.Bottom,
        secondary = false,
        shown = false
    ),
    Statistics(
        number = 6,
        BaronIcons.ToolWindowStatistics,
        DockSide.Bottom,
        secondary = false,
        shown = false
    );

    val key get() = NUMBER_KEYS[number]

    fun title(strings: Strings) =
        when (this) {
            Invoices -> strings.message("invoices.title")
            Costs -> strings.message("costs.title")
            Clients -> strings.message("clients.title")
            Products -> strings.message("products.title")
            Goods -> strings.message("goods.title")
            Usages -> strings.message("usages.title")
            Warnings -> strings.message("warnings.title")
            Statistics -> strings.message("statistics.title")
        }

    companion object {
        val NUMBER_KEYS =
            listOf(Key.Zero, Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine)
    }
}
