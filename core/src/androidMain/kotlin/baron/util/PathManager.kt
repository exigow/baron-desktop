package baron.util

import java.nio.file.Path
import kotlin.io.path.createDirectories

object PathManager {
    lateinit var home: Path
    val settingsFile: Path
        get() = home.createDirectories()
            .resolve("settings.json")
    val workspaceFile: Path
        get() = home.createDirectories()
            .resolve("workspace.json")
    val cacheFile: Path
        get() = home.createDirectories()
            .resolve("infakt-cache.db")
    val keyFile: Path
        get() = home.createDirectories()
            .resolve("api-key.bin")
}
