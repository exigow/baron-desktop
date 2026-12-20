package baron.sync

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import baron.edits.Edit
import baron.infakt.InfaktAccounts.accountOf
import baron.infakt.InfaktKeys.apiKeyLoaded
import baron.infakt.InfaktKeys.clearApiKey
import baron.infakt.InfaktKeys.loadedApiKey
import baron.infakt.InfaktKeys.storeApiKey
import baron.infakt.InfaktRows.invoiceRow
import baron.infakt.error.BlamesKey.blamesKey
import baron.infakt.error.InfaktApiError
import baron.invoice.ClientReference
import baron.invoice.InvoiceRow
import baron.language.Strings
import baron.notifications.NotificationAction
import baron.notifications.Notifications
import baron.sync.SyncCommit.commitToApi
import baron.sync.cache.CacheContents
import baron.sync.cache.CacheSync
import baron.sync.cache.Reconcile
import baron.sync.cache.RowIds
import baron.sync.conflict.InvoiceConflict
import baron.sync.error.SyncFailure.failure
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import org.slf4j.LoggerFactory
import java.nio.file.Path
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlin.time.toKotlinDuration

class Sync(
    private val cacheFile: Path,
    cached: CacheContents,
    private val scope: CoroutineScope,
    private val notifications: Notifications,
    private val onSwitchAccount: () -> Unit = {},
    private val onMissingKey: () -> Unit
) {
    var invoices by mutableStateOf(cached.invoices)
        private set
    var products by mutableStateOf(cached.products)
        private set
    var clients by mutableStateOf(cached.clients)
        private set
    var running by mutableStateOf(false)
        private set
    var percent by mutableStateOf<Int?>(null)
        private set
    var hasApiKey by mutableStateOf(false)
        private set
    var syncedAt by mutableStateOf<TimeMark?>(null)
        private set
    var unsent: (() -> RowIds)? = null
    val failure get() = lastFailure.takeUnless { running }
    private var lastFailure by mutableStateOf<Throwable?>(null)
    private var pausedUntil: TimeMark? = null
    private var backoff = Duration.ZERO
    private var keptDeleted = RowIds()
    private var checkingDeletions = false
    private val cache = CacheSync(cacheFile)

    fun syncChanges() {
        if (pausedUntil?.hasNotPassedNow() == true) return
        sync(background = true)
    }

    fun syncNow() =
        sync(background = false)

    fun save(
        edited: Map<InvoiceRow, Edit>, clients: ClientReference, drafts: Drafts, onCreated: (InvoiceCommit) -> Unit,
        onSent: (Map<Long, InvoiceRow>) -> Unit, onConflicts: (List<InvoiceConflict>) -> Unit
    ) {
        run({ message("send.failed") }, {
            val commit = commitToApi(cacheFile, edited, clients, drafts)
            val refreshed = runCatching { cache.syncFromApi() }
            Triple(commit, refreshed.getOrElse { cache.contents() }, commit.failure ?: refreshed.exceptionOrNull())
        }) { (commit, all, failure) ->
            if (failure == null) synced(all) else show(all)
            onCreated(commit)
            onSent(commit.sent.mapValues { invoiceRow(it.value) })
            onConflicts(commit.conflicts)
            failure?.let { report({ message("send.failed") }, it) }
        }
    }

    fun setApiKey(key: String) =
        if (key.isEmpty()) run({ message("api.key.save.failed") }, ::clearApiKey) {}
        else run({ message("api.key.save.failed") }, {
            val previous = loadedApiKey()
            storeApiKey(key)
            if (cache.switchAccount(accountOf(key)) { previous?.let(::accountOf) }) onSwitchAccount()
        }, after = ::syncNow) {}

    private fun sync(background: Boolean) {
        val forced = !background || keptDeleted != RowIds()
        val reconcile = unsent?.let { Reconcile(it(), forced) { kept -> scope.launch { reportKept(kept) } } }
        run(
            { message("sync.failed") },
            {
                cache.syncFromApi(
                    onPercent = { scope.launch { percent = it } },
                    onProgress = { contents -> scope.launch { show(contents) } }
                )
            },
            background = background,
            interruptible = true,
            after = {
                if (reconcile != null && !checkingDeletions) {
                    checkingDeletions = true
                    scope.launch {
                        val result =
                            runCatching { runInterruptible(Dispatchers.IO) { cache.checkDeletions(reconcile) } }
                        ensureActive()
                        checkingDeletions = false
                        result.onSuccess { it?.let(::show) }
                            .onFailure(::pause)
                    }
                }
            },
            done = ::synced
        )
    }

    private fun reportKept(deleted: RowIds) {
        val new = deleted - keptDeleted
        keptDeleted = deleted
        val names = invoices.filter { it.id in new.invoices }.map { it.number } +
            products.filter { it.id in new.products }.map { it.line.name } +
            clients.filter { it.id in new.clients }.map { it.name }
        if (names.isEmpty()) return
        notifications.info({ message("sync.deleted.title") }) { prompts.syncDeleted(names.map { it.trim() }) }
    }

    private fun synced(contents: CacheContents) {
        syncedAt = TimeSource.Monotonic.markNow()
        lastFailure = null
        show(contents)
    }

    private fun show(contents: CacheContents) {
        invoices = contents.invoices
        products = contents.products
        clients = contents.clients
    }

    private fun pause(e: Throwable) {
        if (e !is InfaktApiError || !e.rateLimited) return
        backoff = e.retryAfter?.toKotlinDuration() ?: (backoff * 2).coerceIn(FIRST_BACKOFF, MAX_BACKOFF)
        pausedUntil = TimeSource.Monotonic.markNow() + backoff
        LOG.warn("Rate limited, background synchronization paused for {}", backoff)
    }

    private fun <T> run(
        failed: Strings.() -> String, call: () -> T, background: Boolean = false, interruptible: Boolean = false,
        after: () -> Unit = {}, done: (T) -> Unit
    ) {
        if (running) return
        running = true
        scope.launch {
            val result = runCatching {
                if (interruptible) runInterruptible(Dispatchers.IO, call) else withContext(Dispatchers.IO) { call() }
            }
            ensureActive()
            running = false
            percent = null
            hasApiKey = apiKeyLoaded()
            result.fold(
                onSuccess = {
                    backoff = Duration.ZERO
                    done(it)
                    after()
                },
                onFailure = { e -> if (background) lastFailure = e.also(::pause) else report(failed, e) }
            )
        }
    }

    private fun report(title: Strings.() -> String, e: Throwable) {
        pause(e)
        notifications.error(
            title,
            if (e.blamesKey()) listOf(
                NotificationAction(
                    { message("api.key.set") },
                    onMissingKey
                )
            ) else emptyList()
        ) { this.failure(e) }
    }

    companion object {
        val FIRST_BACKOFF = 5.minutes
        val MAX_BACKOFF = 30.minutes
        private val LOG = LoggerFactory.getLogger(Sync::class.java)
    }
}
