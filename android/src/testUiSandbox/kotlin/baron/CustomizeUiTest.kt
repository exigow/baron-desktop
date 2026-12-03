package baron

import androidx.compose.ui.test.ExperimentalTestApi
import baron.language.Language
import baron.themes.ThemeChoice
import baron.themes.ThemeColors
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class CustomizeUiTest : BaseUiTest() {
    @Test
    fun `customizes the theme and the language`() =
        tutorial {
            openSettings()
            assertEquals(ThemeColors.scheme(dark = true).background, cornerColor())
            changeTheme(ThemeChoice.Light)
            assertEquals(ThemeColors.scheme(dark = false).background, cornerColor())

            assertEquals(1, shownCount(Language.Polish.strings.settingsMenu.text))
            changeLanguage(Language.English)
            assertEquals(1, shownCount(Language.English.strings.settingsMenu.text))
        }
}
