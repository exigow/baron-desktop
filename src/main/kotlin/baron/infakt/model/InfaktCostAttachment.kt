package baron.infakt.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class InfaktCostAttachment(
    @SerialName("file_name")
    val fileName: String = ""
)
