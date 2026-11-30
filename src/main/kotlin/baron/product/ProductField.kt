package baron.product

import baron.invoice.InvoiceText.money
import baron.invoice.service.ServiceLine
import baron.language.Strings

enum class ProductField {
    Name,
    MeasureUnit,
    UnitNet,
    Vat;

    fun title(strings: Strings) =
        when (this) {
            Name -> strings.message("service.field.name")
            MeasureUnit -> strings.message("service.field.measure.unit")
            UnitNet -> strings.message("service.field.unit.net")
            Vat -> strings.message("service.field.vat")
        }

    fun text(line: ServiceLine) =
        when (this) {
            Name -> line.name
            MeasureUnit -> line.unit
            UnitNet -> money(line.unitNet)
            Vat -> line.taxSymbol
        }
}
