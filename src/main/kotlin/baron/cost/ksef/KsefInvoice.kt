package baron.cost.ksef

import baron.cost.CostLine

data class KsefInvoice(
    val lines: List<CostLine>,
    val currency: String = "PLN"
)
