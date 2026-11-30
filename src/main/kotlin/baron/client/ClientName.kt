package baron.client

object ClientName {
    private const val QUOTES = "[\"„”“«»]"
    private const val COMPANY = "sp(?:ółka|\\.)?"
    private val LEGAL_FORMS = listOf(
        "spółka\\s+z\\s+ograniczoną\\s+odpowiedzialnością",
        "$COMPANY\\s*z\\s*o\\.?\\s*o\\.?",
        "spółka\\s+komandytowo-akcyjna",
        "s\\.\\s?k\\.\\s?a\\.",
        "$COMPANY\\s*j(?:awna|\\.)?",
        "$COMPANY\\s*k(?:omandytowa|\\.)?",
        "$COMPANY\\s*p(?:artnerska|\\.)?",
        "wspólni(?:k|cy)\\s+spółki\\s+cywilnej",
        "spółka\\s+(?:cywilna|akcyjna)",
        "s\\.\\s?[ca]\\.",
        "s[ca]",
        "p\\.?p\\.?h\\.?u\\.?",
        "p\\.?p\\.?u\\.?h\\.?",
        "[pf]\\.?h\\.?u\\.?p\\.?",
        "[pf]\\.?h\\.?u\\.?"
    )
    private val NOISE = Regex(
        "$QUOTES|(?:[-–—,]\\s*)?(?<![\\p{L}\\p{N}])(?:${LEGAL_FORMS.joinToString("|")})(?![\\p{L}\\p{N}])",
        RegexOption.IGNORE_CASE
    )
    private val SPACES = Regex("\\s+")

    fun stem(name: String) =
        clean(name.replace(NOISE, " ")).ifEmpty { clean(name) }

    private fun clean(name: String) =
        name.replace(SPACES, " ")
            .trim(' ', ',', ';', '-', '–', '—')
}
