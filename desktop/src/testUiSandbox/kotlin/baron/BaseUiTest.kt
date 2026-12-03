package baron

import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.KeyInjectionScope
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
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
import baron.infakt.InfaktKeys.clearApiKey
import baron.infakt.InfaktKeys.keyStore
import baron.infakt.keystore.MemoryKeyStore
import baron.infakt.model.InfaktClient
import baron.infakt.model.InfaktInvoice
import baron.infakt.model.InfaktProduct
import baron.language.Language
import baron.settings.Settings
import baron.sync.cache.CacheContents
import baron.themes.ThemeChoice
import baron.toolWindow.ToolWindow
import baron.toolWindow.dock.DockSide
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.rules.TestName
import org.slf4j.LoggerFactory
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.createDirectories
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

abstract class BaseUiTest {
    @get:Rule
    val testName = TestName()
    private val keys = MemoryKeyStore()
    private val cacheFile get() = directory.resolve("infakt-cache.db")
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
                remember {
                    AppState(
                        cacheFile,
                        CacheContents(emptyList(), emptyList(), emptyList()),
                        settings,
                        scope
                    )
                }.Content(onReset = {})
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

    private companion object {
        const val SANDBOX_TIMEOUT = 30_000L
        const val QUANTITY_CELL = 6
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
