package baron.sync.cache

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase

class SqliteCacheDb(private val db: SQLiteDatabase) : CacheDb {
    override fun close() =
        db.close()

    override fun execute(sql: String, vararg args: Any) =
        db.execSQL(sql, args)

    override fun executeAll(sql: String, rows: List<List<Any>>) {
        db.beginTransaction()
        try {
            for (row in rows) db.execSQL(sql, row.toTypedArray())
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    override fun <T> query(sql: String, vararg args: Any, read: (CacheRow) -> T): List<T> =
        db.rawQuery(sql, args.map { it.toString() }.toTypedArray())
            .use { cursor ->
                val row = Row(cursor)
                buildList {
                    while (cursor.moveToNext()) add(read(row))
                }
            }

    private class Row(private val cursor: Cursor) : CacheRow {
        override fun long(column: Int): Long =
            cursor.getLong(column)

        override fun string(column: Int): String =
            cursor.getString(column)
    }
}
