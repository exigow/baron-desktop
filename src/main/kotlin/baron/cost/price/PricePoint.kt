package baron.cost.price

import java.math.BigDecimal
import java.time.LocalDate

data class PricePoint(
    val day: LocalDate,
    val price: BigDecimal,
    val costs: List<String> = emptyList()
)
