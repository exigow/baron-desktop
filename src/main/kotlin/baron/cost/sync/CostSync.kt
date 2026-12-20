package baron.cost.sync

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import baron.cost.CostRow
import baron.cost.ksef.KsefInvoice
import baron.cost.price.Purchase
import baron.infakt.error.InfaktApiError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.runInterruptible
import java.nio.file.Path
import java.time.Instant
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlin.time.toKotlinDuration

class CostSync(
    file: Path,
    cached: List<CostRow>,
    private val scope: CoroutineScope
) {
    var costs by mutableStateOf(cached)
        private set
    var itemsPausedUntil by mutableStateOf<Instant?>(null)
        private set
    private val cache = CostCacheSync(file)
    private val index = PurchaseIndex(file)
    private var job: Job? = null
    private var pausedUntil: TimeMark? = null

    fun syncChanges() {
        if (job?.isActive == true || pausedUntil?.hasNotPassedNow() == true) return
        job = scope.launch {
            val result = runCatching {
                runInterruptible(Dispatchers.IO) { cache.syncFromApi { fetched -> scope.launch { costs = fetched } } }
            }
            val paused = runCatching { runInterruptible(Dispatchers.IO) { cache.itemsPausedUntil() } }.getOrNull()
            ensureActive()
            itemsPausedUntil = paused
            result.onSuccess { costs = it }
                .onFailure(::pause)
        }
    }

    suspend fun items(cost: CostRow): KsefInvoice? {
        val items = runInterruptible(Dispatchers.IO) { cache.items(cost) }
        if (items != null && !cost.loaded) {
            costs = costs.map { if (it.uuid == cost.uuid) it.copy(loaded = true) else it }
        }
        return items
    }

    suspend fun purchases(): List<Purchase> =
        runInterruptible(Dispatchers.IO) { index.purchases() }

    fun stop(): Unit =
        runBlocking { job?.cancelAndJoin() }

    fun clear() {
        stop()
        cache.clear()
        scope.launch { costs = emptyList() }
    }

    private fun pause(e: Throwable) {
        if (e !is InfaktApiError || !e.rateLimited) return
        pausedUntil = TimeSource.Monotonic.markNow() + (e.retryAfter?.toKotlinDuration() ?: RATE_LIMIT_PAUSE)
    }

    companion object {
        val RATE_LIMIT_PAUSE = 10.minutes
    }
}
