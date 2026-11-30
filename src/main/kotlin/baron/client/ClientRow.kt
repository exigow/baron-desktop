package baron.client

import kotlinx.serialization.Serializable

@Serializable
data class ClientRow(
    val id: Long,
    val name: String,
    val taxCode: String = "",
    val street: String = "",
    val streetNumber: String = "",
    val flatNumber: String = "",
    val postCode: String = "",
    val city: String = "",
    val country: String = "",
    val note: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val daysToPayment: String = ""
)
