package baron.infakt.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class InfaktProduct(
    val id: Long,
    val name: String = "",
    val quantity: Double = 0.0,
    val unit: String = "",
    @SerialName("unit_net_price")
    val unitNetPrice: Long = 0,
    @SerialName("gross_price")
    val grossPrice: Long = 0,
    @SerialName("tax_symbol")
    val taxSymbol: String = ""
)
