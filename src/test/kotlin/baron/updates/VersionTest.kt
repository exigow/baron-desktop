package baron.updates

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersionTest {
    @Test
    fun `compares the parts as numbers`() {
        assertTrue(version("0.13.10") > version("0.13.2"))
        assertTrue(version("1.0.0") > version("0.99.99"))
        assertTrue(version("0.13.2") < version("0.14.0"))
    }

    @Test
    fun `treats the missing parts as zeros`() {
        assertEquals(0, version("1.2").compareTo(version("1.2.0")))
        assertTrue(version("1.2.1") > version("1.2"))
    }

    @Test
    fun `reads the tag of a release`() {
        assertEquals("0.13.2", version("v0.13.2").toString())
    }

    @Test
    fun `rejects anything but numbers`() {
        assertNull(Version.parse(""))
        assertNull(Version.parse("0.14.0-beta"))
        assertNull(Version.parse("latest"))
    }

    private fun version(text: String): Version =
        checkNotNull(Version.parse(text))
}
