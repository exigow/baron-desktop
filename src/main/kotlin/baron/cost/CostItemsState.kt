package baron.cost

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import baron.cost.ksef.KsefInvoice
import baron.infakt.error.InfaktApiError
import kotlinx.coroutines.CancellationException
import java.time.Instant

@Composable
fun costItems(cost: CostRow?, itemsOf: suspend (CostRow) -> KsefInvoice?): CostItems {
    val currentItemsOf by rememberUpdatedState(itemsOf)
    return key(cost?.uuid) {
        val items by produceState(if (cost?.ksef == true) CostItems.Loading else CostItems.Unavailable, cost) {
            if (cost?.ksef == true) value = try {
                currentItemsOf(cost)?.let(CostItems::Loaded) ?: CostItems.Unavailable
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                val wait = (e as? InfaktApiError)?.retryAfter
                CostItems.Failed(e, wait?.let { Instant.now().plus(it) })
            }
        }
        items
    }
}
