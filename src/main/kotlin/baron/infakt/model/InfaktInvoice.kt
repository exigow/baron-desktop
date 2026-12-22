package baron.infakt.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class InfaktInvoice(
    val id: Long,
    val uuid: String? = null,
    val number: String? = null,
    @SerialName("invoice_date")
    val invoiceDate: String? = null,
    @SerialName("sale_date")
    val saleDate: String = "",
    val status: String? = null,
    @SerialName("payment_date")
    val paymentDate: String = "",
    @SerialName("payment_method")
    val paymentMethod: String = "",
    @SerialName("net_price")
    val netPrice: Long = 0,
    @SerialName("tax_price")
    val taxPrice: Long = 0,
    @SerialName("gross_price")
    val grossPrice: Long = 0,
    val currency: String? = null,
    val kind: String = "",
    val notes: String = "",
    val services: List<InfaktService> = emptyList(),
    @SerialName("ksef_number")
    val ksefNumber: String = "",
    @SerialName("client_id")
    val clientId: Long? = null,
    @SerialName("client_company_name")
    val clientCompanyName: String? = null,
    @SerialName("client_first_name")
    val clientFirstName: String = "",
    @SerialName("client_last_name")
    val clientLastName: String = "",
    @SerialName("client_tax_code")
    val clientTaxCode: String = "",
    @SerialName("client_street")
    val clientStreet: String = "",
    @SerialName("client_street_number")
    val clientStreetNumber: String = "",
    @SerialName("client_flat_number")
    val clientFlatNumber: String = "",
    @SerialName("client_post_code")
    val clientPostCode: String = "",
    @SerialName("client_city")
    val clientCity: String = "",
    @SerialName("client_country")
    val clientCountry: String = ""
)
