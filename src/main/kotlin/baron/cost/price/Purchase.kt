package baron.cost.price

import java.math.BigDecimal
import java.math.MathContext

data class Purchase(
    val product: CostProduct,
    val date: String,
    val quantity: BigDecimal,
    val net: BigDecimal,
    val name: String = "",
    val cost: String = ""
) {
    val bought get() = quantity.signum() > 0 && net.signum() >= 0
    val price: BigDecimal get() = net.divide(quantity, MathContext.DECIMAL64)
}
