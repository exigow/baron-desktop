package baron.sync

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import baron.invoice.InvoiceRow
import baron.language.Strings.Companion.LocalStrings
import baron.ui.Prompt
import baron.warnings.Severity
import baron.warnings.Warning
import org.jetbrains.jewel.foundation.theme.JewelTheme
import org.jetbrains.jewel.ui.component.CheckboxRow
import org.jetbrains.jewel.ui.component.Text

@Composable
fun SyncSavePrompt(
    invoices: List<InvoiceRow>,
    titleOf: (Any) -> String,
    problems: Map<Any, List<Warning>>,
    canSave: Boolean, onSave: (List<InvoiceRow>) -> Unit, onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var unchecked by remember { mutableStateOf(setOf<Any>()) }
    val checked = invoices.filter { it.id !in unchecked }
    val rows = invoices.map { it.id to titleOf(it.id) }
    fun counted(count: Int, kind: String): String? =
        count.takeIf { it > 0 }
            ?.let {
                strings.counted(it, "send.prompt.$kind.one", "send.prompt.$kind.many", few = "send.prompt.$kind.few")
            }
    Prompt(
        strings.message("send.prompt.title"), null, strings.message("send.prompt.confirm"),
        canSave && checked.isNotEmpty(), { onSave(checked) }, onCancel, modifier
    ) {
        Spacer(Modifier.height(8.dp))
        Column(
            Modifier.heightIn(max = 240.dp)
                .verticalScroll(rememberScrollState())
        ) {
            rows.forEach { (key, label) ->
                CheckboxRow(
                    checked = key !in unchecked,
                    onCheckedChange = { unchecked = if (it) unchecked - key else unchecked + key },
                    modifier = Modifier.fillMaxWidth()
                        .height(24.dp)
                ) {
                    val found = problems[key].orEmpty()
                    val errors = found.count { it.severity == Severity.Error }
                    val colors = JewelTheme.globalColors
                    Text(
                        buildAnnotatedString {
                            append(label)
                            counted(errors, "errors")?.let {
                                withStyle(SpanStyle(color = colors.text.error)) { append("  $it") }
                            }
                            counted(found.size - errors, "warnings")?.let {
                                withStyle(SpanStyle(color = colors.outlines.focusedWarning)) { append("  $it") }
                            }
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}
