package baron.cost.sync

import java.sql.Connection
import java.sql.PreparedStatement

class CostDb(private val db: Connection) : AutoCloseable {
    override fun close(): Unit =
        db.close()

    fun strings(sql: String, vararg values: Any?): List<String?> =
        db.prepareStatement(sql)
            .use { stmt ->
                bind(stmt, values.asList())
                stmt.executeQuery()
                    .use { rs ->
                        buildList {
                            while (rs.next()) add(rs.getString(1))
                        }
                    }
            }

    fun update(sql: String, vararg values: Any?) {
        db.prepareStatement(sql)
            .use { stmt ->
                bind(stmt, values.asList())
                stmt.executeUpdate()
            }
    }

    fun <T> batch(sql: String, rows: Collection<T>, values: (T) -> List<Any?>) {
        if (rows.isEmpty()) return
        db.autoCommit = false
        db.prepareStatement(sql)
            .use { stmt ->
                for (row in rows) {
                    bind(stmt, values(row))
                    stmt.addBatch()
                }
                stmt.executeBatch()
            }
        db.commit()
        db.autoCommit = true
    }

    private fun bind(stmt: PreparedStatement, values: List<Any?>) =
        values.forEachIndexed { index, value -> stmt.setObject(index + 1, value) }
}
