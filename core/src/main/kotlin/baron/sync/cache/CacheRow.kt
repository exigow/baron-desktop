package baron.sync.cache

interface CacheRow {
    fun long(column: Int): Long
    fun string(column: Int): String
}
