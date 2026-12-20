package baron.cost.sync

import baron.cost.CostRow

class LegacyItems(private val db: CostDb) {
    // important detail: the invoices were once kept by their KSeF number and matched to costs by seller and number,
    // important detail: and KSeF hands out only 64 an hour, so the ones already fetched are worth moving over
    fun adopt(costs: () -> List<CostRow>) {
        if (db.strings("SELECT name FROM sqlite_master WHERE name = 'ksef'").isEmpty()) return
        val fetched = db.strings("SELECT number || char(9) || coalesce(xml, '') || char(10) || $KEY FROM ksef")
            .filterNotNull()
            .associate { row ->
                val (number, xml) = row.substringBeforeLast('\n')
                    .split('\t', limit = 2)
                row.substringAfterLast('\n') to (number to xml)
            }
        val adopted = costs().filter { it.ksef }
            .mapNotNull { cost ->
                fetched[cost.sellerTaxCode.trim() + "\t" + cost.number.trim()]
                    ?.let { (number, xml) -> listOf(cost.uuid, number, xml.ifEmpty { null }) }
            }
        db.batch("INSERT INTO items (uuid, number, xml) VALUES (?, ?, ?) ON CONFLICT(uuid) DO NOTHING", adopted) { it }
        db.update("DROP TABLE ksef")
        db.update("DROP TABLE IF EXISTS unlinked")
        db.update("DELETE FROM meta WHERE key LIKE 'ksef_%' AND key != ?", KsefDownload.PAUSED_UNTIL)
    }

    companion object {
        private const val KEY = "seller || char(9) || invoice"
    }
}
