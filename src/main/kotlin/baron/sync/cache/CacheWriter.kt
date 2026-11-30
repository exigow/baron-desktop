package baron.sync.cache

import baron.infakt.InfaktApi
import baron.infakt.model.InfaktClient
import baron.infakt.model.InfaktInvoice
import baron.infakt.model.InfaktProduct
import kotlinx.serialization.KSerializer
import java.sql.Connection

class CacheWriter(private val db: Connection) {
    fun upsert(invoices: List<InfaktInvoice>): Unit =
        upsert(Cache.INVOICES, invoices, InfaktInvoice.serializer(), InfaktInvoice::id)

    fun upsertProducts(products: List<InfaktProduct>): Unit =
        upsert(Cache.PRODUCTS, products, InfaktProduct.serializer(), InfaktProduct::id)

    fun upsertClients(clients: List<InfaktClient>): Unit =
        upsert(Cache.CLIENTS, clients, InfaktClient.serializer(), InfaktClient::id)

    fun deleteSyncedBefore(at: String) {
        for (table in Cache.TABLES) {
            db.prepareStatement("DELETE FROM $table WHERE synced_at < ?")
                .use { stmt ->
                    stmt.setString(1, at)
                    stmt.executeUpdate()
                }
        }
    }

    fun delete(table: String, ids: Set<Long>) {
        db.prepareStatement("DELETE FROM $table WHERE id = ?")
            .use { stmt ->
                for (id in ids) {
                    stmt.setLong(1, id)
                    stmt.addBatch()
                }
                stmt.executeBatch()
            }
    }

    private fun <T> upsert(table: String, entities: List<T>, serializer: KSerializer<T>, id: (T) -> Long) {
        val sql = """
            INSERT INTO $table (id, json, synced_at) VALUES (?, ?, datetime('now'))
            ON CONFLICT(id) DO UPDATE SET json = excluded.json, synced_at = excluded.synced_at
        """
        db.autoCommit = false
        db.prepareStatement(sql)
            .use { stmt ->
                for (entity in entities) {
                    stmt.setLong(1, id(entity))
                    stmt.setString(2, InfaktApi.JSON.encodeToString(serializer, entity))
                    stmt.addBatch()
                }
                stmt.executeBatch()
            }
        db.commit()
        db.autoCommit = true
    }
}
