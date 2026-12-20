package baron.cost.ksef

object KsefNumbers {
    private val ATTACHMENT = Regex("^ksef_.*?(\\d{10}-\\d{8}-[0-9A-F]{12}-[0-9A-F]{2})")

    // important detail: inFakt names the attachment of a cost from KSeF after its KSeF number,
    // important detail: and until late April 2026 it put the name of the seller before the number
    fun ofAttachment(fileName: String): String? =
        ATTACHMENT.find(fileName)?.groupValues?.get(1)
}
