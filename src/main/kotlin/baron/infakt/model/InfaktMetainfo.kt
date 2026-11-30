package baron.infakt.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class InfaktMetainfo(
    @SerialName("total_count")
    val totalCount: Int = 0
)
