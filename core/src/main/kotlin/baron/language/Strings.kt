package baron.language

import androidx.compose.runtime.staticCompositionLocalOf
import org.jetbrains.annotations.PropertyKey
import java.util.*

class Strings(
    private val text: Map<String, String>,
    private val locale: Locale
) {
    val invoiceMenu get() = Mnemonic.parse(message("menu.invoice"))
    val settingsMenu get() = Mnemonic.parse(message("menu.settings"))
    val rollbackConfirm get() = message("rollback.action").removeSuffix("…")
    val dates = DateStrings(this, locale)
    val inspection = InspectionStrings(this)
    val titles = TitleStrings(this)
    val prompts = PromptStrings(this)

    fun message(@PropertyKey(resourceBundle = BUNDLE) key: String, vararg args: Pair<String, Any?>) =
        args.fold(text.getValue(key)) { result, (name, value) -> result.replace("{$name}", value.toString()) }

    fun number(value: Long): String =
        "%,d".format(locale, value)

    fun counted(
        count: Int,
        @PropertyKey(resourceBundle = BUNDLE) one: String,
        @PropertyKey(resourceBundle = BUNDLE) many: String,
        vararg args: Pair<String, Any?>,
        @PropertyKey(resourceBundle = BUNDLE) few: String? = null
    ): String {
        val form = when {
            count == 1 -> one
            few != null && count % 10 in 2..4 && count % 100 !in 12..14 -> few
            else -> many
        }
        return message(form, "count" to count, *args)
    }

    companion object {
        const val BUNDLE = "language.strings"
        val LocalStrings = staticCompositionLocalOf { Language.English.strings }

        fun load(code: String): Strings {
            val locale = Locale.forLanguageTag(code)
            val regional =
                Locale.Builder()
                    .setLocale(locale)
                    .setRegion(Locale.getDefault(Locale.Category.FORMAT).country)
                    .build()
            return Strings(read("strings") + read("strings_$code"), regional)
        }

        // important detail: read as UTF-8 by hand, as the resource bundles of Android read ISO 8859-1.
        private fun read(name: String): Map<String, String> {
            val stream = Strings::class.java.getResourceAsStream("/language/$name.properties") ?: return emptyMap()
            val properties = Properties()
            stream.reader()
                .use(properties::load)
            return properties.stringPropertyNames()
                .associateWith(properties::getProperty)
        }
    }
}
