package baron.infakt.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class InfaktProductRequest(
    val name: String,
    val unit: String? = null,
    @SerialName("tax_symbol")
    val taxSymbol: String,
    @SerialName("unit_net_price")
    val unitNetPrice: Long,
    @SerialName("net_price")
    val netPrice: Long,
    @SerialName("tax_price")
    val taxPrice: Long,
    @SerialName("gross_price")
    val grossPrice: Long
)
