package baron

import androidx.compose.ui.geometry.Offset
import baron.language.Language
import baron.themes.ThemeChoice
import baron.toolWindow.ToolWindow
import baron.toolWindow.dock.DockSide
import org.jetbrains.jewel.foundation.GlobalColors
import org.jetbrains.jewel.intui.standalone.theme.light
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CustomizeUiTest : BaseUiTest() {
    @Test
    fun `customizes the tool windows, their docks, the theme, the UI scale and the language`() =
        tutorial {
            toggleToolWindow(ToolWindow.Warnings)
            val left = toolWindowSize(ToolWindow.Invoices)
            val bottom = toolWindowSize(ToolWindow.Warnings)
            resizeDock(DockSide.Left, by = Offset(-NARROWER, 0f))
            resizeDock(DockSide.Bottom, by = Offset(0f, SHORTER))
            assertEquals(left.width - NARROWER, toolWindowSize(ToolWindow.Invoices).width.toFloat(), TOLERANCE)
            assertEquals(bottom.height - SHORTER, toolWindowSize(ToolWindow.Warnings).height.toFloat(), TOLERANCE)

            toggleToolWindow(ToolWindow.Usages)
            assertTrue(isShown(ToolWindow.Usages))
            assertFalse(isShown(ToolWindow.Warnings))

            val resized = toolWindowSize(ToolWindow.Invoices)
            toggleToolWindow(ToolWindow.Invoices)
            toggleToolWindow(ToolWindow.Invoices)
            assertEquals(resized, toolWindowSize(ToolWindow.Invoices))

            val docked = toolWindowCenter(ToolWindow.Invoices)
            dockToolWindow(ToolWindow.Invoices, DockSide.Right)
            assertTrue(isShown(ToolWindow.Invoices))
            assertTrue(toolWindowCenter(ToolWindow.Invoices).x > docked.x + toolWindowSize(ToolWindow.Invoices).width)

            changeTheme(ThemeChoice.Light)
            assertEquals(GlobalColors.light().panelBackground, backgroundColor())

            val width = toolWindowSize(ToolWindow.Invoices).width
            changeUiScale(SCALE)
            assertEquals(width * SCALE / FULL_SCALE, toolWindowSize(ToolWindow.Invoices).width.toFloat(), TOLERANCE)

            assertEquals(1, shownCount(Language.Polish.strings.settingsMenu.text))
            changeLanguage(Language.English)
            assertEquals(1, shownCount(Language.English.strings.settingsMenu.text))
        }

    private companion object {
        const val NARROWER = 100f
        const val SHORTER = 120f
        const val TOLERANCE = 2f
        const val SCALE = 150
        const val FULL_SCALE = 100f
    }
}
