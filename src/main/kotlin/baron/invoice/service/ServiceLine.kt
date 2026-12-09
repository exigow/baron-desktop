package baron.invoice.service

import kotlinx.serialization.Serializable

@Serializable
data class ServiceLine(
    val name: String,
    val quantity: Double,
    val unit: String,
    val unitNet: Long,
    val gross: Long,
    val taxSymbol: String,
    val shop: String = ""
) {
    companion object {
        fun serviceKey(name: String) =
            name.trim()
                .lowercase()

        fun unitStem(unit: String) =
            unit.trim()
                .trimEnd('.')
                .lowercase()
    }
}
