package baron.statistics

import baron.invoice.InvoiceRow
import java.time.YearMonth
import kotlin.math.roundToLong

data class IncomeSeries(
    val currency: String,
    val months: List<MonthlyIncome>
) {
    companion object {
        fun <T> seriesGroups(targets: List<T>): List<List<T>> =
            if (targets.size <= SeriesColors.SIZE) targets.map { listOf(it) }
            else targets.take(SeriesColors.SIZE - 1)
                .map { listOf(it) } + listOf(targets.drop(SeriesColors.SIZE - 1))

        fun clientIncome(invoices: List<InvoiceRow>, groups: List<Set<Long>>, until: YearMonth): List<IncomeSeries> =
            incomeSeries(invoices, groups.size, until) { inv ->
                groups.indexOfFirst { inv.clientData?.id in it }
                    .takeIf { it >= 0 }
                    ?.let { listOf(it to inv.net) }
                    .orEmpty()
            }

        fun productIncome(
            invoices: List<InvoiceRow>,
            groups: List<Set<String>>,
            until: YearMonth
        ): List<IncomeSeries> =
            incomeSeries(invoices, groups.size, until) { inv ->
                inv.services.mapNotNull { line ->
                    groups.indexOfFirst { line.name in it }
                        .takeIf { it >= 0 }
                        ?.let { it to (line.unitNet * line.quantity).roundToLong() }
                }
            }

        private fun incomeSeries(
            invoices: List<InvoiceRow>,
            groups: Int,
            until: YearMonth,
            parts: (InvoiceRow) -> List<Pair<Int, Long>>
        ): List<IncomeSeries> =
            invoices.filter { it.id >= 0 && !it.proforma }
                .flatMap { inv ->
                    val month = runCatching { YearMonth.parse(inv.month) }.getOrNull()
                    parts(inv).takeIf { month != null }
                        .orEmpty()
                        .map { (group, net) -> Triple(month!!, group, inv.currency to net) }
                }
                .groupBy { it.third.first }
                .entries.sortedByDescending { it.value.size }
                .map { (currency, dated) ->
                    val net = dated.groupBy({ it.first to it.second }, { it.third.second })
                        .mapValues { it.value.sum() }
                    val last = maxOf(dated.maxOf { it.first }, until)
                    IncomeSeries(
                        currency,
                        generateSequence(dated.minOf { it.first }) { it.plusMonths(1) }
                            .takeWhile { it <= last }
                            .map { month -> MonthlyIncome(month, (0 until groups).map { net[month to it] ?: 0 }) }
                            .toList()
                    )
                }
    }
}
