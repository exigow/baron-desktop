package baron.infakt.model

import kotlinx.serialization.Serializable

@Serializable
class InfaktPage<T>(
    val entities: List<T>,
    val metainfo: InfaktMetainfo = InfaktMetainfo()
)
