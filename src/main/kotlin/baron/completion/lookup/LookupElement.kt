package baron.completion.lookup

import androidx.compose.ui.text.AnnotatedString
import baron.completion.InsertHandler

data class LookupElement(
    val lookupString: String,
    val tailText: String? = null,
    val typeText: String? = null,
    val infoText: AnnotatedString? = null,
    val priority: Double = 0.0,
    val insertHandler: InsertHandler? = null,
    val target: Any? = null
)
