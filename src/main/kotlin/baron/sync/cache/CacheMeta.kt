package baron.sync.cache

import java.sql.Connection

class CacheMeta(private val db: Connection) {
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
        db.prepareStatement("DELETE FROM meta")
            .use { it.executeUpdate() }
        account?.let(::setAccount)
    }

    private fun get(key: String): String? =
        db.prepareStatement("SELECT value FROM meta WHERE key = ?")
            .use { stmt ->
                stmt.setString(1, key)
                stmt.executeQuery()
                    .use { rs -> if (rs.next()) rs.getString(1) else null }
            }

    private fun set(key: String, value: String) {
        val sql = "INSERT INTO meta (key, value) VALUES (?, ?) ON CONFLICT(key) DO UPDATE SET value = excluded.value"
        db.prepareStatement(sql)
            .use { stmt ->
                stmt.setString(1, key)
                stmt.setString(2, value)
                stmt.executeUpdate()
            }
    }

    companion object {
        private const val SYNCED_AT = "synced_at"
        private const val CLIENTS_SYNCED_AT = "clients_synced_at"
        private const val RECONCILED_AT = "reconciled_at"
        private const val ACCOUNT = "account"
    }
}
