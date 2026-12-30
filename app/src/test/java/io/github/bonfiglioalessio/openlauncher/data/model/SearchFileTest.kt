package io.github.bonfiglioalessio.openlauncher.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchFileTest {

    private val files = listOf(
        SearchFile(uri = "content://doc/1", name = "Budget 2026.pdf", mimeType = "application/pdf", folderLabel = "Documents"),
        SearchFile(uri = "content://doc/2", name = "Quarterly Notes.md", mimeType = "text/markdown", folderLabel = "Documents / Work"),
        SearchFile(uri = "content://doc/3", name = "Résumé Final.docx", mimeType = null, folderLabel = "Career"),
        SearchFile(uri = "content://doc/4", name = "meeting_notes.txt", mimeType = "text/plain", folderLabel = "Notes"),
    )

    private fun names(query: String) = matchSearchFiles(query, files).map { it.name }

    @Test
    fun `matches prefixes, word starts, and extensions`() {
        assertEquals(listOf("Budget 2026.pdf"), names("bud"))
        assertEquals(listOf("meeting_notes.txt", "Quarterly Notes.md"), names("notes"))
        assertEquals(listOf("Budget 2026.pdf"), names("pdf"))
        assertEquals(listOf("Budget 2026.pdf"), names(".pdf"))
        assertEquals(listOf("Quarterly Notes.md"), names("md"))
    }

    @Test
    fun `short queries need a word start or initials`() {
        assertEquals(listOf("Quarterly Notes.md"), names("qn"))
        assertEquals(listOf("Quarterly Notes.md"), names("no").filter { it.startsWith("Q") })
        assertTrue(names("dg").isEmpty())
    }

    @Test
    fun `ignores diacritics, blank, and punctuation queries`() {
        assertEquals(listOf("Résumé Final.docx"), names("resume"))
        assertTrue(names("   ").isEmpty())
        assertTrue(names("...").isEmpty())
    }

    @Test
    fun `caps the number of results`() {
        val many = (1..20).map {
            SearchFile(uri = "content://doc/$it", name = "Report $it.pdf", folderLabel = "Docs")
        }
        assertEquals(MAX_SEARCH_FILES, matchSearchFiles("report", many).size)
    }

    @Test
    fun `parses SAF tree document ids into readable hints and labels`() {
        assertEquals("Documents/Work", parseTreePathHint("primary:Documents/Work"))
        assertEquals("Work", fallbackFolderLabelFromDocId("primary:Documents/Work"))
        assertEquals("Books", parseTreePathHint("1A2B-3C4D:/Books/"))
        assertEquals("Books", fallbackFolderLabelFromDocId("1A2B-3C4D:/Books/"))
        assertNull(parseTreePathHint("primary:"))
        assertEquals("primary", fallbackFolderLabelFromDocId("primary:"))
    }

    @Test
    fun `resolves mime type from provider value or file extension`() {
        val map = mapOf("pdf" to "application/pdf", "md" to "text/markdown")
        assertEquals("image/png", resolveFileMimeType("image/png", "photo.bin") { map[it] })
        assertEquals("application/pdf", resolveFileMimeType(null, "scan.PDF") { map[it] })
        assertEquals("text/markdown", resolveFileMimeType("application/octet-stream", "notes.md") { map[it] })
        assertEquals("application/octet-stream", resolveFileMimeType("application/octet-stream", "blob.xyz") { map[it] })
        assertEquals("*/*", resolveFileMimeType(null, "README") { map[it] })
    }
}
