package baron.notifications

import baron.language.Language
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NotificationsTest {
    private val notifications = Notifications()
    private val strings = Language.English.strings

    @Test
    fun `shows an information with its actions`() {
        var clicked = false
        notifications.info({ "Title" }, listOf(NotificationAction({ "Action" }) { clicked = true })) { "Content" }
        val shown = notifications.shown.single()
        assertEquals(NotificationKind.Information, shown.kind)
        assertEquals("Content", shown.content?.invoke(strings))
        shown.actions.single().onClick()
        assertTrue(clicked)
    }

    @Test
    fun `drops the oldest notification over the limit`() {
        repeat(Notifications.MAX_NOTIFICATIONS + 1) { index -> notifications.info({ "$index" }) }
        assertEquals(listOf("1", "2", "3", "4"), notifications.shown.map { it.title(strings) })
    }

    @Test
    fun `closes a notification`() {
        notifications.info({ "First" })
        notifications.info({ "Second" })
        notifications.close(notifications.shown.first())
        assertEquals(listOf("Second"), notifications.shown.map { it.title(strings) })
    }
}
