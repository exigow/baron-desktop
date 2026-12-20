package baron.cost.sync

class ItemCache(private val db: CostDb) {
    fun uuids(condition: String): Set<String> =
        db.strings("SELECT uuid FROM items WHERE $condition")
            .filterNotNullTo(HashSet())

    fun known(uuid: String): Boolean =
        db.strings("SELECT uuid FROM items WHERE uuid = ?", uuid)
            .isNotEmpty()

    fun link(uuid: String, ksefNumber: String?): Unit =
        db.update("INSERT INTO items (uuid, number) VALUES (?, ?) ON CONFLICT(uuid) DO NOTHING", uuid, ksefNumber)

    fun number(uuid: String): String? =
        db.strings("SELECT number FROM items WHERE uuid = ?", uuid)
            .firstOrNull()

    fun xml(uuid: String): String? =
        db.strings("SELECT xml FROM items WHERE uuid = ?", uuid)
            .firstOrNull()

    fun store(uuid: String, xml: String): Unit =
        db.update("UPDATE items SET xml = ? WHERE uuid = ?", xml, uuid)

    fun stored(): Map<String, String> =
        db.strings("SELECT uuid || char(9) || xml FROM items WHERE $LOADED")
            .filterNotNull()
            .associate { it.substringBefore('\t') to it.substringAfter('\t') }

    companion object {
        const val LOADED = "xml != ''"
        const val MISSING = "number IS NULL OR xml = ''"
    }
}
