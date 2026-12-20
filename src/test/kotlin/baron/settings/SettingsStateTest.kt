package baron.settings

import baron.toolWindow.ToolWindow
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
}
