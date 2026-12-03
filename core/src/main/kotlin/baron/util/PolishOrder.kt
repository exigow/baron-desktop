package baron.util

import java.text.Collator
import java.util.*

object PolishOrder : Comparator<String> {
    private val COLLATOR = Collator.getInstance(Locale.forLanguageTag("pl"))

    override fun compare(a: String, b: String) =
        COLLATOR.compare(a, b)
}
