package baron

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.KeyInjectionScope
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.IntSize
import baron.cost.CostRow
import baron.cost.sync.CostCache
import baron.infakt.InfaktApi
import baron.infakt.InfaktKeys.clearApiKey
import baron.infakt.InfaktKeys.keyStore
import baron.infakt.keystore.MemoryKeyStore
import baron.infakt.model.InfaktClient
import baron.infakt.model.InfaktCost
import baron.infakt.model.InfaktInvoice
import baron.infakt.model.InfaktProduct
import baron.language.Language
import baron.settings.Settings
import baron.sync.cache.CacheContents
import baron.themes.ThemeChoice
import baron.toolWindow.ToolWindow
import baron.toolWindow.dock.DockSide
import baron.updates.GithubAsset
import baron.updates.GithubRelease
import baron.updates.GithubReleases
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.rules.TestName
import org.slf4j.LoggerFactory
import java.awt.datatransfer.StringSelection
import java.awt.event.KeyEvent
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.createDirectories
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

abstract class BaseUiTest {
    @get:Rule
    val testName = TestName()
    protected val downloads = mutableListOf<String>()
    private var latestRelease = GithubRelease("v${AppVersion.VALUE}")
    private val keys = MemoryKeyStore()
    private val clipboard = MemoryClipboard()
    private val cacheFile get() = directory.resolve("infakt-cache.db")
    private val costsFile get() = directory.resolve("infakt-costs.db")
    private lateinit var directory: Path
    private lateinit var settings: Settings
    private lateinit var recording: Recording
    private var pointer = Offset.Zero
    private var pressed = false
    private val cleanups = mutableListOf<() -> Unit>()

    @Before
    fun startWithEmptyApp() {
        val home = checkNotNull(System.getenv("BARON_HOME")) {
            "BARON_HOME is not set. Run the tests through Gradle (./gradlew testUiSandbox, or IntelliJ delegating to Gradle), " +
                "which points it at a fresh test directory instead of your real one."
        }
        directory = Files.createTempDirectory(Path(home).createDirectories(), "test")
        checkNotNull(Sandbox.token) {
            """
            |INFAKT_SANDBOX_KEY is not set, so the tests cannot reach the inFakt sandbox.
            |It has to be in the environment of the process that starts Gradle:
            | - terminal (fish): set -Ux INFAKT_SANDBOX_KEY <key>, then run ./gradlew testUiSandbox from a new terminal
            | - IntelliJ: Run > Edit Configurations > Edit configuration templates > Gradle > Environment variables,
            |   or start IntelliJ from a terminal that has the variable (an IntelliJ started from the desktop
            |   does not see variables set in fish)
            """.trimMargin()
        }
        Sandbox.seed()
        keyStore = keys
        clearApiKey()
        settings = Settings.load(directory.resolve("settings.json"), directory.resolve("workspace.json"))
    }

    @After
    fun deleteSentInvoices() {
        cleanups.forEach { it() }
    }

    protected fun tutorial(test: ComposeUiTest.() -> Unit) {
        settings.prefer { it.copy(language = Language.Polish) }
        run(TUTORIAL_TIMEOUT, test)
    }

    protected fun enablesSmartPaste() {
        settings.prefer { it.copy(smartPaste = true) }
    }

    protected fun createsClient(name: String) {
        val delete = { Sandbox.deleteClient(name) }
        delete()
        cleanups += delete
    }

    protected fun createsProduct(name: String) {
        val delete = { Sandbox.deleteProduct(name) }
        delete()
        cleanups += delete
    }

    protected fun createsInvoice(number: String) {
        cleanups += { Sandbox.deleteInvoice(number) }
    }

    protected fun sandboxInvoices(number: String): List<InfaktInvoice> =
        Sandbox.invoices(number)

    protected fun sandboxInvoicesOf(client: String): List<InfaktInvoice> =
        Sandbox.invoicesOf(client)

    protected fun sandboxClients(name: String): List<InfaktClient> =
        Sandbox.clients(name)

    protected fun sandboxProducts(name: String): List<InfaktProduct> =
        Sandbox.products(name)

    protected fun ComposeUiTest.openApiKeyPrompt() {
        click(onNodeWithTag("menu.Settings"))
        click(onNodeWithTag("menu.setApiKey", useUnmergedTree = true))
    }

    protected fun ComposeUiTest.typeApiKey() {
        input(onNodeWithTag("apiKey.field"), Sandbox.token!!)
        await(hasTestTag("prompt.confirm") and isEnabled())
    }

    protected fun ComposeUiTest.saveApiKey() {
        click(onNodeWithTag("prompt.confirm"))
        waitUntil("the key to be saved", SANDBOX_TIMEOUT) { keys.key == Sandbox.token }
    }

    protected fun ComposeUiTest.openSendPrompt() {
        waitForSync()
        click(onNodeWithTag("menu.Invoice"))
        click(onNodeWithTag("menu.send", useUnmergedTree = true))
        await(hasTestTag("prompt.confirm") and isEnabled())
    }

    protected fun ComposeUiTest.confirmSend() {
        click(onNodeWithTag("prompt.confirm"))
        waitForSync()
    }

    protected fun ComposeUiTest.newProduct() {
        showToolWindow(ToolWindow.Products)
        click(onNodeWithTag("products.new"))
        await(hasTestTag("product.editor"))
    }

    protected fun ComposeUiTest.newClient() {
        showToolWindow(ToolWindow.Clients)
        click(onNodeWithTag("clients.new"))
        await(hasTestTag("client.editor"))
        toggleToolWindow(ToolWindow.Clients)
    }

    protected fun ComposeUiTest.openTab(title: String) {
        val tabs = onAllNodes(hasTestTag("editor.tab") and hasText(title), useUnmergedTree = true)
        click(tabs.fetchSemanticsNodes().first { it.size.width > 0 }.boundsInRoot.center)
    }

    protected fun ComposeUiTest.duplicateInvoice(number: String) {
        showToolWindow(ToolWindow.Invoices)
        val row = hasText(number) and hasAnyAncestor(hasTestTag("toolWindow.Invoices"))
        await(row)
        movePointer(onNode(row).fetchSemanticsNode().boundsInRoot.center)
        root().performMouseInput { press(MouseButton.Secondary) }
        pressed = true
        record(PRESS_FRAMES)
        root().performMouseInput { release(MouseButton.Secondary) }
        pressed = false
        hold()
        click(onNodeWithTag("invoice.duplicate", useUnmergedTree = true))
    }

    protected fun ComposeUiTest.hit(key: Key, times: Int = 1) =
        repeat(times) { key(focused()) { pressKey(key) } }

    protected fun ComposeUiTest.changeQuantity(quantity: String) {
        focusInvoice()
        jumpToStart()
        hit(Key.Tab, times = QUANTITY_CELL)
        type(quantity)
    }

    protected fun ComposeUiTest.jumpToEnd() =
        key(focused()) { withKeyDown(Key.CtrlLeft) { pressKey(Key.MoveEnd) } }

    protected fun ComposeUiTest.copyRow() {
        hit(Key.MoveHome)
        key(focused()) { withKeyDown(Key.ShiftLeft) { pressKey(Key.MoveEnd) } }
        key(focused()) { withKeyDown(Key.CtrlLeft) { pressKey(Key.C) } }
    }

    protected fun ComposeUiTest.pasteIntoNewRow() {
        hit(Key.MoveEnd)
        hit(Key.Enter)
        key(focused()) { withKeyDown(Key.CtrlLeft) { pressKey(Key.V) } }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    protected fun ComposeUiTest.paste(text: String) {
        runBlocking { clipboard.setClipEntry(ClipEntry(StringSelection(text))) }
        key(focused()) { withKeyDown(Key.CtrlLeft) { pressKey(Key.V) } }
    }

    protected fun ComposeUiTest.clearCell() {
        key(focused()) { withKeyDown(Key.ShiftLeft) { pressKey(Key.MoveEnd) } }
        hit(Key.Delete)
    }

    protected fun ComposeUiTest.enterApiKey() {
        openApiKeyPrompt()
        typeApiKey()
        saveApiKey()
    }

    protected fun ComposeUiTest.waitForInvoice(number: String) =
        await(hasText(number))

    protected fun ComposeUiTest.newInvoice() {
        showToolWindow(ToolWindow.Invoices)
        click(onNodeWithTag("invoices.new"))
        click(onNodeWithTag("dock.newInvoice", useUnmergedTree = true))
    }

    protected fun changeNotesInSandbox(invoice: InfaktInvoice, notes: String) =
        Sandbox.changeNotes(invoice.id, notes)

    protected fun ComposeUiTest.sendToInfakt() {
        openSendPrompt()
        confirmSend()
    }

    protected fun ComposeUiTest.waitForNotification(text: String) =
        await(hasText(text, substring = true))

    protected fun releasesVersion(version: String): String {
        val url = "${GithubReleases.REPOSITORY}releases/download/v$version/baron-$version.zip"
        latestRelease = GithubRelease("v$version", assets = listOf(GithubAsset("baron-$version.zip", url)))
        return url
    }

    protected fun ComposeUiTest.downloadFromNotification() =
        click(onNode(hasText(Language.Polish.strings.message("update.download"))))

    protected fun ComposeUiTest.downloadFromStatusBar() =
        click(onNodeWithTag("update.download"))

    protected fun ComposeUiTest.focusInvoice() =
        click(onNodeWithTag("invoice.editor"))

    protected fun ComposeUiTest.showToolWindow(window: ToolWindow) {
        waitForIdle()
        if (onAllNodesWithTag("toolWindow.${window.name}").fetchSemanticsNodes()
                .isEmpty()
        ) {
            click(onNodeWithTag("stripe.${window.name}"))
        }
        await(hasTestTag("toolWindow.${window.name}"))
    }

    protected fun ComposeUiTest.toggleToolWindow(window: ToolWindow) =
        click(onNodeWithTag("stripe.${window.name}"))

    protected fun ComposeUiTest.isShown(window: ToolWindow): Boolean {
        waitForIdle()
        return onAllNodesWithTag("toolWindow.${window.name}").fetchSemanticsNodes()
            .isNotEmpty()
    }

    protected fun ComposeUiTest.toolWindowSize(window: ToolWindow): IntSize {
        waitForIdle()
        return onNodeWithTag("toolWindow.${window.name}").fetchSemanticsNode().size
    }

    protected fun ComposeUiTest.toolWindowCenter(window: ToolWindow): Offset {
        waitForIdle()
        return onNodeWithTag("toolWindow.${window.name}").fetchSemanticsNode().boundsInRoot.center
    }

    protected fun ComposeUiTest.dockToolWindow(window: ToolWindow, side: DockSide) {
        val stripe = onNodeWithTag("stripe.${window.name}")
        val screen = root().fetchSemanticsNode().boundsInRoot
        val edge = when (side) {
            DockSide.Left -> Offset(screen.left, screen.height / DOCK_GROUPS)
            DockSide.Right -> Offset(screen.right, screen.height / DOCK_GROUPS)
            DockSide.Bottom -> Offset(screen.width / DOCK_GROUPS, screen.bottom)
        }
        drag(stripe, edge - stripe.fetchSemanticsNode().boundsInRoot.center)
    }

    protected fun ComposeUiTest.resizeDock(side: DockSide, by: Offset) =
        drag(onNodeWithTag("toolWindow.resize.${side.name}"), by)

    protected fun ComposeUiTest.changeTheme(theme: ThemeChoice) =
        pickSetting("menu.theme", "menu.theme.${theme.name}")

    protected fun ComposeUiTest.changeUiScale(percent: Int) =
        pickSetting("menu.scale", "menu.scale.$percent")

    protected fun ComposeUiTest.changeLanguage(language: Language) =
        pickSetting("menu.language", "menu.language.${language.name}")

    protected fun ComposeUiTest.backgroundColor(): Color {
        waitForIdle()
        return Color(root().captureToImage().toAwtImage().getRGB(0, 0))
    }

    protected fun ComposeUiTest.type(text: String) =
        text.forEach {
            focused().performTextInput(it.toString())
            waitForIdle()
            record(TYPE_FRAMES)
        }

    protected fun ComposeUiTest.pick(suggestion: String) {
        await(hasTestTag("completion.item") and hasText(suggestion, substring = true))
        key(focused()) { pressKey(Key.Enter) }
    }

    protected fun ComposeUiTest.jumpToStart() {
        key(focused()) { withKeyDown(Key.CtrlLeft) { pressKey(Key.MoveHome) } }
    }

    protected fun ComposeUiTest.shownCount(text: String): Int {
        waitForIdle()
        return onAllNodes(hasText(text)).fetchSemanticsNodes().size
    }

    protected fun buysGoods(seller: String, taxCode: String, date: String, vararg goods: String) {
        val lines = goods.mapIndexed { at, name ->
            "<ns0:FaWiersz><ns0:P_7>$name</ns0:P_7><ns0:Indeks>${at + 1}</ns0:Indeks><ns0:P_8A>kg</ns0:P_8A>" +
                "<ns0:P_8B>2</ns0:P_8B><ns0:P_9A>20.00</ns0:P_9A><ns0:P_11>40.00</ns0:P_11><ns0:P_12>5</ns0:P_12>" +
                "</ns0:FaWiersz>"
        }
        val xml = "<ns0:Faktura xmlns:ns0=\"http://crd.gov.pl/wzor/2025/06/25/13775/\"><ns0:Naglowek/><ns0:Fa>" +
            "<ns0:P_2>FV $seller</ns0:P_2><ns0:RodzajFaktury>VAT</ns0:RodzajFaktury>${lines.joinToString("")}" +
            "</ns0:Fa></ns0:Faktura>"
        val cost = InfaktCost(
            taxCode, "FV $seller", issueDate = date, sellerName = seller, sellerTaxCode = taxCode,
            source = CostRow.KSEF
        )
        CostCache.open(costsFile)
            .use { cache ->
                cache.upsert(listOf(cost))
                cache.items.link(cost.uuid, "KSEF-$taxCode")
                cache.items.store(cost.uuid, xml)
            }
    }

    protected fun ComposeUiTest.clickRow(window: ToolWindow, text: String) {
        val row = hasText(text) and hasAnyAncestor(hasTestTag("toolWindow.${window.name}"))
        await(row)
        click(onNode(row))
    }

    protected fun ComposeUiTest.shownRows(window: ToolWindow, text: String): Int {
        waitForIdle()
        return onAllNodes(hasText(text) and hasAnyAncestor(hasTestTag("toolWindow.${window.name}")))
            .fetchSemanticsNodes().size
    }

    protected fun ComposeUiTest.filterRows(text: String) =
        text.forEach { char ->
            root().performKeyInput { pressKey(Key(KeyEvent.getExtendedKeyCodeForChar(char.code))) }
            waitForIdle()
            record(TYPE_FRAMES)
        }

    protected fun ComposeUiTest.selectAllRows() =
        key(root()) { withKeyDown(Key.CtrlLeft) { pressKey(Key.A) } }

    protected fun ComposeUiTest.openSelectedRows() =
        key(root()) { pressKey(Key.Enter) }

    protected fun ComposeUiTest.chartLegend(): List<String> {
        await(hasTestTag("statistics.legend"))
        return texts(hasAnyAncestor(hasTestTag("statistics.legend")))
    }

    protected fun ComposeUiTest.unsavedInvoices(): Int {
        waitForIdle()
        return (settings.workspace.invoiceEdits.keys + settings.workspace.newInvoices.map { it.id }).distinct().size
    }

    private fun run(timeout: Duration, test: ComposeUiTest.() -> Unit) =
        runSkikoComposeUiTest(size = SCREEN_SIZE, testTimeout = timeout) {
            val recordings = File("build/recordings").apply { mkdirs() }
            val name = "${this@BaseUiTest.javaClass.simpleName}-${fileName(testName.methodName)}"
            val file = recordings.resolve("$name.mp4")
            recording = Recording(file)
            setContent {
                val scope = rememberCoroutineScope()
                CompositionLocalProvider(LocalClipboard provides clipboard) {
                    remember {
                        AppState(
                            cacheFile,
                            CacheContents(emptyList(), emptyList(), emptyList()),
                            costsFile,
                            CostCache.open(costsFile).use { it.costs() },
                            settings,
                            scope,
                            latestRelease = { latestRelease },
                            browse = downloads::add
                        )
                    }.Content(onReset = {})
                }
            }
            try {
                recording.use {
                    pointer = root().fetchSemanticsNode().boundsInRoot.center
                    hold()
                    try {
                        test()
                    } catch (e: Throwable) {
                        runCatching { hold() }
                        throw e
                    }
                }
            } finally {
                LOG.info("Recording saved to file://{}", file.absolutePath)
            }
        }

    private fun ComposeUiTest.texts(matcher: SemanticsMatcher): List<String> =
        onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes()
            .flatMap { it.config.getOrElse(SemanticsProperties.Text) { emptyList() } }
            .map { it.text }

    private fun ComposeUiTest.hold() {
        waitForIdle()
        record(HOLD_FRAMES)
    }

    private fun ComposeUiTest.click(node: SemanticsNodeInteraction) =
        click(node.fetchSemanticsNode().boundsInRoot.center)

    private fun ComposeUiTest.click(at: Offset) {
        movePointer(at)
        press()
        release()
        hold()
    }

    private fun ComposeUiTest.drag(node: SemanticsNodeInteraction, by: Offset) {
        movePointer(node.fetchSemanticsNode().boundsInRoot.center)
        press()
        movePointer(pointer + by)
        release()
        hold()
    }

    private fun ComposeUiTest.pickSetting(submenu: String, item: String) {
        click(onNodeWithTag("menu.Settings"))
        click(onNodeWithTag(submenu, useUnmergedTree = true))
        val choice = onNodeWithTag(item, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center
        movePointer(Offset(choice.x, pointer.y))
        click(choice)
    }

    private fun ComposeUiTest.movePointer(to: Offset) {
        val from = pointer
        val frames = ((to - from).getDistance() / POINTER_SPEED).roundToInt()
            .coerceIn(1, MAX_MOVE_FRAMES)
        for (frame in 1..frames) {
            val linear = frame / frames.toFloat()
            pointer = lerp(from, to, linear * linear * (EASE_SLOPE - 2 * linear))
            root().performMouseInput { moveTo(pointer, FRAME_MILLIS) }
            record()
        }
    }

    private fun ComposeUiTest.press() {
        root().performMouseInput { press() }
        pressed = true
        record(PRESS_FRAMES)
    }

    private fun ComposeUiTest.release() {
        root().performMouseInput { release() }
        pressed = false
    }

    private fun ComposeUiTest.record(frames: Int = 1) =
        recording.add(root().captureToImage().toAwtImage(), pointer, pressed, frames)

    private fun ComposeUiTest.root() =
        onAllNodes(isRoot())[0]

    private fun ComposeUiTest.input(node: SemanticsNodeInteraction, text: String) {
        node.performTextInput(text)
        hold()
    }

    private fun ComposeUiTest.key(node: SemanticsNodeInteraction, keys: KeyInjectionScope.() -> Unit) {
        node.performKeyInput(keys)
        hold()
    }

    private fun ComposeUiTest.waitForSync() {
        waitForIdle()
        waitUntil("the synchronization to finish", SANDBOX_TIMEOUT) {
            onAllNodesWithTag("sync.running").fetchSemanticsNodes()
                .isEmpty()
        }
    }

    private fun ComposeUiTest.await(matcher: SemanticsMatcher) {
        waitUntilExactlyOneExists(matcher, SANDBOX_TIMEOUT)
        hold()
    }

    private fun fileName(text: String) =
        text.replace(Regex("[^\\p{L}\\p{N}]+"), "-")
            .trim('-')

    private fun ComposeUiTest.focused() =
        onNode(isFocused() and hasSetTextAction())

    private object Sandbox {
        val token = System.getenv("INFAKT_SANDBOX_KEY")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        private val url = System.getenv("BARON_INFAKT_URL")
        private val http = HttpClient.newHttpClient()
        private val seeded by lazy {
            val clients =
                ensure(
                    "clients",
                    "company_name",
                    json("clients.json").map { it.str("company_name") to wrap("client", it) })
            ensure("products", "name", json("products.json").map { it.str("name") to product(it) })
            ensure("invoices", "number", invoices(clients))
        }
        private val JsonObject.id get() = getValue("id").jsonPrimitive.long

        fun seed() =
            seeded

        fun invoices(number: String): List<InfaktInvoice> =
            entities("invoices").filter { it.str("number") == number }
                .map { InfaktApi.JSON.decodeFromJsonElement(InfaktInvoice.serializer(), it) }

        fun changeNotes(id: Long, notes: String) {
            val invoice = JsonObject(mapOf("notes" to JsonPrimitive(notes)))
            request(
                HttpRequest.newBuilder(URI("$url/invoices/$id.json"))
                    .PUT(HttpRequest.BodyPublishers.ofString(wrap("invoice", invoice).toString()))
            )
        }

        fun invoicesOf(client: String): List<InfaktInvoice> =
            entities("invoices").filter { it.str("client_company_name") == client }
                .map { InfaktApi.JSON.decodeFromJsonElement(InfaktInvoice.serializer(), it) }

        fun clients(name: String): List<InfaktClient> =
            entities("clients").filter { it.str("company_name") == name }
                .map { InfaktApi.JSON.decodeFromJsonElement(InfaktClient.serializer(), it) }

        fun products(name: String): List<InfaktProduct> =
            entities("products").filter { it.str("name") == name }
                .map { InfaktApi.JSON.decodeFromJsonElement(InfaktProduct.serializer(), it) }

        fun deleteInvoice(number: String) =
            invoices(number).forEach { delete("invoices", it.id) }

        fun deleteClient(name: String) {
            invoicesOf(name).forEach { delete("invoices", it.id) }
            clients(name).forEach { delete("clients", it.id) }
        }

        fun deleteProduct(name: String) =
            products(name).forEach { delete("products", it.id) }

        private fun delete(resource: String, id: Long) =
            request(HttpRequest.newBuilder(URI("$url/$resource/$id.json")).DELETE())

        private fun ensure(
            resource: String,
            nameField: String,
            wanted: List<Pair<String, JsonObject>>
        ): Map<String, Long> {
            val ids = entities(resource).associate { it.str(nameField) to it.id }
                .toMutableMap()
            val missing = wanted.filter { (name) -> name !in ids }
            missing.forEach { (name, body) -> ids[name] = post(resource, body).id }
            LOG.info("Sandbox {}: {} present, {} created", resource, wanted.size - missing.size, missing.size)
            return ids
        }

        private fun wrap(key: String, entity: JsonObject) =
            JsonObject(mapOf(key to entity))

        private fun product(product: JsonObject): JsonObject {
            val net = product.getValue("unit_net_price").jsonPrimitive.long
            val tax = Math.round(
                net * product.str("tax_symbol")
                    .toInt() / 100.0
            )
            val prices =
                mapOf(
                    "net_price" to net,
                    "tax_price" to tax,
                    "gross_price" to net + tax
                ).mapValues { JsonPrimitive(it.value) }
            return wrap("product", JsonObject(product + prices))
        }

        private fun invoices(clients: Map<String, Long>) =
            json("invoices.json").map { invoice ->
                val clientId = JsonPrimitive(clients.getValue(invoice.str("client")))
                invoice.str("number") to wrap("invoice", JsonObject(invoice - "client" + ("client_id" to clientId)))
            }

        private fun entities(resource: String): List<JsonObject> =
            buildList {
                var offset = 0
                do {
                    val page = request(HttpRequest.newBuilder(URI("$url/$resource.json?limit=100&offset=$offset")))
                        .getValue("entities").jsonArray.map { it.jsonObject }
                    addAll(page)
                    offset += 100
                } while (page.size == 100)
            }

        private fun post(resource: String, body: JsonObject) =
            request(
                HttpRequest.newBuilder(URI("$url/$resource.json"))
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
            )

        private fun request(builder: HttpRequest.Builder): JsonObject {
            val request = builder.header("X-inFakt-ApiKey", token!!)
                .header("Content-Type", "application/json")
                .build()
            repeat(5) {
                val response = http.send(request, HttpResponse.BodyHandlers.ofString())
                when (response.statusCode()) {
                    in 200..299 -> return response.body()
                        .ifBlank { "{}" }
                        .let { Json.parseToJsonElement(it).jsonObject }
                    429 -> Thread.sleep(
                        response.headers()
                            .firstValue("Retry-After")
                            .orElse("60")
                            .toLong().seconds.inWholeMilliseconds
                    )

                    else -> error("${request.method()} ${request.uri().path}: HTTP ${response.statusCode()} ${response.body()}")
                }
            }
            error("${request.method()} ${request.uri().path}: still rate limited")
        }

        private fun JsonObject.str(key: String) =
            get(key)?.jsonPrimitive?.contentOrNull.orEmpty()

        private fun json(name: String) =
            Json.parseToJsonElement(
                javaClass.getResource("/sandbox/$name")!!
                    .readText()
            ).jsonArray.map { it.jsonObject }
    }

    private companion object {
        const val SANDBOX_TIMEOUT = 30_000L
        const val QUANTITY_CELL = 7
        const val DOCK_GROUPS = 4
        const val FRAME_MILLIS = 1000L / Recording.FRAMES_PER_SECOND
        const val HOLD_FRAMES = 8
        const val TYPE_FRAMES = 2
        const val PRESS_FRAMES = 4
        const val MAX_MOVE_FRAMES = 30
        const val POINTER_SPEED = 18f
        const val EASE_SLOPE = 3
        val SCREEN_SIZE = Size(800f, 600f)
        val TUTORIAL_TIMEOUT = 10.minutes
        val LOG = LoggerFactory.getLogger(BaseUiTest::class.java)
    }
}
