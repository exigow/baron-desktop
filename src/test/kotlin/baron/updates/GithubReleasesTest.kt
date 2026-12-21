package baron.updates

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GithubReleasesTest {
    @Test
    fun `reads the version and the archive of a release`() {
        val release = GithubReleases.parse(
            """
            {
              "tag_name": "v0.14.0",
              "html_url": "https://github.com/exigow/baron-desktop/releases/tag/v0.14.0",
              "prerelease": false,
              "assets": [
                {"name": "notes.txt", "browser_download_url": "https://github.com/exigow/baron-desktop/releases/download/v0.14.0/notes.txt"},
                {"name": "baron-0.14.0.zip", "browser_download_url": "https://github.com/exigow/baron-desktop/releases/download/v0.14.0/baron-0.14.0.zip"}
              ]
            }
            """
        )
        assertEquals(Version(listOf(0, 14, 0)), release.version)
        assertEquals(
            "https://github.com/exigow/baron-desktop/releases/download/v0.14.0/baron-0.14.0.zip",
            release.downloadUrl
        )
    }

    @Test
    fun `falls back to the page of a release without an archive`() {
        val release = GithubReleases.parse(
            """{"tag_name": "v0.14.0", "html_url": "https://github.com/exigow/baron-desktop/releases/tag/v0.14.0"}"""
        )
        assertEquals("https://github.com/exigow/baron-desktop/releases/tag/v0.14.0", release.downloadUrl)
    }

    @Test
    fun `never offers a download from outside the repository`() {
        val release = GithubReleases.parse(
            """
            {
              "tag_name": "v0.14.0",
              "assets": [{"name": "baron.zip", "browser_download_url": "https://example.com/baron.zip"}]
            }
            """
        )
        assertEquals(GithubReleases.PAGE, release.downloadUrl)
    }

    @Test
    fun `has no version for an unexpected tag`() {
        assertNull(GithubReleases.parse("""{"tag_name": "nightly"}""").version)
    }
}
