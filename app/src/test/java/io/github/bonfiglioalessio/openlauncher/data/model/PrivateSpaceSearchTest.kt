package io.github.bonfiglioalessio.openlauncher.data.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateSpaceSearchTest {

    private val unlocked = PrivateSpaceState(isPresent = true, isLocked = false)
    private val lockedVisible = PrivateSpaceState(isPresent = true, isLocked = true, isEntryHiddenWhenLocked = false)
    private val lockedHidden = PrivateSpaceState(isPresent = true, isLocked = true, isEntryHiddenWhenLocked = true)
    private val requiresDefaultHome = PrivateSpaceState(requiresDefaultHome = true)

    @Test
    fun `absent private space never matches`() {
        assertFalse(matchesPrivateSpaceSearch("private space", PrivateSpaceState.Absent, "Private space"))
        assertFalse(matchesPrivateSpaceSearch("private", PrivateSpaceState.Absent, "Private space"))
    }

    @Test
    fun `unlocked and locked visible match exact, prefix, and word starts of 4 plus chars`() {
        for (state in listOf(unlocked, lockedVisible)) {
            assertTrue(matchesPrivateSpaceSearch("private space", state, "Private space"))
            assertTrue(matchesPrivateSpaceSearch("  Private   Space  ", state, "Private space"))
            assertTrue(matchesPrivateSpaceSearch("priv", state, "Private space"))
            assertTrue(matchesPrivateSpaceSearch("private", state, "Private space"))
            assertTrue(matchesPrivateSpaceSearch("space", state, "Private space"))
            assertTrue(matchesPrivateSpaceSearch("espaco privado", state, "Espaço privado"))

            assertFalse(matchesPrivateSpaceSearch("", state, "Private space"))
            assertFalse(matchesPrivateSpaceSearch("p", state, "Private space"))
            assertFalse(matchesPrivateSpaceSearch("pr", state, "Private space"))
            assertFalse(matchesPrivateSpaceSearch("pri", state, "Private space"))
            assertFalse(matchesPrivateSpaceSearch("vate", state, "Private space"))
            assertFalse(matchesPrivateSpaceSearch("private space extra", state, "Private space"))
        }
    }

    @Test
    fun `locked hidden private space matches only exact normalized label`() {
        assertTrue(matchesPrivateSpaceSearch("private space", lockedHidden, "Private space"))
        assertTrue(matchesPrivateSpaceSearch("Private Space", lockedHidden, "Private space"))
        assertTrue(matchesPrivateSpaceSearch("privatespace", lockedHidden, "Private space"))
        assertTrue(matchesPrivateSpaceSearch("Spazio privato", lockedHidden, "Spazio privato"))
        assertTrue(matchesPrivateSpaceSearch("Espaço privado", lockedHidden, "Espaço privado"))
        assertTrue(matchesPrivateSpaceSearch("Espaco privado", lockedHidden, "Espaço privado"))

        assertFalse(matchesPrivateSpaceSearch("priv", lockedHidden, "Private space"))
        assertFalse(matchesPrivateSpaceSearch("private", lockedHidden, "Private space"))
        assertFalse(matchesPrivateSpaceSearch("space", lockedHidden, "Private space"))
        assertFalse(matchesPrivateSpaceSearch("private space extra", lockedHidden, "Private space"))
    }

    @Test
    fun `requires default home placeholder matches private space queries`() {
        assertTrue(matchesPrivateSpaceSearch("private space", requiresDefaultHome, "Private space"))
        assertTrue(matchesPrivateSpaceSearch("private", requiresDefaultHome, "Private space"))
        assertTrue(matchesPrivateSpaceSearch("priv", requiresDefaultHome, "Private space"))
        assertTrue(matchesPrivateSpaceSearch("space", requiresDefaultHome, "Private space"))

        assertFalse(matchesPrivateSpaceSearch("", requiresDefaultHome, "Private space"))
        assertFalse(matchesPrivateSpaceSearch("pri", requiresDefaultHome, "Private space"))
        assertFalse(matchesPrivateSpaceSearch("vate", requiresDefaultHome, "Private space"))
    }
}
