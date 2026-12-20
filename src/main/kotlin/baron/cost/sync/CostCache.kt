package baron.cost.sync

import baron.cost.CostRow
import baron.infakt.InfaktApi
import baron.infakt.InfaktRows.costRow
import baron.cost.sync.ItemCache.Companion.LOADED
import baron.cost.sync.ItemCache.Companion.MISSING
import baron.infakt.model.InfaktCost
import java.nio.file.Path
import java.sql.DriverManager

class CostCache private constructor(private val db: CostDb) : AutoCloseable {
    val items = ItemCache(db)
    val meta = CostMeta(db)

    override fun close(): Unit =
        db.close()

    fun costs(): List<CostRow> {
        val loaded = items.uuids(LOADED)
        val missing = items.uuids(MISSING)
        return db.strings("SELECT json FROM costs ORDER BY date DESC, uuid")
            .filterNotNull()
            .map { costRow(InfaktApi.JSON.decodeFromString<InfaktCost>(it)) }
            .map { cost ->
                when (cost.uuid) {
                    in loaded -> cost.copy(loaded = true)
                    in missing -> cost.copy(missing = true)
                    else -> cost
                }
            }
    }

    fun upsert(costs: List<InfaktCost>) {
        val sql = """
            INSERT INTO costs (uuid, date, issued, ksef, json) VALUES (?, ?, ?, ?, ?)
            ON CONFLICT(uuid) DO UPDATE SET date = excluded.date, issued = excluded.issued, ksef = excluded.ksef,
                json = excluded.json
        """
        db.batch(sql, costs.map { it.copy(attachments = emptyList()) }) { cost ->
            val row = costRow(cost)
            val json = InfaktApi.JSON.encodeToString(InfaktCost.serializer(), cost)
            listOf(row.uuid, row.date, cost.issueDate, row.ksef, json)
        }
    }

    fun deleteMissing(since: String, kept: Set<String>) {
        val issued = db.strings("SELECT uuid FROM costs WHERE issued >= ?", since)
        db.batch("DELETE FROM costs WHERE uuid = ?", issued.filterNot { it in kept }) { listOf(it) }
    }

    fun clear() {
        for (table in TABLES) db.update("DELETE FROM $table")
    }

    private fun createSchema() {
        db.update(
            "CREATE TABLE IF NOT EXISTS costs (uuid TEXT PRIMARY KEY, date TEXT NOT NULL, issued TEXT NOT NULL, " +
                "ksef INTEGER NOT NULL, json TEXT NOT NULL)"
        )
        db.update("CREATE INDEX IF NOT EXISTS costs_issued ON costs (issued)")
        db.update("CREATE TABLE IF NOT EXISTS items (uuid TEXT PRIMARY KEY, number TEXT, xml TEXT)")
        db.update("CREATE TABLE IF NOT EXISTS meta (key TEXT PRIMARY KEY, value TEXT NOT NULL)")
        LegacyItems(db).adopt(::costs)
    }

    companion object {
        private val TABLES = listOf("costs", "items", "meta")

        fun open(file: Path): CostCache =
            CostCache(CostDb(DriverManager.getConnection("jdbc:sqlite:$file"))).apply { createSchema() }
    }
}
