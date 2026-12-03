package baron.sync.cache

import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.ResultSet

class JdbcCacheDb(private val db: Connection) : CacheDb {
    override fun close() =
        db.close()

    override fun execute(sql: String, vararg args: Any) {
        db.prepareStatement(sql)
            .use { stmt ->
                bind(stmt, args.asList())
                stmt.executeUpdate()
            }
    }

    override fun executeAll(sql: String, rows: List<List<Any>>) {
        db.autoCommit = false
        db.prepareStatement(sql)
            .use { stmt ->
                for (row in rows) {
                    bind(stmt, row)
                    stmt.addBatch()
                }
                stmt.executeBatch()
            }
        db.commit()
        db.autoCommit = true
    }

    override fun <T> query(sql: String, vararg args: Any, read: (CacheRow) -> T): List<T> =
        db.prepareStatement(sql)
            .use { stmt ->
                bind(stmt, args.asList())
                stmt.executeQuery()
                    .use { rs ->
                        val row = Row(rs)
                        buildList {
                            while (rs.next()) add(read(row))
                        }
                    }
            }

    private fun bind(stmt: PreparedStatement, args: List<Any>) =
        args.forEachIndexed { at, arg ->
            if (arg is Long) stmt.setLong(at + 1, arg) else stmt.setString(at + 1, arg.toString())
        }

    private class Row(private val rs: ResultSet) : CacheRow {
        override fun long(column: Int): Long =
            rs.getLong(column + 1)

        override fun string(column: Int): String =
            rs.getString(column + 1)
    }
}
