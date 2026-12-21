package baron.updates

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GithubRelease(
    @SerialName("tag_name")
    val tagName: String = "",
    @SerialName("html_url")
    val htmlUrl: String = "",
    val assets: List<GithubAsset> = emptyList()
) {
    val version: Version? get() = Version.parse(tagName)
    val downloadUrl: String
        get() = (assets.firstOrNull { it.name.endsWith(".zip") }?.downloadUrl ?: htmlUrl)
            .takeIf { it.startsWith(GithubReleases.REPOSITORY) } ?: GithubReleases.PAGE
}
