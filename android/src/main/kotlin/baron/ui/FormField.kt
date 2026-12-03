package baron.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import baron.completion.lookup.LookupElement
import baron.warnings.QuickFix
import baron.warnings.Severity
import baron.warnings.Warning

@Composable
fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    numeric: Boolean = false,
    singleLine: Boolean = true,
    warnings: List<Warning> = emptyList(),
    onFix: (QuickFix) -> Unit = {},
    suggestions: ((String) -> List<LookupElement>)? = null,
    onPick: (LookupElement) -> Unit = {},
    trailingIcon: @Composable (() -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf(false) }
    Column(modifier) {
        OutlinedTextField(
            value,
            {
                typed = true
                onValueChange(it)
            },
            Modifier.fillMaxWidth()
                .onFocusChanged {
                    focused = it.isFocused
                    if (!it.isFocused) typed = false
                }
                .testTag(tag),
            enabled = enabled,
            label = { Text(label, maxLines = 1) },
            trailingIcon = trailingIcon,
            isError = warnings.any { it.severity == Severity.Error },
            keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text),
            singleLine = singleLine
        )
        if (warnings.isNotEmpty()) FieldWarnings(warnings, onFix)
        val completing = enabled && focused && (typed || value.isEmpty())
        val offered = if (suggestions != null && completing) suggestions(value) else emptyList()
        if (offered.isNotEmpty()) {
            SuggestionList(offered, {
                typed = false
                onPick(it)
            })
        }
    }
}
