package baron.infakt.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class InfaktCost(
    val uuid: String,
    val number: String = "",
    @SerialName("issue_date")
    val issueDate: String = "",
    @SerialName("received_date")
    val receivedDate: String = "",
    @SerialName("due_date")
    val dueDate: String = "",
    @SerialName("created_at")
    val createdAt: String = "",
    @SerialName("seller_name")
    val sellerName: String = "",
    @SerialName("seller_tax_code")
    val sellerTaxCode: String = "",
    val category: String = "",
    val source: String = "",
    val attachments: List<InfaktCostAttachment> = emptyList()
)
