package baron.infakt.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class InfaktInvoiceRequest(
    val number: String? = null,
    @SerialName("invoice_date")
    val invoiceDate: String? = null,
    @SerialName("sale_date")
    val saleDate: String? = null,
    @SerialName("payment_date")
    val paymentDate: String? = null,
    @SerialName("payment_method")
    val paymentMethod: String? = null,
    @SerialName("client_id")
    val clientId: Long? = null,
    val notes: String? = null,
    val kind: String? = null,
    val currency: String? = null,
    val services: List<InfaktServiceRequest>? = null
)
