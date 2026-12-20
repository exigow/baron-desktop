package baron.cost.sync

import baron.infakt.InfaktApi
import baron.infakt.model.InfaktCost
import java.sql.DriverManager
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CostCacheTest {
    private val file = createTempDirectory("costs").resolve("infakt-costs.db")

    @Test
    fun `reads the costs from the newest`() {
        CostCache.open(file)
            .use { cache ->
                cache.upsert(listOf(cost("a", "2026-11-02"), cost("b", "2026-11-20")))
                cache.upsert(listOf(cost("a", "2026-11-25")))
            }
        val costs = CostCache.open(file)
            .use { it.costs() }
        assertEquals(listOf("a" to "2026-11-25", "b" to "2026-11-20"), costs.map { it.uuid to it.date })
    }

    @Test
    fun `dates a cost with no issue date by its creation`() {
        val cost = InfaktApi.JSON.decodeFromString<InfaktCost>(
            """{"uuid":"a","issue_date":null,"created_at":"2026-12-19 07:00:49 +0100","net_price":null}"""
        )
        CostCache.open(file)
            .use { cache ->
                cache.upsert(listOf(cost))
                assertEquals(listOf("2026-12-19"), cache.costs().map { it.date })
            }
    }

    @Test
    fun `deletes the costs missing from the refreshed period`() {
        CostCache.open(file)
            .use { cache ->
                cache.upsert(listOf(cost("old", "2026-10-01"), cost("gone", "2026-12-01"), cost("kept", "2026-12-02")))
                cache.deleteMissing("2026-11-19", setOf("kept"))
                assertEquals(listOf("kept", "old"), cache.costs().map { it.uuid })
            }
    }

    @Test
    fun `keeps the KSeF invoice of a cost`() {
        CostCache.open(file)
            .use { cache ->
                cache.items.link("a", "K-1")
                cache.items.link("a", "K-2")
                cache.items.link("b", null)
                assertEquals("K-1", cache.items.number("a"))
                assertNull(cache.items.number("b"))
                assertEquals(listOf(true, true, false), listOf("a", "b", "c").map(cache.items::known))
                assertNull(cache.items.xml("a"))
                cache.items.store("a", "<Faktura/>")
                assertEquals("<Faktura/>", cache.items.xml("a"))
                assertEquals(mapOf("a" to "<Faktura/>"), cache.items.stored())
            }
    }

    @Test
    fun `tells the costs waiting for items from those with and without them`() {
        CostCache.open(file)
            .use { cache ->
                val uuids = listOf("a", "b", "c", "d")
                cache.upsert(uuids.map { cost(it, "2026-12-01", "ksef") } + cost("e", "2026-12-01"))
                cache.items.link("a", "K-1")
                cache.items.store("a", "<Faktura/>")
                cache.items.link("b", "K-2")
                cache.items.store("b", "")
                cache.items.link("c", null)
                val costs = cache.costs().associateBy { it.uuid }
                assertEquals(listOf("a"), costs.values.filter { it.loaded }.map { it.uuid })
                assertEquals(listOf("b", "c"), costs.values.filter { it.missing }.map { it.uuid })
                assertEquals(listOf("d"), costs.values.filter { it.pending }.map { it.uuid })
            }
    }

    @Test
    fun `moves the invoices kept by their KSeF number over to their costs`() {
        CostCache.open(file)
            .use { cache ->
                cache.upsert(listOf("a", "b", "c", "d").map { cost(it, "2026-12-01", "ksef") })
            }
        DriverManager.getConnection("jdbc:sqlite:$file")
            .use { db ->
                db.createStatement()
                    .use {
                        it.executeUpdate(
                            "CREATE TABLE ksef (number TEXT PRIMARY KEY, seller TEXT NOT NULL, " +
                                "invoice TEXT NOT NULL, date TEXT NOT NULL, xml TEXT)"
                        )
                        it.executeUpdate("CREATE TABLE unlinked (uuid TEXT PRIMARY KEY)")
                        it.executeUpdate(
                            "INSERT INTO ksef VALUES " +
                                "('K-a', '1234567890', 'FV a', '2026-12-01', '<Faktura>\t\n</Faktura>'), " +
                                "('K-b', '1234567890', 'FV b', '2026-12-01', NULL), " +
                                "('K-c', '1234567890', 'FV c', '2026-12-01', ''), " +
                                "('K-x', '1234567890', 'FV x', '2026-12-01', '<Faktura/>')"
                        )
                        it.executeUpdate("INSERT INTO unlinked VALUES ('d')")
                        it.executeUpdate(
                            "INSERT INTO meta VALUES ('ksef_end', '2026-06-23'), " +
                                "('ksef_items_paused_until', 'later'), ('costs_backfilled', '2026-12-20')"
                        )
                    }
            }
        CostCache.open(file)
            .use { cache ->
                assertEquals(mapOf("a" to "<Faktura>\t\n</Faktura>"), cache.items.stored())
                assertEquals(listOf("K-a", "K-b", "K-c", null), listOf("a", "b", "c", "d").map(cache.items::number))
                assertNull(cache.items.xml("c"))
                assertEquals(listOf("b", "c", "d"), cache.costs().filter { it.pending }.map { it.uuid })
                assertNull(cache.meta["ksef_end"])
                assertEquals("later", cache.meta["ksef_items_paused_until"])
                assertEquals("2026-12-20", cache.meta["costs_backfilled"])
            }
    }

    @Test
    fun `forgets everything when cleared`() {
        CostCache.open(file)
            .use { cache ->
                cache.upsert(listOf(cost("a", "2026-12-01")))
                cache.items.link("a", "K-1")
                cache.meta["costs_backfilled"] = "2026-12-01"
                cache.clear()
                assertEquals(emptyList(), cache.costs())
                assertEquals(false, cache.items.known("a"))
                assertNull(cache.meta["costs_backfilled"])
            }
    }

    private fun cost(uuid: String, date: String, source: String = "infakt") =
        InfaktCost(uuid, "FV $uuid", issueDate = date, sellerTaxCode = "1234567890", source = source)
}
