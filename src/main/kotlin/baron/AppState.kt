package baron

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import baron.actions.SendShortcut
import baron.actions.menu.MainMenu
import baron.infakt.InfaktKeys.clearApiKey
import baron.invoice.service.Shops
import baron.language.Strings.Companion.LocalStrings
import baron.notifications.Notifications
import baron.settings.Settings
import baron.settings.apiKey.ApiKeyPromptState
import baron.sync.Sync
import baron.sync.cache.Cache
import baron.sync.cache.CacheContents
import baron.themes.AppTheme
import baron.toolWindow.FocusTargets
import baron.toolWindow.ToolWindowLayout
import baron.util.PathManager
import kotlinx.coroutines.CoroutineScope
import java.nio.file.Files
import java.nio.file.Path

class AppState(
    private val cacheFile: Path,
    cached: CacheContents,
    val settings: Settings,
    scope: CoroutineScope
) {
    val notifications = Notifications()
    val apiKeyPrompt = ApiKeyPromptState()
    val sync = Sync(cacheFile, cached, scope, notifications, onMissingKey = { apiKeyPrompt.open = true })
    val focus = FocusTargets()
    val menu = MainMenu()
    val send = SendShortcut()
    val toolWindows = ToolWindowLayout.decode(settings.workspace.toolWindows)

    fun erase() {
        settings.delete()
        Files.deleteIfExists(cacheFile)
        Shops.erase()
        clearApiKey()
    }

    @Composable
    fun Content(onReset: () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(density.density * settings.uiScale / Settings.FULL_SCALE, density.fontScale),
            LocalStrings provides settings.language.strings
        ) {
            AppTheme {
                App(
                    sync,
                    settings,
                    focus,
                    menu,
                    send,
                    notifications,
                    apiKeyPrompt,
                    toolWindows,
                    onReset
                )
            }
        }
    }

    companion object {
        fun load(settings: Settings, scope: CoroutineScope): AppState {
            val cacheFile = PathManager.cacheFile
            val cached = Cache.open(cacheFile)
                .use { it.contents() }
            return AppState(cacheFile, cached, settings, scope)
        }
    }
}
