package baron.sync.cache

import android.database.sqlite.SQLiteDatabase
import java.nio.file.Path

object CacheDatabase {
    fun open(file: Path): CacheDb =
        SqliteCacheDb(SQLiteDatabase.openOrCreateDatabase(file.toFile(), null))
}
