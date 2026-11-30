package baron.util

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText

class JsonFile<T>(
    val path: Path,
    private val serializer: KSerializer<T>,
    default: T
) {
    private var written: String? = read()

    @Volatile
    var state: T = written?.let(::parse) ?: default
        private set
    private var dirty = false
    private var deleted = false

    @Synchronized
    fun update(change: (T) -> T) {
        val changed = change(state)
        if (deleted || changed == state) return
        state = changed
        dirty = true
    }

    @Synchronized
    fun save(force: Boolean = false) {
        if (deleted || !dirty && !force) return
        val text = JSON.encodeToString(serializer, state) + "\n"
        writeAtomically(path, text)
        written = text
        dirty = false
    }

    @Synchronized
    fun delete() {
        deleted = true
        dirty = false
        Files.deleteIfExists(path)
    }

    @Synchronized
    fun reload(): Boolean {
        val text = (if (deleted) null else read())?.takeIf { it != written } ?: return false
        written = text
        val parsed = parse(text)?.also {
            state = it
            dirty = false
        }
        return parsed != null
    }

    private fun read() =
        runCatching {
            path.takeIf { it.exists() }
                ?.readText()
        }.getOrNull()

    private fun parse(text: String) =
        runCatching { JSON.decodeFromString(serializer, text) }.getOrNull()

    companion object {
        const val TEMP_SUFFIX = ".tmp"
        private val JSON = Json {
            prettyPrint = true
            encodeDefaults = true
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

        fun writeAtomically(path: Path, text: String) {
            val temp = Files.createTempFile(path.parent, path.fileName.toString(), TEMP_SUFFIX)
            temp.writeText(text)
            Files.move(temp, path, REPLACE_EXISTING, ATOMIC_MOVE)
        }
    }
}
