package baron.cost

import baron.cost.CostText.amount
import baron.cost.CostText.quantity
import baron.language.Strings

enum class CostColumn(
    val numeric: Boolean = false
) {
    Name,
    Quantity(numeric = true),
    Unit,
    UnitNet(numeric = true),
    UnitGross(numeric = true),
    Discount(numeric = true),
    Gross(numeric = true),
    Vat(numeric = true),
    Correction;

    fun title(strings: Strings): String =
        when (this) {
            Name -> strings.message("cost.item.name")
            Quantity -> strings.message("cost.item.quantity")
            Unit -> strings.message("cost.item.unit")
            UnitNet -> strings.message("cost.item.unit.net")
            UnitGross -> strings.message("cost.item.unit.gross")
            Discount -> strings.message("cost.item.discount")
            Gross -> strings.message("cost.item.gross")
            Vat -> strings.message("cost.item.vat")
            Correction -> strings.message("cost.item.correction")
        }

    fun text(line: CostLine): String =
        when (this) {
            Name -> line.name
            Quantity -> quantity(line.quantity)
            Unit -> line.unit
            UnitNet -> amount(line.unitNet)
            UnitGross -> amount(line.unitGross)
            Discount -> amount(line.discount)
            Gross -> amount(line.gross)
            Vat -> line.vat
            Correction -> ""
        }
}
