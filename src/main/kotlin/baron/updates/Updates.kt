package baron.updates

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import baron.AppVersion
import baron.notifications.NotificationAction
import baron.notifications.Notifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.slf4j.LoggerFactory

class Updates(
    private val scope: CoroutineScope,
    private val notifications: Notifications,
    private val latestRelease: () -> GithubRelease,
    private val browse: (String) -> Boolean,
    val current: String = AppVersion.VALUE
) {
    var available by mutableStateOf<GithubRelease?>(null)
        private set
    var checking by mutableStateOf(false)
        private set

    fun check(manual: Boolean) {
        if (checking) return
        checking = true
        scope.launch {
            val latest = runCatching { withContext(Dispatchers.IO) { latestRelease() } }
            checking = false
            latest.onSuccess { found(it, manual) }
                .onFailure { failed(it, manual) }
        }
    }

    fun download() {
        val url = available?.downloadUrl ?: return
        if (!browse(url)) notifications.error({ message("update.download.failed") }) { url }
    }

    private fun found(release: GithubRelease, manual: Boolean) {
        val version = release.version
        val installed = Version.parse(current)
        val newer = version != null && installed != null && version > installed
        available = release.takeIf { newer }
        when {
            newer -> notifications.info(
                { message("update.available", "version" to version) },
                listOf(NotificationAction({ message("update.download") }, ::download))
            ) { message("update.available.content", "current" to current) }
            manual -> notifications.info({ message("update.none", "current" to current) })
        }
    }

    private fun failed(e: Throwable, manual: Boolean) {
        LOG.warn("Update check failed", e)
        if (manual) notifications.error({ message("update.check.failed") }) { message("api.error.connection") }
    }

    companion object {
        private val LOG = LoggerFactory.getLogger(Updates::class.java)
    }
}
