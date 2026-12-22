package baron.invoice

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import baron.completion.lookup.LookupElement
import baron.invoice.InvoiceText.DATES_ROW
import baron.invoice.InvoiceText.INVOICE_LINES
import baron.language.Language

object PaymentMethods {
    var language by mutableStateOf(Language.detect())
    private val CELL = INVOICE_LINES[DATES_ROW].indexOf(InvoiceField.PaymentMethod)

    fun label(method: String): String =
        known(method)?.label(language.strings) ?: method

    fun method(label: String): String {
        val typed = label.trim()
        val named = PaymentMethod.entries.firstOrNull { method ->
            Language.entries.any { method.label(it.strings).equals(typed, ignoreCase = true) }
        }
        return named?.value ?: typed
    }

    fun isOffered(cell: String, saved: String = ""): Boolean {
        val typed = method(cell)
        return typed.isEmpty() || typed == saved || known(typed) != null
    }

    fun methodCell(text: String): String =
        text.split('\n')
            .getOrElse(DATES_ROW) { "" }
            .split('\t')
            .getOrElse(CELL) { "" }
            .trim()

    fun relabeled(text: String, saved: String = ""): String {
        val lines = text.split('\n')
        val cells = lines.getOrNull(DATES_ROW)
            ?.split('\t')
            ?.takeIf { it.size >= CELL } ?: return text
        val dates = cells.take(CELL) + label(method(cells.getOrNull(CELL) ?: saved)) + cells.drop(CELL + 1)
        return (lines.take(DATES_ROW) + dates.joinToString("\t") + lines.drop(DATES_ROW + 1)).joinToString("\n")
    }

    fun lookups(invoices: List<InvoiceRow>): List<LookupElement> =
        (PaymentMethod.entries.map { it.value } + invoices.map { it.paymentMethod }).filterNot { it.isBlank() }
            .distinct()
            .map { LookupElement(label(it)) }

    private fun known(method: String): PaymentMethod? =
        PaymentMethod.entries.firstOrNull { it.value == method }
}
