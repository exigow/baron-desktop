package baron.settings

import baron.toolWindow.ToolWindow
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsStateTest {
    @Test
    fun `gives a new tool window its defaults and keeps the saved choices`() {
        val saved = SettingsState(
            deepFilter = setOf(ToolWindow.Clients),
            hiddenCounts = emptySet(),
            sortByCount = setOf(ToolWindow.Products)
        )
        val migrated = saved.withNewToolWindows()
        assertEquals(setOf(ToolWindow.Clients, ToolWindow.Costs, ToolWindow.Goods), migrated.deepFilter)
        assertEquals(setOf(ToolWindow.Costs), migrated.hiddenCounts)
        assertEquals(setOf(ToolWindow.Products), migrated.sortByCount)
        assertEquals(ToolWindow.entries.toSet(), migrated.knownToolWindows)
    }

    @Test
    fun `leaves the choices made for a known tool window`() {
        val saved = SettingsState(deepFilter = emptySet(), knownToolWindows = ToolWindow.entries.toSet())
        assertEquals(saved, saved.withNewToolWindows())
    }

    @Test
    fun `checks for updates with the settings saved before the choice existed`() {
        val saved = Json.decodeFromString<SettingsState>("""{"uiScale": 125, "smartPaste": true}""")
        assertEquals(SettingsState(uiScale = 125, smartPaste = true, checkForUpdates = true), saved)
    }
}
