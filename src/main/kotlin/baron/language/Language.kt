package baron.language

import java.util.*

enum class Language(
    val code: String
) {
    English("en"),
    Polish("pl");

    val strings by lazy { Strings.load(code) }
    val label get() = strings.message("language.name")

    companion object {
        fun detect(): Language {
            val system = Locale.getDefault(Locale.Category.DISPLAY).language
            return entries.find { it.code == system } ?: English
        }
    }
}
