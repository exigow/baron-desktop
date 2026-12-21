package baron.cost.sync

import baron.cost.CostRow
import baron.cost.ksef.FaParser
import baron.cost.price.Purchase
import baron.cost.price.Purchases
import baron.cost.sync.ItemCache.Companion.LOADED
import org.slf4j.LoggerFactory
import java.nio.file.Path
import kotlin.time.TimeSource

class PurchaseIndex(
    private val file: Path
) {
    @Volatile
    private var parsed: Pair<Int, List<Purchase>>? = null

    // important detail: a stored invoice never changes, so their number tells whether anything is new
    fun purchases(): List<Purchase> =
        CostCache.open(file)
            .use { cache ->
                val stored = cache.items.uuids(LOADED).size
                parsed?.takeIf { it.first == stored }?.second
                    ?: parse(cache.costs(), cache.items.stored()).also { parsed = stored to it }
            }

    private fun parse(costs: List<CostRow>, invoices: Map<String, String>): List<Purchase> {
        val started = TimeSource.Monotonic.markNow()
        val purchases = costs.flatMap { cost ->
            val xml = invoices[cost.uuid] ?: return@flatMap emptyList()
            runCatching { Purchases.of(cost.sellerTaxCode, cost.date, FaParser.parse(xml), cost.uuid) }
                .getOrDefault(emptyList())
        }
        LOG.info(
            "{} purchases read from {} invoices in {} ms",
            purchases.size, invoices.size, started.elapsedNow().inWholeMilliseconds
        )
        return purchases
    }

    companion object {
        private val LOG = LoggerFactory.getLogger(PurchaseIndex::class.java)
    }
}
