package baron.completion

import baron.completion.CompletionFilter.completionMatches
import baron.completion.CompletionFilter.matchedChars
import baron.completion.lookup.LookupElement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CompletionFilterTest {
    private val services = listOf(
        "Łopatka wieprzowa b/k",
        "Schab wieprzowy b/k",
        "Karkówka wieprzowa",
        "Kurczak cały",
        "Kura",
        "Szynka",
        "23",
    ).map { LookupElement(it) }

    @Test
    fun `matches ignoring case and diacritics`() {
        assertEquals(listOf("Łopatka wieprzowa b/k"), matches("lopatka"))
        assertEquals(listOf("Karkówka wieprzowa"), matches("KARKOWKA"))
    }

    @Test
    fun `matches every typed word anywhere in the text`() {
        assertEquals(listOf("Łopatka wieprzowa b/k"), matches("wieprz lop"))
        assertEquals("Łopwieprz", highlighted("Łopatka wieprzowa b/k", "wieprz lop"))
    }

    @Test
    fun `splits typed text between letters and digits`() {
        val shrimp = "Krewetki 13/15 EP ogony w skorupie"
        assertEquals("Kre13", highlighted(shrimp, "kre13", typos = false))
        assertEquals("Kre15EP", highlighted(shrimp, "kre15ep", typos = false))
        assertNull(highlighted(shrimp, "kre14", typos = false))
    }

    @Test
    fun `matches a typed word glued from several words`() {
        assertEquals(listOf("Schab wieprzowy b/k"), matches("schabbk"))
        assertEquals("Boczekb/k", highlighted("Boczek wieprzowy surowy b/k", "boczekbk", typos = false))
        assertNull(highlighted("Boczek wieprzowy surowy b/k", "boczekow", typos = false))
    }

    @Test
    fun `ignores punctuation`() {
        assertEquals(listOf("Łopatka wieprzowa b/k", "Schab wieprzowy b/k"), matches("bk"))
        assertEquals("b/k", highlighted("Schab wieprzowy b/k", "b/k", typos = false))
    }

    @Test
    fun `puts suggestions starting with the first word first`() {
        assertEquals(listOf("Kurczak cały", "Kura"), matches("ku").take(2))
        assertEquals(listOf("Łopatka wieprzowa b/k", "Schab wieprzowy b/k", "Karkówka wieprzowa"), matches("wieprz"))
    }

    @Test
    fun `tolerates a typo when nothing matches exactly`() {
        assertEquals(listOf("Łopatka wieprzowa b/k"), matches("lopadka"))
        assertEquals(listOf("Łopatka wieprzowa b/k"), matches("lopad"))
        assertEquals(listOf("Łopatka wieprzowa b/k"), matches("lopadka wieprz"))
        assertEquals(listOf("Kurczak cały"), matches("kurczk"))
    }

    @Test
    fun `tolerates swapped letters`() {
        assertEquals(listOf("Łopatka wieprzowa b/k"), matches("lopatak"))
    }

    @Test
    fun `highlights the whole approximately matched span`() {
        assertEquals("Łopatka", highlighted("Łopatka wieprzowa b/k", "lopadka"))
        assertEquals("Szynka", highlighted("Szynka", "szyna"))
    }

    @Test
    fun `offers typo matches only when nothing matches exactly`() {
        assertEquals(listOf("Kurczak cały"), matches("kurc"))
    }

    @Test
    fun `allows no typos in short words`() {
        assertEquals(emptyList(), matches("kuc"))
    }

    @Test
    fun `allows no typos in numbers`() {
        assertEquals(listOf("23"), matches("3"))
        assertEquals(emptyList(), matches("24"))
    }

    @Test
    fun `rejects text too different from every suggestion`() {
        assertEquals(emptyList(), matches("zzzz"))
    }

    @Test
    fun `matches exactly unless typos are allowed`() {
        assertNull(highlighted("Łopatka wieprzowa b/k", "lopadka", typos = false))
        assertEquals("Łopatka", highlighted("Łopatka wieprzowa b/k", "lopatka", typos = false))
    }

    private fun matches(typed: String) =
        completionMatches(services, typed).map { it.lookupString }

    private fun highlighted(text: String, typed: String, typos: Boolean = true) =
        matchedChars(text, typed, typos)?.map { text[it] }
            ?.joinToString("")
}
