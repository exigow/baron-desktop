package baron.infakt.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class InfaktClientRequest(
    @SerialName("company_name")
    val companyName: String,
    val nip: String? = null,
    val street: String? = null,
    @SerialName("street_number")
    val streetNumber: String? = null,
    @SerialName("flat_number")
    val flatNumber: String? = null,
    @SerialName("postal_code")
    val postalCode: String? = null,
    val city: String? = null,
    val country: String? = null,
    val note: String? = null,
    val email: String? = null,
    @SerialName("phone_number")
    val phoneNumber: String? = null,
    @SerialName("days_to_payment")
    val daysToPayment: Int? = null
)
