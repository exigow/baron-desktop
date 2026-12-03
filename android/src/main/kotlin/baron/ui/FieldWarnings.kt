package baron.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import baron.language.Strings.Companion.LocalStrings
import baron.themes.SeverityColor
import baron.warnings.QuickFix
import baron.warnings.Warning

@Composable
fun FieldWarnings(warnings: List<Warning>, onFix: (QuickFix) -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    Column(modifier.padding(start = 16.dp, top = 4.dp)) {
        for (warning in warnings) {
            Text(
                warning.message(strings),
                Modifier.testTag("field.warning"),
                color = SeverityColor.of(warning.severity),
                style = MaterialTheme.typography.bodySmall
            )
            for (fix in warning.fixes) {
                TextButton({ onFix(fix) }, Modifier.testTag("field.fix")) { Text(fix.text(strings)) }
            }
        }
    }
}
