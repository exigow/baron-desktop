package baron.updates

import baron.language.Language
import baron.notifications.NotificationKind
import baron.notifications.Notifications
import kotlinx.coroutines.runBlocking
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpdatesTest {
    private val notifications = Notifications()
    private val opened = mutableListOf<String>()
    private var browser = true
    private val strings = Language.English.strings

    @Test
    fun `offers to download a newer version`() {
        val updates = check(manual = false) { RELEASE }
        val shown = notifications.shown.single()
        assertEquals("Version 0.14.0 is available", shown.title(strings))
        assertEquals(RELEASE, updates.available)
        shown.actions.single().onClick()
        assertEquals(listOf(ARCHIVE), opened)
    }

    @Test
    fun `stays quiet when the version is the latest`() {
        val updates = check(manual = false) { GithubRelease("v0.13.2") }
        assertNull(updates.available)
        assertTrue(notifications.shown.isEmpty())
    }

    @Test
    fun `stays quiet when the version is newer than the released one`() {
        check(manual = false) { GithubRelease("v0.13.1") }
        assertTrue(notifications.shown.isEmpty())
    }

    @Test
    fun `stays quiet when the check fails on startup`() {
        val updates = check(manual = false) { throw IOException("offline") }
        assertNull(updates.available)
        assertTrue(notifications.shown.isEmpty())
    }

    @Test
    fun `answers a manual check when the version is the latest`() {
        check(manual = true) { GithubRelease("v0.13.2") }
        assertEquals("Version 0.13.2 is the latest", notifications.shown.single().title(strings))
    }

    @Test
    fun `reports a failed manual check`() {
        check(manual = true) { throw IOException("offline") }
        val shown = notifications.shown.single()
        assertEquals(NotificationKind.Error, shown.kind)
        assertEquals("Update check failed", shown.title(strings))
    }

    @Test
    fun `shows the address when the browser cannot be opened`() {
        browser = false
        check(manual = false) { RELEASE }.download()
        val shown = notifications.shown.last()
        assertEquals("Cannot open the browser", shown.title(strings))
        assertEquals(ARCHIVE, shown.content?.invoke(strings))
    }

    @Test
    fun `downloads nothing without a newer version`() {
        check(manual = false) { GithubRelease("v0.13.2") }.download()
        assertTrue(opened.isEmpty())
    }

    private fun check(manual: Boolean, latestRelease: () -> GithubRelease): Updates =
        runBlocking {
            Updates(this, notifications, latestRelease, browse = { opened += it; browser }, current = "0.13.2")
                .also { it.check(manual) }
        }

    companion object {
        const val ARCHIVE = "https://github.com/exigow/baron-desktop/releases/download/v0.14.0/baron-0.14.0.zip"
        val RELEASE = GithubRelease("v0.14.0", assets = listOf(GithubAsset("baron-0.14.0.zip", ARCHIVE)))
    }
}
