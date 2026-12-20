package baron.cost

import baron.cost.ksef.KsefInvoice
import java.time.Instant

sealed interface CostItems {
    data object Loading : CostItems

    data object Unavailable : CostItems

    data class Loaded(val invoice: KsefInvoice) : CostItems

    data class Failed(
        val error: Throwable,
        val retryAt: Instant? = null
    ) : CostItems
}
