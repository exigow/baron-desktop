package baron.settings

import baron.language.Language
import baron.themes.ThemeChoice
import baron.toolWindow.ToolWindow
import baron.warnings.Severity
import kotlinx.serialization.Serializable

@Serializable
data class SettingsState(
    val uiScale: Int = Settings.FULL_SCALE,
    val theme: ThemeChoice = ThemeChoice.Dark,
    val language: Language? = null,
    val disabledWarnings: Set<String> = emptySet(),
    val warningSeverities: Map<String, Severity> = emptyMap(),
    val defaultQuantity: Double? = DEFAULT_QUANTITY,
    val defaultPrice: Double? = DEFAULT_PRICE,
    val defaultNotes: String = "",
    val shops: Boolean = false,
    val smartPaste: Boolean = false,
    val checkForUpdates: Boolean = true,
    val deepFilter: Set<ToolWindow> = setOf(
        ToolWindow.Invoices,
        ToolWindow.Costs,
        ToolWindow.Clients,
        ToolWindow.Products,
        ToolWindow.Goods,
        ToolWindow.Usages
    ),
    val hiddenCounts: Set<ToolWindow> = setOf(ToolWindow.Invoices, ToolWindow.Costs),
    val sortByCount: Set<ToolWindow> = setOf(ToolWindow.Clients, ToolWindow.Products),
    val hiddenTreeActions: Set<String> = setOf(
        "Clients:ExpandSelected",
        "Clients:CollapseAll",
        "Products:ExpandSelected",
        "Products:CollapseAll"
    ),
    val knownToolWindows: Set<ToolWindow> = FIRST_TOOL_WINDOWS
) {
    fun withNewToolWindows(): SettingsState {
        val added = ToolWindow.entries.toSet() - knownToolWindows
        if (added.isEmpty()) return this
        val default = SettingsState()
        return copy(
            deepFilter = deepFilter + added.intersect(default.deepFilter),
            hiddenCounts = hiddenCounts + added.intersect(default.hiddenCounts),
            sortByCount = sortByCount + added.intersect(default.sortByCount),
            knownToolWindows = knownToolWindows + added
        )
    }

    companion object {
        val FIRST_TOOL_WINDOWS = setOf(
            ToolWindow.Invoices,
            ToolWindow.Clients,
            ToolWindow.Products,
            ToolWindow.Usages,
            ToolWindow.Warnings,
            ToolWindow.Statistics
        )
        const val DEFAULT_QUANTITY = 0.5
        const val DEFAULT_PRICE = 0.5
    }
}
