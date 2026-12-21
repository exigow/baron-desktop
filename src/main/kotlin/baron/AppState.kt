package baron

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import baron.actions.SendShortcut
import baron.actions.menu.MainMenu
import baron.cost.CostRow
import baron.cost.sync.CostCache
import baron.cost.sync.CostSync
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
import baron.updates.GithubRelease
import baron.updates.GithubReleases
import baron.updates.Updates
import baron.util.Browser
import baron.util.PathManager
import kotlinx.coroutines.CoroutineScope
import java.nio.file.Files
import java.nio.file.Path

class AppState(
    private val cacheFile: Path,
    cached: CacheContents,
    private val costsFile: Path,
    cachedCosts: List<CostRow>,
    val settings: Settings,
    scope: CoroutineScope,
    latestRelease: () -> GithubRelease = GithubReleases::latest,
    browse: (String) -> Boolean = Browser::open
) {
    val notifications = Notifications()
    val updates = Updates(scope, notifications, latestRelease, browse)
    val apiKeyPrompt = ApiKeyPromptState()
    val costs = CostSync(costsFile, cachedCosts, scope)
    val sync = Sync(
        cacheFile, cached, scope, notifications, onSwitchAccount = costs::clear,
        onMissingKey = { apiKeyPrompt.open = true }
    )
    val focus = FocusTargets()
    val menu = MainMenu()
    val send = SendShortcut()
    val toolWindows = ToolWindowLayout.decode(settings.workspace.toolWindows)

    fun erase() {
        settings.delete()
        Files.deleteIfExists(cacheFile)
        costs.stop()
        Files.deleteIfExists(costsFile)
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
                    costs,
                    settings,
                    updates,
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
            val costsFile = PathManager.costsFile
            val cachedCosts = CostCache.open(costsFile)
                .use { it.costs() }
            return AppState(cacheFile, cached, costsFile, cachedCosts, settings, scope)
        }
    }
}
