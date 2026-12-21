package baron.statistics

import java.time.YearMonth

data class MonthlyIncome(
    val month: YearMonth,
    val parts: List<Long>,
    val invoices: List<Set<Long>> = emptyList()
) {
    val net get() = parts.sum()
    val gained get() = parts.filter { it > 0 }.sum()
    val lost get() = parts.filter { it < 0 }.sum()
}
