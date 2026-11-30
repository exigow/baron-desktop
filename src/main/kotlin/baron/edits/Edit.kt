package baron.edits

import kotlinx.serialization.Serializable

@Serializable
data class Edit(
    val text: String,
    val base: String,
    val client: ClientBinding? = null
)
