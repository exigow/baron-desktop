package baron.util

import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.createDirectories

object PathManager {
    val configDir: Path by lazy {
        home ?: System.getenv("APPDATA")
            ?.let { Path(it, NAME) } ?: xdg("XDG_CONFIG_HOME", ".config")
    }
    val stateDir: Path by lazy {
        home ?: System.getenv("LOCALAPPDATA")
            ?.let { Path(it, NAME) } ?: xdg("XDG_STATE_HOME", ".local/state")
    }
    val cacheDir: Path by lazy {
        home ?: System.getenv("LOCALAPPDATA")
            ?.let { Path(it, NAME, "cache") } ?: xdg("XDG_CACHE_HOME", ".cache")
    }
    val settingsFile: Path
        get() = configDir.createDirectories()
            .resolve("settings.json")
    val workspaceFile: Path
        get() = stateDir.createDirectories()
            .resolve("workspace.json")
    val shopsFile: Path
        get() = stateDir.createDirectories()
            .resolve("shops.json")
    val cacheFile: Path
        get() = cacheDir.createDirectories()
            .resolve("infakt-cache.db")
    val costsFile: Path
        get() = cacheDir.createDirectories()
            .resolve("infakt-costs.db")
    private const val NAME = "baron"
    private val home = System.getenv("BARON_HOME")
        ?.let(::Path)

    private fun xdg(variable: String, fallback: String) =
        Path(System.getenv(variable) ?: Path(System.getProperty("user.home"), fallback).toString(), NAME)
}
