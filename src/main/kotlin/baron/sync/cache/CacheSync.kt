package baron.sync.cache

import baron.infakt.InfaktApi.fetchClients
import baron.infakt.InfaktApi.fetchInvoices
import baron.infakt.InfaktApi.fetchProducts
import baron.infakt.InfaktIds.fetchClientIds
import baron.infakt.InfaktIds.fetchInvoiceIds
import baron.infakt.InfaktIds.fetchProductIds
import baron.infakt.InfaktKeys.apiKey
import baron.infakt.error.NoApiKeyError
import baron.sync.SyncProgress
import org.slf4j.LoggerFactory
import java.nio.file.Path
import java.time.Duration
import java.time.OffsetDateTime
import java.time.temporal.ChronoUnit

class CacheSync(
    private val file: Path
) {
    fun syncFromApi(
        onPercent: (Int) -> Unit = {}, onProgress: (CacheContents) -> Unit = {}, reconcile: Reconcile? = null
    ): CacheContents =
        runCatching { fetchToCache(onPercent, onProgress, reconcile) }.onFailure {
            if (it is InterruptedException || Thread.currentThread().isInterrupted) {
                LOG.info("Synchronization interrupted")
            } else if (it is NoApiKeyError) {
                LOG.info("Synchronization skipped, no API key")
            } else {
                LOG.warn("Synchronization failed", it)
            }
        }
            .getOrThrow()

    fun contents(): CacheContents =
        Cache.open(file)
            .use { it.contents() }

    fun switchAccount(account: String?, previous: () -> String?): Unit =
        Cache.open(file)
            .use { cache ->
                val known = cache.meta.account() ?: previous()
                if (account != null && account == known) return cache.meta.setAccount(account)
                LOG.info("The key is not known to be of the cached account, everything will be synchronized")
                cache.meta.switchAccount(account)
            }

    private fun fetchToCache(
        onPercent: (Int) -> Unit, onProgress: (CacheContents) -> Unit, reconcile: Reconcile?
    ): CacheContents {
        apiKey()
        return Cache.open(file)
            .use { cache ->
                val startedAt = OffsetDateTime.now()
                    .minusMinutes(1)
                    .truncatedTo(ChronoUnit.SECONDS)
                    .toString()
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
                var products = 0
                for (page in fetchProducts(since)) {
                    cache.writer.upsertProducts(page)
                    progress?.products(page)
                    products += page.size
                }
                var clients = 0
                for (page in fetchClients(clientsSince)) {
                    cache.writer.upsertClients(page)
                    progress?.clients(page)
                    clients += page.size
                }
                if (since == null) cache.writer.deleteSyncedBefore(importedAt)
                cache.meta.setLastSync(startedAt)
                cache.meta.setLastClientSync(startedAt)
                if (since == null) cache.meta.setLastReconcile(startedAt) else reconcile(cache, reconcile, startedAt)
                LOG.info("Synchronization finished, {} updates", invoices + products + clients)
                cache.contents()
            }
    }

    private fun reconcileDue(cache: Cache): Boolean {
        val last = cache.meta.lastReconcile()
            ?.let { runCatching { OffsetDateTime.parse(it) }.getOrNull() }
        return last == null || last.plus(RECONCILE_INTERVAL) < OffsetDateTime.now()
    }

    private fun reconcile(cache: Cache, reconcile: Reconcile?, startedAt: String) {
        if (reconcile == null || !(reconcile.forced || reconcileDue(cache))) return
        runCatching {
            val kept = deleteMissing(cache, reconcile.unsent) ?: return
            reconcile.onKept(kept)
            cache.meta.setLastReconcile(startedAt)
        }.onFailure {
            if (it is InterruptedException || Thread.currentThread().isInterrupted) throw it
            LOG.warn("Deletions in inFakt not checked", it)
        }
    }

    private fun deleteMissing(cache: Cache, unsent: RowIds): RowIds? {
        val reconcile = CacheReconcile(cache)
        val invoices = reconcile.deleteMissing(Cache.INVOICES, unsent.invoices, ::fetchInvoiceIds)
        val products = reconcile.deleteMissing(Cache.PRODUCTS, unsent.products, ::fetchProductIds)
        val clients = reconcile.deleteMissing(Cache.CLIENTS, unsent.clients, ::fetchClientIds)
        return if (invoices == null || products == null || clients == null) null
        else RowIds(invoices = invoices, products = products, clients = clients)
    }

    companion object {
        private val RECONCILE_INTERVAL = Duration.ofHours(1)
        private const val PERCENT = 100
        private val LOG = LoggerFactory.getLogger(CacheSync::class.java)
    }
}
