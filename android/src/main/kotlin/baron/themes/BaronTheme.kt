package baron.themes

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun BaronTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ThemeColors.scheme(dark), content = content)
}
