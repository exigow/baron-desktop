package baron.text

object Currencies {
    private const val ZLOTY = "PLN"

    // important detail: the charts say what people say, "zł", and keep the code of any other currency
    fun sign(code: String): String =
        if (code.equals(ZLOTY, ignoreCase = true)) "zł" else code
}
