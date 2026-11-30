package baron.infakt.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable
class InfaktError(
    val error: String? = null,
    val errors: JsonObject? = null
) {
    val details
        get() = errors?.values.orEmpty()
            .flatMap { it as? JsonArray ?: listOf(it) }
            .mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            .distinct()
}
