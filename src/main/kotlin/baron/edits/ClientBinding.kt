package baron.edits

import kotlinx.serialization.Serializable

@Serializable
data class ClientBinding(
    val id: Long,
    val name: String
)
