package baron.client

import baron.language.Strings

enum class ClientField {
    Name,
    TaxCode,
    Street,
    StreetNumber,
    FlatNumber,
    PostCode,
    City,
    Country,
    Email,
    PhoneNumber,
    DaysToPayment;

    fun title(strings: Strings) =
        when (this) {
            Name -> strings.message("client.field.name")
            TaxCode -> strings.message("client.field.tax.code")
            Street -> strings.message("client.field.street")
            StreetNumber -> strings.message("client.field.building.number")
            FlatNumber -> strings.message("client.field.flat.number")
            PostCode -> strings.message("client.field.post.code")
            City -> strings.message("client.field.city")
            Country -> strings.message("client.field.country")
            Email -> strings.message("client.field.email")
            PhoneNumber -> strings.message("client.field.phone.number")
            DaysToPayment -> strings.message("client.field.days.to.payment")
        }

    fun text(client: ClientRow) =
        when (this) {
            Name -> client.name
            TaxCode -> client.taxCode
            Street -> client.street
            StreetNumber -> client.streetNumber
            FlatNumber -> client.flatNumber
            PostCode -> client.postCode
            City -> client.city
            Country -> client.country
            Email -> client.email
            PhoneNumber -> client.phoneNumber
            DaysToPayment -> client.daysToPayment
        }
}
