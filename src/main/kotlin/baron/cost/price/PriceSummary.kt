package baron.cost.price

import baron.text.Currencies
import java.math.MathContext
import java.time.LocalDate
import java.time.YearMonth

data class PriceSummary(
    val target: PriceTarget,
    val points: List<PricePoint>
) {
    val unit get() = "${Currencies.sign(target.product.currency)}/${target.product.unit}"

    companion object {
        // important detail: a month's price is what was paid for a unit, its net spend over its quantity,
        // important detail: so a big delivery weighs more than a top-up and a correction moves the month it is in
        fun of(purchases: List<Purchase>, target: PriceTarget): PriceSummary? {
            val points = purchases.filter { it.product == target.product }
                .mapNotNull { purchase ->
                    runCatching { YearMonth.from(LocalDate.parse(purchase.date)) }.getOrNull()
                        ?.let { it to purchase }
                }
                .groupBy({ it.first }, { it.second })
                .toSortedMap()
                .mapNotNull { (month, bought) ->
                    val quantity = bought.sumOf { it.quantity }
                    val costs = bought.map { it.cost }
                        .filter { it.isNotEmpty() }
                        .distinct()
                    if (quantity.signum() <= 0) null
                    else PricePoint(month, bought.sumOf { it.net }.divide(quantity, MathContext.DECIMAL64), costs)
                }
            return PriceSummary(target, points).takeIf { points.isNotEmpty() }
        }
    }
}
