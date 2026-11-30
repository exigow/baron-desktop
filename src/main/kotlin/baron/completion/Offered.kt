package baron.completion

import baron.completion.lookup.LookupElement


data class Offered(
    val cell: Int,
    val typed: String,
    val suggestions: List<LookupElement>
)
