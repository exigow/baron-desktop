package baron.client

object ClientDetails {
    val CLIENT_LINES = listOf(
        listOf(ClientField.Name),
        listOf(ClientField.TaxCode),
        listOf(
            ClientField.Street,
            ClientField.StreetNumber,
            ClientField.FlatNumber,
            ClientField.PostCode,
            ClientField.City,
            ClientField.Country
        ),
        listOf(ClientField.Email),
        listOf(ClientField.PhoneNumber),
        listOf(ClientField.DaysToPayment)
    )

    fun clientText(client: ClientRow) =
        CLIENT_LINES.joinToString("\n") { line -> line.joinToString("\t") { it.text(client) } } + "\n" + client.note

    fun editedClient(client: ClientRow, text: String): ClientRow {
        val lines = text.split('\n')
        val cells = CLIENT_LINES.flatMapIndexed { row, fields ->
            val line = lines.getOrElse(row) { "" }
                .split('\t')
            fields.mapIndexed { c, field ->
                field to line.getOrElse(c) { "" }
                    .trim()
            }
        }
            .toMap()
        return client.copy(
            name = cells.getValue(ClientField.Name),
            taxCode = cells.getValue(ClientField.TaxCode),
            street = cells.getValue(ClientField.Street),
            streetNumber = cells.getValue(ClientField.StreetNumber),
            flatNumber = cells.getValue(ClientField.FlatNumber),
            postCode = cells.getValue(ClientField.PostCode),
            city = cells.getValue(ClientField.City),
            country = cells.getValue(ClientField.Country),
            note = lines.drop(CLIENT_LINES.size)
                .joinToString("\n"),
            email = cells.getValue(ClientField.Email),
            phoneNumber = cells.getValue(ClientField.PhoneNumber),
            daysToPayment = cells.getValue(ClientField.DaysToPayment)
        )
    }
}
