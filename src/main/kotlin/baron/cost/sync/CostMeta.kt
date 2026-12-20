package baron.cost.sync

import java.time.Instant

class CostMeta(private val db: CostDb) {
    operator fun get(key: String): String? =
        db.strings("SELECT value FROM meta WHERE key = ?", key)
            .firstOrNull()

    fun instant(key: String): Instant? =
        get(key)?.let { runCatching { Instant.parse(it) }.getOrNull() }

    operator fun set(key: String, value: String?) {
        if (value == null) return db.update("DELETE FROM meta WHERE key = ?", key)
        val sql = "INSERT INTO meta (key, value) VALUES (?, ?) ON CONFLICT(key) DO UPDATE SET value = excluded.value"
        db.update(sql, key, value)
    }
}
