package baron.sync

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import baron.AppModel
import baron.language.Strings.Companion.LocalStrings
import baron.themes.SeverityColor
import baron.ui.Prompt
import baron.warnings.Severity

@Composable
fun SendPrompt(model: AppModel, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val invoices = model.edited
    var unchecked by remember { mutableStateOf(setOf<Long>()) }
    val checked = invoices.filter { it.id !in unchecked }
    val canSend = model.sync.hasApiKey && !model.sync.running
    Prompt(
        strings.message("send.prompt.title"),
        null,
        strings.message("send.prompt.confirm"),
        canSend && checked.isNotEmpty(),
        onConfirm = {
            onClose()
            model.sending.send(checked)
        },
        onCancel = onClose,
        modifier = modifier
    ) {
        Spacer(Modifier.height(8.dp))
        for (inv in invoices) {
            val found = model.warnings[inv.id].orEmpty()
            val errors = found.count { it.severity == Severity.Error }
            val warnings = found.size - errors
            val toggle = { unchecked = if (inv.id in unchecked) unchecked - inv.id else unchecked + inv.id }
            Row(
                Modifier.fillMaxWidth()
                    .clickable(onClick = toggle)
                    .testTag("send.row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(inv.id !in unchecked, { toggle() })
                Column {
                    Text(model.title(inv), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (errors > 0) {
                        Text(
                            strings.counted(
                                errors, "send.prompt.errors.one", "send.prompt.errors.many",
                                few = "send.prompt.errors.few"
                            ),
                            color = SeverityColor.of(Severity.Error),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (warnings > 0) {
                        Text(
                            strings.counted(
                                warnings, "send.prompt.warnings.one", "send.prompt.warnings.many",
                                few = "send.prompt.warnings.few"
                            ),
                            color = SeverityColor.of(Severity.Warning),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
