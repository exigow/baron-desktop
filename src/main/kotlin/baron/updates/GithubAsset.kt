package baron.updates

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GithubAsset(
    val name: String = "",
    @SerialName("browser_download_url")
    val downloadUrl: String = ""
)
