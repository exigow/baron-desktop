package baron.client

import kotlin.test.Test
import kotlin.test.assertEquals

class ClientNameTest {
    @Test
    fun `drops the legal form`() {
        assertEquals("HOTEL ZAMKOWY", ClientName.stem("HOTEL ZAMKOWY Sp. z o.o."))
        assertEquals("HOTEL ZAMKOWY", ClientName.stem("HOTEL ZAMKOWY sp zoo"))
        assertEquals("308", ClientName.stem("308 Sp. z o.o."))
        assertEquals(
            "Restauracja Stara Kamienica",
            ClientName.stem("Restauracja Stara Kamienica Spółka z ograniczoną odpowiedzialnością")
        )
        assertEquals(
            "BALTICA FOOD SERVICE BOGUSŁAWA KRÓL",
            ClientName.stem("BALTICA FOOD SERVICE BOGUSŁAWA KRÓL Sp.J.")
        )
        assertEquals("TOMEX", ClientName.stem("TOMEX S.A."))
        assertEquals("TOMEX", ClientName.stem("TOMEX Sp. z o.o. Sp.k."))
    }

    @Test
    fun `drops the legal form in the middle`() {
        assertEquals(
            "WESELE I SMAK Iwona Kowalczyk, Dariusz Kowalczyk",
            ClientName.stem("WESELE I SMAK S.C. Iwona Kowalczyk, Dariusz Kowalczyk")
        )
        assertEquals(
            "Pizzeria NAPOLI Krzysztof Wojciechowski",
            ClientName.stem("Pizzeria NAPOLI Krzysztof Wojciechowski - wspólnik spółki cywilnej")
        )
    }

    @Test
    fun `drops quotes`() {
        assertEquals("KORONA ADAMCZYK, LIS", ClientName.stem("\"KORONA\" ADAMCZYK, LIS Sp.J."))
        assertEquals(
            "PIEKARNIA-CUKIERNIA U ZOSI Zofia Kaczmarek",
            ClientName.stem("PIEKARNIA-CUKIERNIA \"U ZOSI\" Zofia Kaczmarek")
        )
        assertEquals("KAWIARNIA ZŁOTA FILIŻANKA", ClientName.stem("KAWIARNIA „ZŁOTA FILIŻANKA”"))
    }

    @Test
    fun `drops the trade prefix`() {
        assertEquals("KORMORAN Marek Zawadzki", ClientName.stem("PHU KORMORAN Marek Zawadzki"))
        assertEquals("GRILL-BAR Rafał Mazur", ClientName.stem("FHU GRILL-BAR Rafał Mazur"))
        assertEquals("KORMORAN", ClientName.stem("P.P.H.U. KORMORAN"))
    }

    @Test
    fun `keeps words that only resemble a legal form`() {
        assertEquals("Jarosław Pietrzak JP Serwis", ClientName.stem("Jarosław Pietrzak JP Serwis"))
        assertEquals("SMAKI WSCHODU", ClientName.stem("SMAKI WSCHODU"))
        assertEquals("Spa Sasanka", ClientName.stem("Spa Sasanka"))
        assertEquals("MS Consulting& Events Michał Sadowski", ClientName.stem("MS Consulting& Events  Michał Sadowski"))
    }

    @Test
    fun `keeps a name made only of noise`() {
        assertEquals("Sp. z o.o.", ClientName.stem(" Sp. z o.o. "))
    }
}
