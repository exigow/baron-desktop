package baron.util

import org.slf4j.LoggerFactory
import java.awt.Desktop
import java.net.URI

object Browser {
    private val LOG = LoggerFactory.getLogger(Browser::class.java)
    private val WINDOWS = System.getProperty("os.name").startsWith("Windows")

    fun open(url: String): Boolean =
        opened(url) { desktop(url) } || opened(url) { command(url) }

    private fun desktop(url: String) {
        check(Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            "Browsing is not supported by the desktop"
        }
        Desktop.getDesktop().browse(URI(url))
    }

    private fun command(url: String) {
        val command = if (WINDOWS) listOf("rundll32", "url.dll,FileProtocolHandler", url) else listOf("xdg-open", url)
        ProcessBuilder(command).start()
    }

    private fun opened(url: String, open: () -> Unit): Boolean =
        runCatching(open).onFailure { LOG.warn("Cannot open {}", url, it) }.isSuccess
}
