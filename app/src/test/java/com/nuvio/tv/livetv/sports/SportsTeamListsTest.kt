package com.nuvio.tv.livetv.sports

import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** A league's teams: a bad answer isn't kept, and a failure isn't shown as a league without teams. */
class SportsTeamListsTest {
    @get:Rule val folder = TemporaryFolder()
    private val file by lazy { File(folder.root, "teams_nfl.json") }
    private val day = 24L * 60 * 60 * 1000
    private val now = System.currentTimeMillis()
    private var asked = 0

    private fun load(answer: () -> String) = loadTeamList(file, 7 * day, now, { asked++; answer() }) { raw ->
        require(raw.startsWith("teams:")) { "not the list" }
        raw.removePrefix("teams:").split(",").filter { it.isNotEmpty() }.map { TeamInfo("nfl", it, it, it, it, null, null, null, null) }
    }.map { it.id }

    @Test
    fun `a good answer is saved and used for a week`() {
        assertEquals(listOf("a", "b"), load { "teams:a,b" })
        assertEquals(listOf("a", "b"), load { error("not asked") })
        assertEquals(1, asked)
        file.setLastModified(now - 8 * day)
        assertEquals(listOf("c"), load { "teams:c" })
    }

    @Test
    fun `a page that isn't the list fails and is not saved`() {
        assertThrows(IOException::class.java) { load { "<html>blocked</html>" } }
        assertFalse(file.exists())
    }

    @Test
    fun `a bad answer saved by an older version is asked for again`() {
        listOf("<html>blocked</html>", "teams:", "").forEach { bad ->
            file.writeText(bad)
            assertEquals(listOf("a"), load { "teams:a" })
        }
        assertEquals(3, asked)
    }

    @Test
    fun `without a connection the old list still shows`() {
        file.writeText("teams:a")
        file.setLastModified(now - 30 * day)
        assertEquals(listOf("a"), load { throw IOException("offline") })
        assertTrue(file.exists())
    }

    @Test
    fun `a league that really has no teams is empty, not a failure`() {
        assertEquals(emptyList<String>(), load { "teams:" })
        assertFalse(file.exists())
    }
}
