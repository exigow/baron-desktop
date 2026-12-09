package baron.invoice.paste

import baron.invoice.service.ServiceLine.Companion.unitStem

object ShoppingUnits {
    private const val TIMES = "x"
    private val FAMILIES = mapOf(
        "kg" to listOf("kg", "kilo", "kilogram", "kilograma", "kilogramy", "kilogramów"),
        "szt." to listOf("szt", "sztuk", "sztuka", "sztuki"),
        "op." to listOf("op", "opak", "opakowanie", "opakowania", "opakowań"),
        "l" to listOf("l", "litr", "litra", "litry", "litrów")
    )
    private val FAMILY_OF = FAMILIES.flatMap { (family, words) -> words.map { it to family } }
        .toMap()

    fun isTimes(word: String): Boolean =
        unitStem(word) == TIMES

    fun family(unit: String): String =
        unitStem(unit).let { FAMILY_OF[it] ?: it }

    fun isUnit(word: String, known: Set<String>): Boolean =
        isTimes(word) || unitStem(word) in FAMILY_OF || family(word) in known

    fun spelled(typed: String, known: List<String>): String =
        known.firstOrNull { it.isNotBlank() && family(it) == family(typed) } ?: FAMILY_OF[unitStem(typed)] ?: typed
}
