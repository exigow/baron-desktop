package baron.invoice

import baron.language.Strings
import org.jetbrains.annotations.PropertyKey

// important detail: copy of components.schemas.PaymentMethod.enum from https://docs.infakt.pl/api/openapi.json.
enum class PaymentMethod(
    val value: String,
    @param:PropertyKey(resourceBundle = Strings.BUNDLE)
    private val key: String
) {
    Transfer("transfer", "payment.method.transfer"),
    Cash("cash", "payment.method.cash"),
    Card("card", "payment.method.card"),
    Barter("barter", "payment.method.barter"),
    Check("check", "payment.method.check"),
    Delivery("delivery", "payment.method.delivery"),
    Other("other", "payment.method.other"),
    Compensation("compensation", "payment.method.compensation"),
    Accredited("accredited", "payment.method.accredited"),
    Paypal("paypal", "payment.method.paypal"),
    Payu("payu", "payment.method.payu"),
    BillOfSale("bill_of_sale", "payment.method.bill_of_sale"),
    Subscription("subscription", "payment.method.subscription"),
    InstalmentSale("instalment_sale", "payment.method.instalment_sale"),
    Tpay("tpay", "payment.method.tpay"),
    Przelewy24("przelewy24", "payment.method.przelewy24"),
    Dotpay("dotpay", "payment.method.dotpay");

    fun label(strings: Strings): String =
        strings.message(key)
}
