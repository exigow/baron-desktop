package baron.infakt.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class InfaktClient(
    val id: Long,
    @SerialName("company_name")
    val companyName: String = "",
    @SerialName("first_name")
    val firstName: String = "",
    @SerialName("last_name")
    val lastName: String = "",
    val nip: String = "",
    val street: String = "",
    @SerialName("street_number")
    val streetNumber: String = "",
    @SerialName("flat_number")
    val flatNumber: String = "",
    @SerialName("postal_code")
    val postalCode: String = "",
    val city: String = "",
    val country: String = "",
    val note: String = "",
    val email: String = "",
    @SerialName("phone_number")
    val phoneNumber: String = "",
    @SerialName("days_to_payment")
    val daysToPayment: String = ""
)
