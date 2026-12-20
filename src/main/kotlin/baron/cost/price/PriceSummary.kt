package baron.cost.price

import java.math.MathContext
import java.time.LocalDate

data class PriceSummary(
    val product: CostProduct,
    val points: List<PricePoint>
) {
    companion object {
        // important detail: the points leave out what a correction takes back, so a corrected price is a new point
        fun of(purchases: List<Purchase>, product: CostProduct): PriceSummary? {
            val points = purchases.filter { it.product == product && it.bought }
                .mapNotNull { purchase ->
                    runCatching { LocalDate.parse(purchase.date) }.getOrNull()
                        ?.let { it to purchase }
                }
                .groupBy({ it.first }, { it.second })
                .toSortedMap()
                .map { (date, day) ->
                    val quantity = day.sumOf { it.quantity }
                    PricePoint(date, day.sumOf { it.net }.divide(quantity, MathContext.DECIMAL64))
                }
            return PriceSummary(product, points).takeIf { points.isNotEmpty() }
        }
    }
}
