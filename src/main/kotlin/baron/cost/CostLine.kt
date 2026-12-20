package baron.cost

import java.math.BigDecimal

data class CostLine(
    val name: String,
    val index: String = "",
    val gtin: String = "",
    val unit: String = "",
    val quantity: BigDecimal? = null,
    val unitNet: BigDecimal? = null,
    val unitGross: BigDecimal? = null,
    val discount: BigDecimal? = null,
    val net: BigDecimal? = null,
    val gross: BigDecimal? = null,
    val vat: String = "",
    val before: Boolean = false
)
