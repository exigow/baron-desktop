package baron.cost.price

import java.math.BigDecimal
import java.time.YearMonth

data class PricePoint(
    val month: YearMonth,
    val price: BigDecimal,
    val costs: List<String> = emptyList()
)
