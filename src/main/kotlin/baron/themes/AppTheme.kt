package baron.themes

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.FontHinting
import androidx.compose.ui.text.FontRasterizationSettings
import androidx.compose.ui.text.FontSmoothing
import androidx.compose.ui.text.PlatformParagraphStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.unit.sp
import baron.themes.ThemeChoice.Companion.currentTheme
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.intui.standalone.styling.dark
import org.jetbrains.jewel.intui.standalone.styling.light
import org.jetbrains.jewel.intui.standalone.theme.IntUiTheme
import org.jetbrains.jewel.intui.standalone.theme.createDefaultTextStyle
import org.jetbrains.jewel.intui.standalone.theme.createEditorTextStyle
import org.jetbrains.jewel.intui.standalone.theme.dark
import org.jetbrains.jewel.intui.standalone.theme.darkThemeDefinition
import org.jetbrains.jewel.intui.standalone.theme.light
import org.jetbrains.jewel.intui.standalone.theme.lightThemeDefinition
import org.jetbrains.jewel.ui.ComponentStyling

@OptIn(ExperimentalTextApi::class)
@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val dark = currentTheme.dark
    val subpixel = PlatformTextStyle(
        spanStyle = null,
        paragraphStyle = PlatformParagraphStyle(
            FontRasterizationSettings(
                smoothing = FontSmoothing.SubpixelAntiAlias,
                hinting = FontHinting.Slight,
                subpixelPositioning = true,
                autoHintingForced = false
            )
        )
    )
    val defaultTextStyle = JewelTheme.createDefaultTextStyle(platformStyle = subpixel)
    val editorTextStyle = JewelTheme.createEditorTextStyle(
        fontSize = 15.sp,
        lineHeight = (20).sp,
        platformStyle = subpixel
    )
    val definition =
        if (dark) JewelTheme.darkThemeDefinition(defaultTextStyle = defaultTextStyle, editorTextStyle = editorTextStyle)
        else JewelTheme.lightThemeDefinition(defaultTextStyle = defaultTextStyle, editorTextStyle = editorTextStyle)
    IntUiTheme(definition, if (dark) ComponentStyling.dark() else ComponentStyling.light(), content = content)
}
