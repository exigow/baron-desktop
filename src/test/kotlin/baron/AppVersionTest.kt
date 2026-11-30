package baron

import kotlin.test.Test
import kotlin.test.assertTrue

class AppVersionTest {
    @Test
    fun `reads the version of the build`() {
        assertTrue(Regex("""\d+\.\d+\.\d+""").matches(AppVersion.VALUE), AppVersion.VALUE)
    }
}
