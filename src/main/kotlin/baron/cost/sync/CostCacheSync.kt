package baron.cost.sync

import baron.cost.CostRow
import baron.cost.ksef.FaParser
import baron.cost.ksef.KsefInvoice
import baron.infakt.InfaktCosts
import baron.infakt.InfaktCosts.NEWEST
import baron.infakt.InfaktCosts.PAGE_SIZE
import baron.infakt.InfaktCosts.issuedSince
import baron.infakt.InfaktKeys.apiKey
import baron.infakt.error.NoApiKeyError
import baron.infakt.model.InfaktCost
import org.slf4j.LoggerFactory
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDate
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

class CostCacheSync(
    private val file: Path
) {
    fun syncFromApi(onProgress: (List<CostRow>) -> Unit = {}): List<CostRow> =
        runCatching { fetchToCache(onProgress) }.onFailure {
            if (it is InterruptedException || Thread.currentThread().isInterrupted) {
                LOG.info("Synchronization of costs interrupted")
            } else if (it is NoApiKeyError) {
                LOG.info("Synchronization of costs skipped, no API key")
            } else {
                LOG.warn("Synchronization of costs failed", it)
            }
        }
            .getOrThrow()

    fun costs(): List<CostRow> =
        CostCache.open(file)
            .use { it.costs() }

    fun itemsPausedUntil(): Instant? =
        CostCache.open(file)
            .use { it.meta.instant(KsefDownload.PAUSED_UNTIL) }

    fun items(cost: CostRow): KsefInvoice? =
        CostCache.open(file)
            .use { cache -> KsefItems(cache).xml(cost)?.let(FaParser::parse) }

    fun clear(): Unit =
        CostCache.open(file)
            .use { it.clear() }

    private fun fetchToCache(onProgress: (List<CostRow>) -> Unit): List<CostRow> {
        apiKey()
        return CostCache.open(file)
            .use { cache ->
                val today = LocalDate.now()
                cache.upsert(InfaktCosts.fetchCosts(NEWEST, 0))
                if (cache.meta[BACKFILLED] == null) backfill(cache, today, onProgress)
                else if (cache.meta[REFRESHED_ON] != today.toString()) refresh(cache, today)
                onProgress(cache.costs())
                KsefDownload(cache) { onProgress(cache.costs()) }.run()
                cache.costs()
            }
    }

    private fun backfill(cache: CostCache, today: LocalDate, onProgress: (List<CostRow>) -> Unit) {
        val resumed = cache.meta[BACKFILL_OFFSET]
            ?.toIntOrNull() ?: 0
        var offset = (resumed - PAGE_SIZE).coerceAtLeast(0)
        var published = TimeSource.Monotonic.markNow()
        LOG.info("Fetching all costs from {}", offset)
        do {
            val page = InfaktCosts.fetchCosts(NEWEST, offset)
            cache.upsert(page)
            offset += PAGE_SIZE
            cache.meta[BACKFILL_OFFSET] = offset.toString()
            if (published.elapsedNow() >= PUBLISH_INTERVAL) {
                onProgress(cache.costs())
                published = TimeSource.Monotonic.markNow()
            }
        } while (page.size == PAGE_SIZE)
        cache.meta[BACKFILLED] = today.toString()
        cache.meta[REFRESHED_ON] = today.toString()
    }

    private fun refresh(cache: CostCache, today: LocalDate) {
        val since = today.minusDays(REFRESH_DAYS)
        val issued = mutableListOf<InfaktCost>()
        do {
            val page = InfaktCosts.fetchCosts(issuedSince(since), issued.size)
            issued += page
        } while (page.size == PAGE_SIZE)
        cache.upsert(issued)
        if (issued.isNotEmpty()) cache.deleteMissing(since.toString(), issued.mapTo(HashSet()) { it.uuid })
        cache.meta[REFRESHED_ON] = today.toString()
        LOG.info("{} costs issued since {} refreshed", issued.size, since)
    }

    companion object {
        const val REFRESH_DAYS = 30L
        val PUBLISH_INTERVAL = 2.seconds
        private const val BACKFILLED = "costs_backfilled"
        private const val BACKFILL_OFFSET = "costs_backfill_offset"
        private const val REFRESHED_ON = "costs_refreshed_on"
        private val LOG = LoggerFactory.getLogger(CostCacheSync::class.java)
    }
}
