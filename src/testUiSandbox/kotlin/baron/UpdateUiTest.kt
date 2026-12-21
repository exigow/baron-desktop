package baron

import baron.language.Language
import kotlin.test.Test
import kotlin.test.assertEquals

class UpdateUiTest : BaseUiTest() {
    @Test
    fun `offers to download a newer version`() {
        val url = releasesVersion(NEWER)
        tutorial {
            waitForNotification(Language.Polish.strings.message("update.available", "version" to NEWER))
            downloadFromNotification()
            downloadFromStatusBar()
            assertEquals(listOf(url, url), downloads)
        }
    }

    companion object {
        const val NEWER = "999.0.0"
    }
}
