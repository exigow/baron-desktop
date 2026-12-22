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
import java.sql.Connection
import java.sql.DriverManager

class Cache private constructor(private val db: Connection) : AutoCloseable {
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
        db.createStatement()
            .executeQuery("SELECT id FROM $table")
            .use { rs ->
                buildSet {
                    while (rs.next()) add(rs.getLong(1))
                }
            }

    fun now(): String =
        db.createStatement()
            .executeQuery("SELECT datetime('now')")
            .use { rs -> rs.getString(1) }

    private fun <T, R> rows(table: String, serializer: KSerializer<T>, row: (T) -> R): List<R> =
        db.createStatement()
            .executeQuery("SELECT json FROM $table ORDER BY id")
            .use { rs ->
                buildList {
                    while (rs.next()) add(row(InfaktApi.JSON.decodeFromString(serializer, rs.getString(1))))
                }
            }

    private fun schemaVersion(): Int =
        db.createStatement()
            .executeQuery("PRAGMA user_version")
            .use { rs -> rs.getInt(1) }

    private fun createSchema() {
        val version = schemaVersion()
        val outdated = version !in REFETCHED_VERSION..SCHEMA_VERSION
        db.createStatement()
            .use {
                if (outdated) for (table in TABLES + META) it.executeUpdate("DROP TABLE IF EXISTS $table")
                if (version != SCHEMA_VERSION) it.executeUpdate("PRAGMA user_version = $SCHEMA_VERSION")
                for (table in TABLES) {
                    it.executeUpdate(
                        "CREATE TABLE IF NOT EXISTS $table (id INTEGER PRIMARY KEY, json TEXT NOT NULL, " +
                            "synced_at TEXT NOT NULL)"
                    )
                }
                it.executeUpdate("CREATE TABLE IF NOT EXISTS $META (key TEXT PRIMARY KEY, value TEXT NOT NULL)")
                if (version == REFETCHED_VERSION) {
                    it.executeUpdate("DELETE FROM $META WHERE key = '${CacheMeta.SYNCED_AT}'")
                }
            }
    }

    companion object {
        const val INVOICES = "invoices"
        const val PRODUCTS = "products"
        const val CLIENTS = "clients"
        val TABLES = listOf(INVOICES, PRODUCTS, CLIENTS)
        private const val META = "meta"
        private const val SCHEMA_VERSION = 2
        private const val REFETCHED_VERSION = 1

        fun open(file: Path): Cache =
            Cache(DriverManager.getConnection("jdbc:sqlite:$file")).apply { createSchema() }
    }
}
