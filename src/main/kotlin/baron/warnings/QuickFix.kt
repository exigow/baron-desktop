package baron.warnings

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import baron.language.Strings

class QuickFix(
    val text: Strings.() -> String,
    val familyName: Strings.() -> String,
    val family: Any,
    private val fix: (String) -> TextFieldValue
) {
    fun applyFix(text: String) =
        fix(text)

    companion object {
        fun withFixAll(offered: List<QuickFix>, warnings: List<Warning>) =
            offered + offered.distinctBy { it.family }
                .mapNotNull { fixAll(it, warnings) }

        private fun fixAll(offered: QuickFix, warnings: List<Warning>): QuickFix? {
            val fixes = warnings.sortedByDescending { it.range.start }
                .mapNotNull { warning -> warning.fixes.firstOrNull { it.family == offered.family } }
            if (fixes.size < 2) return null
            val total = warnings.count { it.contributor == offered.family }
            return QuickFix(
                { inspection.fixAll(offered.familyName(this), fixes.size, total) },
                offered.familyName,
                offered.family
            ) { text ->
                var value = TextFieldValue(text)
                var passed = false
                for (fix in fixes) {
                    val fixed = fix.applyFix(value.text)
                    val caret =
                        if (passed) value.selection.end + fixed.text.length - value.text.length else fixed.selection.end
                    value = TextFieldValue(fixed.text, TextRange(caret))
                    if (fix === offered) passed = true
                }
                value
            }
        }
    }
}
