package baron.warnings

import androidx.compose.ui.text.TextRange
import baron.language.Strings

class Warning(
    val row: Int,
    val range: TextRange,
    val message: Strings.() -> String,
    val fixes: List<QuickFix> = emptyList(),
    val contributor: Any? = null,
    val severity: Severity = Severity.Warning
)
