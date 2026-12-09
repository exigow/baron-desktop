package baron.invoice.completion

import androidx.compose.ui.text.AnnotatedString
import baron.completion.CompletionResult
import baron.invoice.completion.CompletionContributor.CompletionContext

object ShopContributor : CompletionContributor {
    override fun complete(context: CompletionContext, result: CompletionResult) {
        result.elements = result.elements.map { element ->
            val lastUsed = element.target as? String ?: return@map element
            element.copy(infoText = AnnotatedString(context.strings.dates.daysAgo(lastUsed, context.today)))
        }
    }
}
