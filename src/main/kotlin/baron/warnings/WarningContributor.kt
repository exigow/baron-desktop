package baron.warnings

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import baron.client.ClientField
import baron.client.ClientMatch
import baron.client.ClientRow
import baron.invoice.InvoiceText.FIELD_LINES
import baron.invoice.InvoiceText.PRICE_COLUMN
import baron.invoice.price.PriceHistory
import baron.invoice.service.VatRates
import baron.language.Strings
import baron.text.CellText.cellRanges
import baron.warnings.SimilarNames.similarName
import java.time.LocalDate
import kotlin.math.roundToLong

interface WarningContributor<in C> {
    val name: String get() = javaClass.simpleName.removeSuffix("Warning")
    val severity: Severity get() = Severity.Warning

    fun label(strings: Strings): String

    fun description(strings: Strings): String

    fun warning(context: C): Warning?

    companion object {
        val INVOICE: List<WarningContributor<InvoiceContext>> = listOf(
            UnknownProductWarning,
            MissingPriceWarning,
            MissingVatWarning,
            LowerPriceWarning,
            UnchangedPriceWarning,
            UnknownClientWarning,
            AmbiguousClientWarning,
            DuplicateNumberWarning,
            PaymentTermWarning,
            UnknownPaymentMethodWarning
        )
        val CLIENT: List<WarningContributor<ClientContext>> = listOf(
            MissingTaxCodeWarning,
            MissingAddressWarning
        )
        val ALL: List<WarningContributor<*>> = (INVOICE + CLIENT).distinct()

        fun invoiceWarnings(
            text: String,
            products: Collection<String>,
            clients: Collection<String>,
            clientMatch: ClientMatch,
            client: ClientRow?,
            history: PriceHistory,
            vatRates: VatRates,
            issueDate: LocalDate,
            defaultQuantity: Double?,
            defaultPrice: Long?,
            taken: (String) -> Boolean,
            enabled: Map<WarningContributor<*>, Severity>
        ): List<Warning> {
            val contributors = INVOICE.filter { it in enabled }
            val known = products.toSet()
            val lines = text.split('\n')
            val starts = lines.runningFold(0) { at, line -> at + line.length + 1 }
            return lines.flatMapIndexed { row, line ->
                if (row == lines.lastIndex || line.substringBefore('\t')
                        .isBlank()
                ) return@flatMapIndexed emptyList()
                val context = InvoiceContext(
                    row,
                    starts[row],
                    line.split('\t'),
                    known,
                    clients,
                    clientMatch,
                    client,
                    history,
                    vatRates,
                    issueDate,
                    defaultQuantity,
                    defaultPrice,
                    taken
                )
                contributors.warnings(context, enabled)
            }
                .sortedBy { it.severity }
        }

        fun clientWarnings(text: String, enabled: Map<WarningContributor<*>, Severity>): List<Warning> {
            val context = ClientContext(text)
            return CLIENT.filter { it in enabled }
                .warnings(context, enabled)
        }

        private fun <C> List<WarningContributor<C>>.warnings(
            context: C,
            severities: Map<WarningContributor<*>, Severity>
        ) =
            mapNotNull { contributor ->
                contributor.warning(context)
                    ?.let {
                        Warning(it.row, it.range, it.message, it.fixes, contributor, severities.getValue(contributor))
                    }
            }
    }

    class InvoiceContext(
        val row: Int,
        val start: Int,
        val cells: List<String>,
        val products: Set<String>,
        val clients: Collection<String>,
        val clientMatch: ClientMatch,
        val client: ClientRow?,
        val history: PriceHistory,
        val vatRates: VatRates,
        val issueDate: LocalDate,
        val defaultQuantity: Double?,
        val defaultPrice: Long?,
        val taken: (String) -> Boolean
    ) {
        val name = cells.first()
        val product = name.takeIf { row >= FIELD_LINES }
        val price = cell(PRICE_COLUMN).trim()
            .replace(',', '.')
            .toDoubleOrNull()
            ?.let { (it * 100).roundToLong() }

        fun cell(column: Int) =
            cells.getOrNull(column)
                .orEmpty()

        fun range(column: Int): TextRange {
            val end = start + cells.sumOf { it.length + 1 } - 1
            val at = (start + cells.take(column)
                .sumOf { it.length + 1 }).coerceAtMost(end)
            return TextRange(at, at + cell(column).length)
        }

        fun warning(column: Int, fixes: List<QuickFix> = emptyList(), message: Strings.() -> String) =
            Warning(row, range(column), message, fixes)

        fun cellsFix(changed: Map<Int, String>): (String) -> TextFieldValue {
            val start = start
            val cells = cells
            return { text ->
                val line = cells.toMutableList()
                changed.forEach { (column, cell) ->
                    while (line.size <= column) line += ""
                    line[column] = cell
                }
                val end = start + cells.sumOf { it.length + 1 } - 1
                val caret = start + line.take(changed.keys.max() + 1)
                    .sumOf { it.length + 1 } - 1
                TextFieldValue(text.replaceRange(start, end, line.joinToString("\t")), TextRange(caret))
            }
        }

        fun unknownProductWarning(): Warning? {
            val name = product?.takeIf { it !in products } ?: return null
            val similar = similarName(name, products)
            return warning(0) {
                similar?.let { inspection.similarToProduct(it) } ?: message("warning.unknown.product.message")
            }
        }
    }

    class ClientContext(
        val text: String
    ) {
        private val cells = cellRanges(text)

        fun cell(field: ClientField) =
            cells.getOrNull(field.ordinal)
                ?.let { text.substring(it.start, it.end) }
                .orEmpty()

        fun warning(field: ClientField, message: Strings.() -> String): Warning {
            val range = cells[field.ordinal]
            return Warning(
                text.take(range.start)
                    .count { it == '\n' }, range, message
            )
        }
    }
}
