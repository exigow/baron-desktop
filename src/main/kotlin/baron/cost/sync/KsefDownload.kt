package baron.cost.sync

import baron.infakt.error.InfaktApiError
import org.slf4j.LoggerFactory
import java.time.Duration
import java.time.Instant
import kotlin.time.TimeSource

class KsefDownload(
    private val cache: CostCache,
    private val onProgress: () -> Unit
) {
    // important detail: KSeF hands out 64 invoices an hour, and the pause has to outlive a restart
    fun run() {
        if (cache.meta.instant(PAUSED_UNTIL)?.isAfter(Instant.now()) == true) return
        val items = KsefItems(cache)
        var published = TimeSource.Monotonic.markNow()
        try {
            val pending = cache.costs()
                .filter { it.pending }
            for (cost in pending) {
                if (Thread.currentThread().isInterrupted) throw InterruptedException()
                Thread.sleep(PACE.toMillis())
                items.xml(cost)
                if (published.elapsedNow() < CostCacheSync.PUBLISH_INTERVAL) continue
                onProgress()
                published = TimeSource.Monotonic.markNow()
            }
            if (pending.isNotEmpty()) LOG.info("Items of {} costs fetched", pending.size)
        } catch (e: InfaktApiError) {
            if (!e.rateLimited) throw e
            val pause = e.retryAfter?.plus(MARGIN) ?: PAUSE
            cache.meta[PAUSED_UNTIL] = Instant.now()
                .plus(pause)
                .toString()
            LOG.info("Items of costs limited by KSeF, paused for {}", pause)
        }
    }

    companion object {
        const val PAUSED_UNTIL = "ksef_items_paused_until"
        val PACE: Duration = Duration.ofMillis(150)
        val PAUSE: Duration = Duration.ofMinutes(65)
        val MARGIN: Duration = Duration.ofMinutes(1)
        private val LOG = LoggerFactory.getLogger(KsefDownload::class.java)
    }
}
