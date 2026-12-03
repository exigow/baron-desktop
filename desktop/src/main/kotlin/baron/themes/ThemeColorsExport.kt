package baron.themes

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.jetbrains.jewel.foundation.GlobalColors
import org.jetbrains.jewel.intui.standalone.theme.dark
import org.jetbrains.jewel.intui.standalone.theme.light
import java.io.File

object ThemeColorsExport {
    @JvmStatic
    fun main(args: Array<String>) {
        val lines = colors("dark", GlobalColors.dark()) + colors("light", GlobalColors.light())
        File(args.single()).apply { parentFile.mkdirs() }
            .writeText(lines.joinToString("\n", postfix = "\n"))
    }

    private fun colors(theme: String, colors: GlobalColors): List<String> =
        mapOf(
            "panelBackground" to colors.panelBackground,
            "text.normal" to colors.text.normal,
            "text.selected" to colors.text.selected,
            "text.disabled" to colors.text.disabled,
            "text.info" to colors.text.info,
            "text.error" to colors.text.error,
            "borders.normal" to colors.borders.normal,
            "borders.focused" to colors.borders.focused,
            "borders.disabled" to colors.borders.disabled,
            "outlines.focused" to colors.outlines.focused,
            "outlines.focusedWarning" to colors.outlines.focusedWarning
        ).map { (name, color) -> "$theme.$name=${hex(color)}" }

    private fun hex(color: Color): String =
        "%08X".format(color.toArgb())
}
