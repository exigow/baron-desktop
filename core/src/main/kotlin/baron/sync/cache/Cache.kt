package baron.sync.cache

import baron.infakt.InfaktApi
import baron.infakt.InfaktRows.clientRow
import baron.infakt.InfaktRows.invoiceRow
import baron.infakt.InfaktRows.productRow
import baron.infakt.model.InfaktClient
import baron.infakt.model.InfaktInvoice
import baron.infakt.model.InfaktProduct
import kotlinx.serialization.KSerializer
import java.nio.file.Path

class Cache private constructor(private val db: CacheDb) : AutoCloseable {
    val meta = CacheMeta(db)
    val writer = CacheWriter(db)

    override fun close() =
        db.close()

    fun contents(): CacheContents =
        CacheContents.sorted(
            rows(INVOICES, InfaktInvoice.serializer(), ::invoiceRow),
            rows(PRODUCTS, InfaktProduct.serializer(), ::productRow),
            rows(CLIENTS, InfaktClient.serializer(), ::clientRow)
        )

    fun ids(table: String): Set<Long> =
        db.query("SELECT id FROM $table") { it.long(0) }
            .toSet()

    fun now(): String =
        db.query("SELECT datetime('now')") { it.string(0) }
            .single()

    private fun <T, R> rows(table: String, serializer: KSerializer<T>, row: (T) -> R): List<R> =
        db.query("SELECT json FROM $table ORDER BY id") {
            row(InfaktApi.JSON.decodeFromString(serializer, it.string(0)))
        }

    private fun schemaVersion(): Int =
        db.query("PRAGMA user_version") { it.long(0) }
            .single()
            .toInt()

    private fun createSchema() {
        if (schemaVersion() != SCHEMA_VERSION) {
            for (table in TABLES + META) db.execute("DROP TABLE IF EXISTS $table")
            db.execute("PRAGMA user_version = $SCHEMA_VERSION")
        }
        for (table in TABLES) {
            db.execute(
                "CREATE TABLE IF NOT EXISTS $table (id INTEGER PRIMARY KEY, json TEXT NOT NULL, " +
                    "synced_at TEXT NOT NULL)"
            )
        }
        db.execute("CREATE TABLE IF NOT EXISTS $META (key TEXT PRIMARY KEY, value TEXT NOT NULL)")
    }

    companion object {
        const val INVOICES = "invoices"
        const val PRODUCTS = "products"
        const val CLIENTS = "clients"
        val TABLES = listOf(INVOICES, PRODUCTS, CLIENTS)
        private const val META = "meta"
        private const val SCHEMA_VERSION = 1

        fun open(file: Path): Cache =
            Cache(CacheDatabase.open(file)).apply { createSchema() }
    }
}
