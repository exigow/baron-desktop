package baron.themes

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import java.util.Properties

// important detail: the values are the built-in colors of Jewel, exported from the desktop app when this one is built.
object ThemeColors {
    private const val HEX = 16
    private val exported = Properties().apply {
        ThemeColors::class.java.getResourceAsStream("/themes/colors.properties")
            .use(::load)
    }
    private val dark = scheme("dark", darkColorScheme())
    private val light = scheme("light", lightColorScheme())

    fun scheme(dark: Boolean): ColorScheme =
        if (dark) this.dark else light

    private fun scheme(theme: String, base: ColorScheme): ColorScheme {
        fun color(name: String) =
            Color(
                exported.getProperty("$theme.$name")
                    .toLong(HEX)
                    .toInt()
            )

        val panel = color("panelBackground")
        val raised = color("borders.normal")
        val border = color("borders.disabled")
        val text = color("text.normal")
        val accent = color("outlines.focused")
        val onAccent = Color.White
        return base.copy(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent,
            onPrimaryContainer = onAccent,
            secondary = accent,
            onSecondary = onAccent,
            secondaryContainer = border,
            onSecondaryContainer = text,
            tertiary = color("outlines.focusedWarning"),
            background = panel,
            onBackground = text,
            surface = panel,
            onSurface = text,
            surfaceVariant = raised,
            onSurfaceVariant = color("text.info"),
            surfaceContainerLowest = panel,
            surfaceContainerLow = raised,
            surfaceContainer = raised,
            surfaceContainerHigh = raised,
            surfaceContainerHighest = raised,
            inverseSurface = text,
            inverseOnSurface = panel,
            error = color("text.error"),
            onError = onAccent,
            outline = border,
            outlineVariant = border
        )
    }
}
