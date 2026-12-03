package baron.sync.cache

import baron.infakt.InfaktApi
import baron.infakt.model.InfaktClient
import baron.infakt.model.InfaktInvoice
import baron.infakt.model.InfaktProduct
import kotlinx.serialization.KSerializer

class CacheWriter(private val db: CacheDb) {
    fun upsert(invoices: List<InfaktInvoice>): Unit =
        upsert(Cache.INVOICES, invoices, InfaktInvoice.serializer(), InfaktInvoice::id)

    fun upsertProducts(products: List<InfaktProduct>): Unit =
        upsert(Cache.PRODUCTS, products, InfaktProduct.serializer(), InfaktProduct::id)

    fun upsertClients(clients: List<InfaktClient>): Unit =
        upsert(Cache.CLIENTS, clients, InfaktClient.serializer(), InfaktClient::id)

    fun deleteSyncedBefore(at: String) {
        for (table in Cache.TABLES) db.execute("DELETE FROM $table WHERE synced_at < ?", at)
    }

    fun delete(table: String, ids: Set<Long>): Unit =
        db.executeAll("DELETE FROM $table WHERE id = ?", ids.map { listOf(it) })

    private fun <T> upsert(table: String, entities: List<T>, serializer: KSerializer<T>, id: (T) -> Long) {
        val sql = """
            INSERT INTO $table (id, json, synced_at) VALUES (?, ?, datetime('now'))
            ON CONFLICT(id) DO UPDATE SET json = excluded.json, synced_at = excluded.synced_at
        """
        db.executeAll(sql, entities.map { listOf(id(it), InfaktApi.JSON.encodeToString(serializer, it)) })
    }
}
