package baron.invoice.service

import baron.invoice.InvoiceText.money
import baron.invoice.InvoiceText.quantity
import baron.language.Strings

enum class ServiceColumn(
    val numeric: Boolean,
    val completed: Boolean = false
) {
    Name(numeric = false, completed = true),
    Quantity(numeric = true),
    MeasureUnit(numeric = false, completed = true),
    UnitNet(numeric = true),
    Vat(numeric = true, completed = true),
    Shop(numeric = false, completed = true);

    fun title(strings: Strings) =
        when (this) {
            Name -> strings.message("service.field.name")
            Quantity -> strings.message("service.field.quantity")
            MeasureUnit -> strings.message("service.field.measure.unit")
            UnitNet -> strings.message("service.field.unit.net")
            Vat -> strings.message("service.field.vat")
            Shop -> strings.message("service.field.shop")
        }

    fun text(line: ServiceLine) =
        when (this) {
            Name -> line.name
            Quantity -> quantity(line.quantity)
            MeasureUnit -> line.unit
            UnitNet -> money(line.unitNet)
            Vat -> line.taxSymbol
            Shop -> line.shop
        }
}
