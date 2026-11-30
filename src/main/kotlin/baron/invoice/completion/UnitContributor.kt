package baron.invoice.completion

import baron.completion.CompletionResult
import baron.invoice.completion.CompletionContributor.CompletionContext

object UnitContributor : CompletionContributor {
    override fun complete(context: CompletionContext, result: CompletionResult) {
        val product =
            context.products.filter { it.name.equals(context.service.trim(), ignoreCase = true) }
                .map { it.unit }
                .filterNot { it.isBlank() }
                .toSet()
        result.elements = result.elements.filter { it.lookupString in product }
            .ifEmpty { result.elements }
    }
}
