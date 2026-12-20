package baron.cost

import baron.infakt.error.InfaktApiError
import baron.language.Strings
import baron.sync.error.SyncFailure.failure
import baron.util.Wait
import java.math.BigDecimal
import java.time.Instant

object CostText {
    val COST_LINES = listOf(
        listOf(CostField.Number),
        listOf(CostField.IssueDate, CostField.ReceivedDate, CostField.PaymentDate),
        listOf(CostField.Seller)
    )
    private const val MONEY_SCALE = 2
    private val BREAKS = Regex("[\\t\\n\\r]+")

    fun costText(cost: CostRow, items: CostItems, strings: Strings): String =
        (COST_LINES.map { line -> line.joinToString("\t") { plain(it.text(cost)) } } + itemLines(items, strings))
            .joinToString("\n")

    fun costBanners(cost: CostRow, items: CostItems, strings: Strings, now: Instant): List<String> {
        val frozen = strings.message(if (cost.ksef) "cost.frozen.ksef" else "cost.frozen")
        val status = when (items) {
            CostItems.Loading -> strings.message("cost.items.loading")
            is CostItems.Failed -> failed(items, strings, now)
            CostItems.Unavailable -> if (cost.ksef) strings.message("cost.items.unavailable") else null
            is CostItems.Loaded -> null
        }
        return listOfNotNull(frozen, status)
    }

    fun columns(items: CostItems): List<CostColumn> {
        val lines = (items as? CostItems.Loaded)?.invoice?.lines.orEmpty()
        return CostColumn.entries.filter { column ->
            when (column) {
                CostColumn.Name -> lines.isNotEmpty()
                CostColumn.Correction -> lines.any { it.before }
                else -> lines.any { column.text(it).isNotEmpty() }
            }
        }
    }

    fun itemLines(items: CostItems, strings: Strings): List<String> =
        when (items) {
            CostItems.Loading, CostItems.Unavailable, is CostItems.Failed -> emptyList()
            is CostItems.Loaded -> {
                val columns = columns(items)
                items.invoice.lines.map { line -> columns.joinToString("\t") { cell(it, line, strings) } }
                    .ifEmpty { listOf(strings.message("cost.items.empty")) }
            }
        }

    fun amount(value: BigDecimal?): String =
        value?.let { "%.${maxOf(it.scale(), MONEY_SCALE)}f".format(it) }
            .orEmpty()

    fun quantity(value: BigDecimal?): String =
        value?.stripTrailingZeros()
            ?.let { "%.${maxOf(it.scale(), 0)}f".format(it) }
            .orEmpty()

    private fun failed(items: CostItems.Failed, strings: Strings, now: Instant): String {
        val limited = (items.error as? InfaktApiError)?.rateLimited == true
        val wait = Wait.text(items.retryAt, now)
        return when {
            !limited -> strings.message("cost.items.failed", "reason" to plain(strings.failure(items.error)))
            items.retryAt == null -> strings.message("cost.items.rate.limited")
            wait == null -> strings.message("cost.items.rate.limited.now")
            else -> strings.message("cost.items.rate.limited.in", "wait" to wait)
        }
    }

    private fun cell(column: CostColumn, line: CostLine, strings: Strings): String =
        if (column != CostColumn.Correction) plain(column.text(line))
        else strings.message(if (line.before) "cost.item.correction.before" else "cost.item.correction.after")

    private fun plain(text: String) =
        text.replace(BREAKS, " ")
            .trim()
}
