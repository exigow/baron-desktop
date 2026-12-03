package baron.sync.cache

class CacheMeta(private val db: CacheDb) {
    fun lastSync() =
        get(SYNCED_AT)

    fun setLastSync(at: String) =
        set(SYNCED_AT, at)

    fun lastClientSync() =
        get(CLIENTS_SYNCED_AT)

    fun setLastClientSync(at: String) =
        set(CLIENTS_SYNCED_AT, at)

    fun lastReconcile() =
        get(RECONCILED_AT)

    fun setLastReconcile(at: String) =
        set(RECONCILED_AT, at)

    fun account() =
        get(ACCOUNT)

    fun setAccount(account: String) =
        set(ACCOUNT, account)

    fun switchAccount(account: String?) {
        db.execute("DELETE FROM meta")
        account?.let(::setAccount)
    }

    private fun get(key: String): String? =
        db.query("SELECT value FROM meta WHERE key = ?", key) { it.string(0) }
            .firstOrNull()

    private fun set(key: String, value: String): Unit =
        db.execute(
            "INSERT INTO meta (key, value) VALUES (?, ?) ON CONFLICT(key) DO UPDATE SET value = excluded.value",
            key,
            value
        )

    companion object {
        private const val SYNCED_AT = "synced_at"
        private const val CLIENTS_SYNCED_AT = "clients_synced_at"
        private const val RECONCILED_AT = "reconciled_at"
        private const val ACCOUNT = "account"
    }
}
