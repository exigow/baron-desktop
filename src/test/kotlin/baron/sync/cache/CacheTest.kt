package baron.sync.cache

import baron.infakt.InfaktApi
import baron.infakt.model.InfaktInvoice
import baron.infakt.model.InfaktProduct
import java.sql.DriverManager
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CacheTest {
    private val file = createTempDirectory("cache").resolve("infakt-cache.db")

    @Test
    fun `reads the invoices from the newest and the products by name`() {
        Cache.open(file)
            .use { cache ->
                val invoices = listOf(invoice(1, "2026-11-02"), invoice(2, "2026-11-20"), invoice(3, "2026-11-02"))
                cache.writer.upsert(invoices)
                cache.writer.upsertProducts(listOf(product(1, "Sandacz"), product(2, "Dorsz")))
                cache.writer.upsert(listOf(invoice(1, "2026-11-25")))
            }
        val contents = Cache.open(file)
            .use { it.contents() }
        assertEquals(listOf(1L, 2L, 3L), contents.invoices.map { it.id })
        assertEquals(listOf("Dorsz", "Sandacz"), contents.products.map { it.line.name })
    }

    @Test
    fun `starts over when the cache has an older schema`() {
        DriverManager.getConnection("jdbc:sqlite:$file")
            .use { db ->
                db.createStatement()
                    .use {
                        it.executeUpdate(
                            "CREATE TABLE invoices (id INTEGER PRIMARY KEY, number TEXT NOT NULL, " +
                                "json TEXT NOT NULL, synced_at TEXT NOT NULL)"
                        )
                        it.executeUpdate("INSERT INTO invoices VALUES (1, 'FV 1', '{\"id\":1}', '2026-11-01')")
                        it.executeUpdate("CREATE TABLE meta (key TEXT PRIMARY KEY, value TEXT NOT NULL)")
                        it.executeUpdate("INSERT INTO meta VALUES ('synced_at', '2026-11-01')")
                    }
            }
        Cache.open(file)
            .use { cache ->
                assertEquals(emptyList(), cache.contents().invoices)
                assertNull(cache.meta.lastSync())
                cache.writer.upsert(listOf(invoice(2, "2026-11-20")))
                cache.meta.setLastSync("2026-11-28")
            }
        Cache.open(file)
            .use { cache ->
                assertEquals(listOf(2L), cache.contents().invoices.map { it.id })
                assertEquals("2026-11-28", cache.meta.lastSync())
            }
    }

    @Test
    fun `fetches everything again into a cache stored before the payment methods`() {
        Cache.open(file)
            .use { cache ->
                cache.writer.upsert(listOf(invoice(1, "2026-11-02")))
                cache.meta.setLastSync("2026-11-28")
                cache.meta.setLastClientSync("2026-11-28")
            }
        DriverManager.getConnection("jdbc:sqlite:$file")
            .use { db -> db.createStatement().use { it.executeUpdate("PRAGMA user_version = 1") } }
        repeat(2) {
            Cache.open(file)
                .use { cache ->
                    assertEquals(listOf(1L), cache.contents().invoices.map { it.id })
                    assertNull(cache.meta.lastSync())
                    assertEquals("2026-11-28", cache.meta.lastClientSync())
                }
        }
        Cache.open(file)
            .use { cache ->
                cache.meta.setLastSync("2026-11-29")
            }
        assertEquals("2026-11-29", Cache.open(file).use { it.meta.lastSync() })
    }

    private fun invoice(id: Long, date: String) =
        InfaktApi.JSON.decodeFromString<InfaktInvoice>("""{"id":$id,"invoice_date":"$date"}""")

    private fun product(id: Long, name: String) =
        InfaktApi.JSON.decodeFromString<InfaktProduct>("""{"id":$id,"name":"$name"}""")
}
