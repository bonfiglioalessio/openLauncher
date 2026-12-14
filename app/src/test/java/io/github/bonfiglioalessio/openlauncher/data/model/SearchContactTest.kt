package io.github.bonfiglioalessio.openlauncher.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchContactTest {

    private val contacts = listOf(
        SearchContact(id = 1, lookupKey = "a", name = "Mario Rossi"),
        SearchContact(id = 2, lookupKey = "b", name = "Marta Bianchi"),
        SearchContact(id = 3, lookupKey = "c", name = "Luca Verdi"),
        SearchContact(id = 4, lookupKey = "d", name = "Nicolò Ferrari"),
    )

    private fun names(query: String) = matchSearchContacts(query, contacts).map { it.name }

    @Test
    fun `matches name and surname starts`() {
        assertEquals(listOf("Mario Rossi", "Marta Bianchi"), names("mar"))
        assertEquals(listOf("Mario Rossi"), names("rossi"))
    }

    @Test
    fun `short queries need a word start`() {
        assertEquals(listOf("Luca Verdi"), names("ve"))
        assertTrue(names("uc").isEmpty())
    }

    @Test
    fun `ignores accents and blank queries`() {
        assertEquals(listOf("Nicolò Ferrari"), names("nicolo"))
        assertTrue(names("  ").isEmpty())
        assertTrue(names("+").isEmpty())
    }

    @Test
    fun `caps the number of results`() {
        val many = (1..20).map { SearchContact(id = it.toLong(), lookupKey = "$it", name = "Anna $it") }
        assertEquals(MAX_SEARCH_CONTACTS, matchSearchContacts("anna", many).size)
    }
}
