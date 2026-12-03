package baron

import androidx.activity.ComponentActivity
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.test.waitUntilExactlyOneExists
import baron.infakt.InfaktKeys.clearApiKey
import baron.infakt.InfaktKeys.keyStore
import baron.infakt.keystore.MemoryKeyStore
import baron.infakt.model.InfaktClient
import baron.infakt.model.InfaktInvoice
import baron.infakt.model.InfaktProduct
import baron.language.Language
import baron.navigation.HomeTab
import baron.settings.Settings
import baron.sync.cache.CacheContents
import baron.themes.ThemeChoice
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.rules.TestName
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.slf4j.LoggerFactory
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h740dp-xhdpi")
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
        directory = Files.createTempDirectory("baron-test")
        checkNotNull(Sandbox.token) {
            "INFAKT_SANDBOX_KEY is not set, so the tests cannot reach the inFakt sandbox. " +
                "It has to be in the environment of the process that starts Gradle."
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

    protected fun changeNotesInSandbox(invoice: InfaktInvoice, notes: String) =
        Sandbox.changeNotes(invoice.id, notes)

    protected fun ComposeUiTest.enterApiKey() {
        tap("empty.action")
        type("apiKey.field", Sandbox.token!!, slowly = false)
        await(hasTestTag("apiKey.valid"))
        tap("apiKey.save")
        waitUntil("the key to be saved", SANDBOX_TIMEOUT) { keys.key == Sandbox.token }
    }

    protected fun ComposeUiTest.waitForInvoice(number: String) =
        await(hasText(number))

    protected fun ComposeUiTest.waitForNotification(text: String) =
        await(hasText(text, substring = true))

    protected fun ComposeUiTest.showTab(tab: HomeTab) =
        tap("tab.${tab.name}")

    protected fun ComposeUiTest.newInvoice() {
        tap("home.new")
        tap("new.invoice")
        await(hasTestTag("invoice.editor"))
    }

    protected fun ComposeUiTest.newClient() {
        showTab(HomeTab.Clients)
        tap("home.new")
        await(hasTestTag("client.editor"))
    }

    protected fun ComposeUiTest.newProduct() {
        showTab(HomeTab.Products)
        tap("home.new")
        await(hasTestTag("product.editor"))
    }

    protected fun ComposeUiTest.openInvoice(title: String) {
        showTab(HomeTab.Invoices)
        tap(onNode(hasTestTag("invoice.row") and hasText(title, substring = true)))
        await(hasTestTag("invoice.editor"))
    }

    protected fun ComposeUiTest.duplicateInvoice() {
        tap("screen.more")
        tap("invoice.duplicate")
    }

    protected fun ComposeUiTest.goBack() =
        tap("screen.back")

    protected fun ComposeUiTest.type(tag: String, text: String, slowly: Boolean = true) {
        val field = onNodeWithTag(tag)
        tap(field)
        field.performTextClearance()
        if (slowly) {
            text.forEach {
                field.performTextInput(it.toString())
                waitForIdle()
                record(TYPE_FRAMES)
            }
        } else {
            field.performTextInput(text)
        }
        hold()
    }

    protected fun ComposeUiTest.pick(suggestion: String) {
        val offered = hasTestTag("suggestion") and hasText(suggestion, substring = true)
        await(offered)
        tap(onNode(offered))
    }

    protected fun ComposeUiTest.sendToInfakt() {
        waitForSync()
        tap("invoice.send")
        await(hasTestTag("prompt.confirm"))
        tap("prompt.confirm")
        waitForSync()
    }

    protected fun ComposeUiTest.changeTheme(theme: ThemeChoice) =
        tap("settings.theme.${theme.name}")

    protected fun ComposeUiTest.changeLanguage(language: Language) =
        tap("settings.language.${language.name}")

    protected fun ComposeUiTest.openSettings() {
        tap("home.more")
        tap("menu.settings")
        await(hasTestTag("settings"))
    }

    protected fun ComposeUiTest.cornerColor(): Color {
        waitForIdle()
        val image = root().captureToImage()
            .asAndroidBitmap()
        return Color(image.getPixel(image.width - 1, image.height - 1))
    }

    protected fun ComposeUiTest.shownCount(text: String): Int {
        waitForIdle()
        return onAllNodes(hasText(text)).fetchSemanticsNodes().size
    }

    protected fun ComposeUiTest.unsavedInvoices(): Int {
        waitForIdle()
        return (settings.workspace.invoiceEdits.keys + settings.workspace.newInvoices.map { it.id }).distinct().size
    }

    protected fun ComposeUiTest.tap(tag: String) =
        tap(onNodeWithTag(tag, useUnmergedTree = true))

    private fun run(timeout: Duration, test: ComposeUiTest.() -> Unit) =
        runAndroidComposeUiTest<ComponentActivity>(testTimeout = timeout) {
            val recordings = File("build/recordings").apply { mkdirs() }
            val name = "${this@BaseUiTest.javaClass.simpleName}-${fileName(testName.methodName)}"
            val file = recordings.resolve("$name.mp4")
            recording = Recording(file)
            setContent {
                val scope = rememberCoroutineScope()
                App(
                    remember {
                        AppModel(settings, cacheFile, CacheContents(emptyList(), emptyList(), emptyList()), scope)
                    },
                    onReset = {}
                )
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

    protected fun ComposeUiTest.longTap(row: String, text: String) {
        val node = onNode(hasTestTag(row) and hasText(text, substring = true))
        movePointer(node.fetchSemanticsNode().boundsInRoot.center)
        root().performTouchInput { down(pointer) }
        pressed = true
        mainClock.advanceTimeBy(LONG_PRESS_MILLIS)
        record(HOLD_FRAMES)
        root().performTouchInput { up() }
        pressed = false
        hold()
    }

    protected fun ComposeUiTest.onRow(row: String, text: String): SemanticsNodeInteraction =
        onNode(hasTestTag(row) and hasText(text, substring = true))

    protected fun ComposeUiTest.tap(node: SemanticsNodeInteraction) {
        val bounds = node.fetchSemanticsNode().boundsInRoot
        if (bounds.isEmpty || !root().fetchSemanticsNode().boundsInRoot.contains(bounds.center)) {
            node.performScrollTo()
            hold()
        }
        movePointer(node.fetchSemanticsNode().boundsInRoot.center)
        root().performTouchInput { down(pointer) }
        pressed = true
        record(PRESS_FRAMES)
        root().performTouchInput { up() }
        pressed = false
        hold()
    }

    protected fun ComposeUiTest.shows(tag: String) =
        await(hasTestTag(tag))

    private fun ComposeUiTest.movePointer(to: Offset) {
        val from = pointer
        val frames = ((to - from).getDistance() / POINTER_SPEED).roundToInt()
            .coerceIn(1, MAX_MOVE_FRAMES)
        for (frame in 1..frames) {
            val linear = frame / frames.toFloat()
            pointer = lerp(from, to, linear * linear * (EASE_SLOPE - 2 * linear))
            record()
        }
    }

    private fun ComposeUiTest.record(frames: Int = 1) =
        recording.add(root().captureToImage().asAndroidBitmap(), pointer, pressed, frames)

    private fun ComposeUiTest.root() =
        onAllNodes(isRoot())[0]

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

    private companion object {
        const val SANDBOX_TIMEOUT = 30_000L
        const val HOLD_FRAMES = 8
        const val LONG_PRESS_MILLIS = 1000L
        const val TYPE_FRAMES = 2
        const val PRESS_FRAMES = 4
        const val MAX_MOVE_FRAMES = 20
        const val POINTER_SPEED = 40f
        const val EASE_SLOPE = 3
        val TUTORIAL_TIMEOUT = 10.minutes
        val LOG = LoggerFactory.getLogger(BaseUiTest::class.java)
    }
}
