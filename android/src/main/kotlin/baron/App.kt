package baron

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import baron.client.ClientScreen
import baron.home.HomeScreen
import baron.invoice.InvoiceScreen
import baron.language.Strings.Companion.LocalStrings
import baron.navigation.Screen
import baron.notifications.NotificationCards
import baron.product.ProductScreen
import baron.settings.DefaultValuesScreen
import baron.settings.Settings
import baron.settings.SettingsScreen
import baron.settings.apiKey.ApiKeyScreen
import baron.statistics.StatisticsScreen
import baron.sync.SendPrompt
import baron.sync.error.SyncFailure.failure
import baron.themes.BaronTheme
import baron.usages.UsagesScreen
import baron.warnings.WarningsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.minutes

object App {
    val AUTO_SYNC_INTERVAL = 5.minutes
    val AUTO_SYNC_GAP = 1.minutes
}

@Composable
fun BaronApp(modifier: Modifier = Modifier) {
    var generation by remember { mutableIntStateOf(0) }
    key(generation) {
        val scope = rememberCoroutineScope()
        val model = remember { AppModel.load(Settings.load(), scope) }
        App(
            model,
            onReset = {
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { model.erase() } }
                        .onSuccess { generation++ }
                        .onFailure { e ->
                            model.notifications.error({ message("settings.reset.failed") }) { failure(e) }
                        }
                }
            },
            modifier
        )
    }
}

@Composable
fun App(model: AppModel, onReset: () -> Unit, modifier: Modifier = Modifier) {
    val settings = model.settings
    val navigation = model.navigation
    val sync = model.sync
    var sending by remember { mutableStateOf(false) }
    LaunchedEffect(sync) {
        while (true) {
            sync.syncChanges()
            delay(App.AUTO_SYNC_INTERVAL)
        }
    }
    LifecycleResumeEffect(sync) {
        if (sync.syncedAt?.let { it.elapsedNow() < App.AUTO_SYNC_GAP } == false) sync.syncChanges()
        onPauseOrDispose { settings.flush() }
    }
    BackHandler(enabled = navigation.current != null) { navigation.back() }
    CompositionLocalProvider(LocalStrings provides settings.language.strings) {
        BaronTheme(dark = settings.preferences.theme.dark) {
            Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box {
                    val send = { sending = true }
                    when (val screen = navigation.current) {
                        null -> HomeScreen(model, send)
                        is Screen.Invoice -> Shown(model, model.invoicesById[screen.id]) {
                            InvoiceScreen(model, it, send)
                        }

                        is Screen.Client -> Shown(model, model.clientsById[screen.id]) { ClientScreen(model, it) }
                        is Screen.Product -> Shown(model, model.productsById[screen.id]) { ProductScreen(model, it) }
                        is Screen.Usages -> UsagesScreen(model, screen.target)
                        is Screen.Statistics -> StatisticsScreen(model, screen.target)
                        Screen.Settings -> SettingsScreen(model, onReset)
                        Screen.ApiKey -> ApiKeyScreen(model)
                        Screen.DefaultValues -> DefaultValuesScreen(model)
                        Screen.Warnings -> WarningsScreen(model)
                    }
                    if (sending) SendPrompt(model, onClose = { sending = false })
                    NotificationCards(
                        model.notifications,
                        Modifier.align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .imePadding()
                    )
                }
            }
        }
    }
}

@Composable
fun <T> Shown(model: AppModel, row: T?, content: @Composable (T) -> Unit) {
    if (row == null) LaunchedEffect(Unit) { model.navigation.back() } else content(row)
}
