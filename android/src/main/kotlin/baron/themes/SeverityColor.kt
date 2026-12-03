package baron.themes

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import baron.warnings.Severity

object SeverityColor {
    @Composable
    fun of(severity: Severity): Color =
        when (severity) {
            Severity.Error -> MaterialTheme.colorScheme.error
            Severity.Warning -> MaterialTheme.colorScheme.tertiary
        }
}
