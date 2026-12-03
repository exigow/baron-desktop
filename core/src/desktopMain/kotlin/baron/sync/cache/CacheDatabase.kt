package baron.sync.cache

import java.nio.file.Path
import java.sql.DriverManager

object CacheDatabase {
    fun open(file: Path): CacheDb =
        JdbcCacheDb(DriverManager.getConnection("jdbc:sqlite:$file"))
}
