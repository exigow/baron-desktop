package baron.infakt.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class InfaktServiceRequest(
    val name: String,
    val quantity: Double? = null,
    val unit: String,
    @SerialName("unit_net_price")
    val unitNetPrice: Long? = null,
    @SerialName("gross_price")
    val grossPrice: Long? = null,
    @SerialName("tax_symbol")
    val taxSymbol: String
)
