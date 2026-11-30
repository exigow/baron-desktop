package baron

import java.util.Properties

object AppVersion {
    val VALUE: String = load()

    private fun load(): String {
        val properties = Properties()
        AppVersion::class.java.getResourceAsStream("/version.properties")
            .use(properties::load)
        return properties.getProperty("version")
    }
}
