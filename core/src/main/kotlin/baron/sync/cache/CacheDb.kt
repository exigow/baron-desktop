package baron.sync.cache

interface CacheDb : AutoCloseable {
    fun execute(sql: String, vararg args: Any)
    fun executeAll(sql: String, rows: List<List<Any>>)
    fun <T> query(sql: String, vararg args: Any, read: (CacheRow) -> T): List<T>
}
