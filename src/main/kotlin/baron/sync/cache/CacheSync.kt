package baron.sync.cache

import baron.infakt.InfaktApi.fetchClients
import baron.infakt.InfaktApi.fetchInvoices
import baron.infakt.InfaktApi.fetchProducts
import baron.infakt.InfaktIds.exists
import baron.infakt.InfaktIds.fetchCount
import baron.infakt.InfaktIds.fetchIds
import baron.infakt.InfaktKeys.apiKey
import baron.infakt.error.NoApiKeyError
import baron.sync.SyncProgress
import org.slf4j.LoggerFactory
import java.nio.file.Path
import java.time.Duration
import java.time.OffsetDateTime
import java.time.temporal.ChronoUnit
import kotlin.time.TimeSource

class CacheSync(
    private val file: Path
) {
    fun syncFromApi(onPercent: (Int) -> Unit = {}, onProgress: (CacheContents) -> Unit = {}): CacheContents =
        runCatching { fetchToCache(onPercent, onProgress) }.onFailure {
            if (it is InterruptedException || Thread.currentThread().isInterrupted) {
                LOG.info("Synchronization interrupted")
            } else if (it is NoApiKeyError) {
                LOG.info("Synchronization skipped, no API key")
            } else {
                LOG.warn("Synchronization failed", it)
            }
        }
            .getOrThrow()

    fun checkDeletions(reconcile: Reconcile): CacheContents? =
        Cache.open(file)
            .use { cache ->
                if (!(reconcile.forced || reconcileDue(cache))) return null
                val started = TimeSource.Monotonic.markNow()
                val startedAt = startedAt()
                LOG.info(
                    "Checking deletions in inFakt, last checked {}, forced: {}", cache.meta.lastReconcile() ?: "never",
                    reconcile.forced
                )
                runCatching {
                    val kept = deleteMissing(cache, reconcile.unsent) ?: return null
                    reconcile.onKept(kept)
                    cache.meta.setLastReconcile(startedAt)
                    LOG.info("Deletions in inFakt checked in {} s", started.elapsedNow().inWholeSeconds)
                    cache.contents()
                }.onFailure {
                    if (it is InterruptedException || Thread.currentThread().isInterrupted) {
                        LOG.info("Check of deletions in inFakt interrupted")
                    } else {
                        LOG.warn("Deletions in inFakt not checked", it)
                    }
                }
                    .getOrThrow()
            }

    fun contents(): CacheContents =
        Cache.open(file)
            .use { it.contents() }

    fun switchAccount(account: String?, previous: () -> String?): Boolean =
        Cache.open(file)
            .use { cache ->
                val known = cache.meta.account() ?: previous()
                if (account != null && account == known) {
                    cache.meta.setAccount(account)
                    return false
                }
                LOG.info("The key is not known to be of the cached account, everything will be synchronized")
                cache.meta.switchAccount(account)
                true
            }

    private fun fetchToCache(onPercent: (Int) -> Unit, onProgress: (CacheContents) -> Unit): CacheContents {
        apiKey()
        return Cache.open(file)
            .use { cache ->
                val started = TimeSource.Monotonic.markNow()
                val startedAt = startedAt()
                val since = cache.meta.lastSync()
                LOG.info("Synchronization started, changes since {}", since ?: "the beginning")
                val clientsSince = cache.meta.lastClientSync()
                val importedAt = cache.now()
                val progress = if (since == null) SyncProgress(cache.contents(), onProgress) else null
                var invoices = 0
                var total = 0
                var paged = false
                for (page in fetchInvoices(since) { total = it }) {
                    cache.writer.upsert(page)
                    progress?.invoices(page)
                    invoices += page.size
                    paged = paged || total > page.size
                    if (paged) onPercent((invoices * PERCENT / total).coerceAtMost(PERCENT))
                }
                if (paged) onPercent(PERCENT)
                LOG.info("{} invoices updated, fetching products", invoices)
                var products = 0
                for (page in fetchProducts(since)) {
                    cache.writer.upsertProducts(page)
                    progress?.products(page)
                    products += page.size
                }
                LOG.info(
                    "{} products updated, fetching clients changed since {}", products, clientsSince ?: "the beginning"
                )
                var clients = 0
                for (page in fetchClients(clientsSince)) {
                    cache.writer.upsertClients(page)
                    progress?.clients(page)
                    clients += page.size
                }
                LOG.info("{} clients updated", clients)
                if (since == null) cache.writer.deleteSyncedBefore(importedAt)
                cache.meta.setLastSync(startedAt)
                cache.meta.setLastClientSync(startedAt)
                if (since == null) cache.meta.setLastReconcile(startedAt)
                LOG.info(
                    "Synchronization finished in {} s, {} updates", started.elapsedNow().inWholeSeconds,
                    invoices + products + clients
                )
                cache.contents()
            }
    }

    private fun reconcileDue(cache: Cache): Boolean {
        val last = cache.meta.lastReconcile()
            ?.let { runCatching { OffsetDateTime.parse(it) }.getOrNull() }
        return last == null || last.plus(RECONCILE_INTERVAL) < OffsetDateTime.now()
    }

    private fun startedAt(): String =
        OffsetDateTime.now()
            .minusMinutes(1)
            .truncatedTo(ChronoUnit.SECONDS)
            .toString()

    private fun deleteMissing(cache: Cache, unsent: RowIds): RowIds? {
        val reconcile = CacheReconcile(cache)
        val invoices = deleteMissing(reconcile, Cache.INVOICES, unsent.invoices)
        val products = deleteMissing(reconcile, Cache.PRODUCTS, unsent.products)
        val clients = deleteMissing(reconcile, Cache.CLIENTS, unsent.clients)
        return if (invoices == null || products == null || clients == null) null
        else RowIds(invoices = invoices, products = products, clients = clients)
    }

    private fun deleteMissing(reconcile: CacheReconcile, table: String, unsent: Set<Long>): Set<Long>? =
        reconcile.deleteMissing(table, unsent, { fetchCount(table) }, { fetchIds(table) }) { exists(table, it) }

    companion object {
        private val RECONCILE_INTERVAL = Duration.ofHours(1)
        private const val PERCENT = 100
        private val LOG = LoggerFactory.getLogger(CacheSync::class.java)
    }
}
