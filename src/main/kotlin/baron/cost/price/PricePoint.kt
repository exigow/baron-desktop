package baron.cost.price

import java.math.BigDecimal
import java.time.LocalDate

data class PricePoint(
    val date: LocalDate,
    val price: BigDecimal
)
