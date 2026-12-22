package baron.infakt

import baron.client.ClientRow
import baron.cost.CostRow
import baron.infakt.model.InfaktClient
import baron.infakt.model.InfaktClientRequest
import baron.infakt.model.InfaktCost
import baron.infakt.model.InfaktInvoice
import baron.infakt.model.InfaktProduct
import baron.infakt.model.InfaktProductRequest
import baron.infakt.model.InfaktService
import baron.invoice.InvoiceRow
import baron.invoice.service.ServiceLine
import baron.invoice.service.Shops
import baron.product.ProductRow
import kotlin.math.roundToLong

object InfaktRows {
    private val LINE_BREAKS = Regex("\\s*\\R\\s*")
    private const val PERCENT = 100.0
    private const val ISO_DATE_LENGTH = 10

    fun invoiceRow(invoice: InfaktInvoice): InvoiceRow {
        val clientName = invoice.clientCompanyName.orEmpty()
            .ifBlank {
                listOf(invoice.clientFirstName, invoice.clientLastName).filter { it.isNotBlank() }
                    .joinToString(" ")
            }
        return InvoiceRow(
            id = invoice.id,
            number = invoice.number.orEmpty(),
            date = invoice.invoiceDate.orEmpty(),
            saleDate = invoice.saleDate,
            status = invoice.status.orEmpty(),
            paymentDate = invoice.paymentDate,
            paymentMethod = invoice.paymentMethod,
            net = invoice.netPrice,
            tax = invoice.taxPrice,
            gross = invoice.grossPrice,
            currency = invoice.currency.orEmpty(),
            client = clientName,
            services = Shops.joined(invoice.id, invoice.services.map(::serviceLine)),
            kind = invoice.kind,
            notes = invoice.notes.replace(LINE_BREAKS, " "),
            ksefNumber = invoice.ksefNumber,
            clientData = invoice.clientId?.let { id ->
                ClientRow(
                    id = id,
                    name = clientName,
                    taxCode = invoice.clientTaxCode,
                    street = invoice.clientStreet,
                    streetNumber = invoice.clientStreetNumber,
                    flatNumber = invoice.clientFlatNumber,
                    postCode = invoice.clientPostCode,
                    city = invoice.clientCity,
                    country = invoice.clientCountry,
                    note = ""
                )
            }
        )
    }

    fun clientRow(client: InfaktClient) =
        ClientRow(
            id = client.id,
            name = client.companyName.ifBlank {
                listOf(client.firstName, client.lastName).filter { it.isNotBlank() }
                    .joinToString(" ")
            },
            taxCode = client.nip,
            street = client.street,
            streetNumber = client.streetNumber,
            flatNumber = client.flatNumber,
            postCode = client.postalCode,
            city = client.city,
            country = client.country,
            note = client.note.replace("\r\n", "\n")
                .replace('\r', '\n')
                .replace('\t', ' '),
            email = client.email,
            phoneNumber = client.phoneNumber,
            daysToPayment = client.daysToPayment
        )

    fun productRow(product: InfaktProduct) =
        ProductRow(
            product.id,
            ServiceLine(
                product.name,
                product.quantity,
                product.unit,
                product.unitNetPrice,
                product.grossPrice,
                product.taxSymbol
            )
        )

    fun costRow(cost: InfaktCost) =
        CostRow(
            uuid = cost.uuid,
            number = cost.number.trim(),
            date = cost.issueDate.ifBlank { cost.createdAt.take(ISO_DATE_LENGTH) },
            seller = cost.sellerName.replace(LINE_BREAKS, " ")
                .trim(),
            sellerTaxCode = cost.sellerTaxCode.trim(),
            category = cost.category,
            source = cost.source,
            receivedDate = cost.receivedDate,
            dueDate = cost.dueDate
        )

    fun clientRequest(client: ClientRow): InfaktClientRequest {
        fun filled(text: String) =
            text.trim()
                .ifEmpty { null }

        return InfaktClientRequest(
            companyName = client.name.trim(),
            nip = filled(client.taxCode),
            street = filled(client.street),
            streetNumber = filled(client.streetNumber),
            flatNumber = filled(client.flatNumber),
            postalCode = filled(client.postCode),
            city = filled(client.city),
            country = filled(client.country),
            note = filled(client.note),
            email = filled(client.email),
            phoneNumber = filled(client.phoneNumber),
            daysToPayment = client.daysToPayment.trim()
                .toIntOrNull()
        )
    }

    fun productRequest(product: ProductRow): InfaktProductRequest {
        val line = product.line
        val tax = (line.unitNet * (line.taxSymbol.toIntOrNull() ?: 0) / PERCENT).roundToLong()
        return InfaktProductRequest(
            name = line.name.trim(),
            unit = line.unit.trim()
                .ifEmpty { null },
            taxSymbol = line.taxSymbol.trim(),
            unitNetPrice = line.unitNet,
            netPrice = line.unitNet,
            taxPrice = tax,
            grossPrice = line.unitNet + tax
        )
    }

    private fun serviceLine(service: InfaktService) =
        ServiceLine(
            service.name,
            service.quantity,
            service.unit,
            service.unitNetPrice,
            service.grossPrice,
            service.taxSymbol
        )
}
