package baron.cost.price

import baron.text.Currencies
import java.math.MathContext
import java.time.LocalDate

data class PriceSummary(
    val target: PriceTarget,
    val points: List<PricePoint>
) {
    val unit get() = "${Currencies.sign(target.product.currency)}/${target.product.unit}"

    companion object {
        // important detail: a day's price is what was paid for a unit, its net spend over its quantity,
        // important detail: so a big delivery weighs more than a top-up, and a correction shows what it left
        // important detail: on the day it was issued, what it took back was never a price of that day
        fun of(purchases: List<Purchase>, target: PriceTarget): PriceSummary? {
            val points = purchases.filter { it.product == target.product && it.bought }
                .mapNotNull { purchase ->
                    runCatching { LocalDate.parse(purchase.date) }.getOrNull()
                        ?.let { it to purchase }
                }
                .groupBy({ it.first }, { it.second })
                .toSortedMap()
                .map { (day, bought) ->
                    val costs = bought.map { it.cost }
                        .filter { it.isNotEmpty() }
                        .distinct()
                    val quantity = bought.sumOf { it.quantity }
                    PricePoint(day, bought.sumOf { it.net }.divide(quantity, MathContext.DECIMAL64), costs)
                }
            return PriceSummary(target, points).takeIf { points.isNotEmpty() }
        }
    }
}
