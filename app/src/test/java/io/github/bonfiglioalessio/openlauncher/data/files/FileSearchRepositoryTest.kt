package io.github.bonfiglioalessio.openlauncher.data.files

import android.provider.DocumentsContract
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileSearchRepositoryTest {

    private fun dir(id: String, name: String) =
        TreeDocumentNode(docId = id, displayName = name, mimeType = DocumentsContract.Document.MIME_TYPE_DIR)

    private fun file(id: String, name: String, mime: String? = "application/octet-stream") =
        TreeDocumentNode(docId = id, displayName = name, mimeType = mime)

    @Test
    fun `traverses nested folders, builds path labels, and skips dotfiles`() = runTest {
        val tree = mapOf(
            "root" to listOf(
                file("f1", "top.pdf", "application/pdf"),
                file("fHidden", ".nomedia", "application/octet-stream"),
                dir("dHidden", ".git"),
                dir("sub", "Projects"),
            ),
            "dHidden" to listOf(file("fSecret", "config", "text/plain")),
            "sub" to listOf(
                file("f2", "plan.md", "text/markdown"),
                dir("deep", "2026"),
            ),
            "deep" to listOf(file("f3", "budget.xlsx", null)),
        )

        val result = collectSearchFiles(
            roots = listOf(SearchRootDescriptor(rootKey = "r1", rootDocId = "root", rootLabel = "Docs")),
            listChildren = { _, parentDocId -> tree[parentDocId].orEmpty() },
            buildDocumentUri = { rootKey, docId -> "$rootKey://$docId" },
        )

        assertEquals(listOf("top.pdf", "plan.md", "budget.xlsx"), result.map { it.name })
        assertEquals(listOf("Docs", "Docs / Projects", "Docs / Projects / 2026"), result.map { it.folderLabel })
    }

    @Test
    fun `respects depth, file, and directory caps`() = runTest {
        val tree = mapOf(
            "d0" to listOf(file("f0", "a.txt"), dir("d1", "L1")),
            "d1" to listOf(file("f1", "b.txt"), dir("d2", "L2")),
            "d2" to listOf(file("f2", "c.txt"), dir("d3", "L3")),
            "d3" to listOf(file("f3", "d.txt")),
        )
        val root = listOf(SearchRootDescriptor("r", "d0", "Root"))

        val depthLimited = collectSearchFiles(
            roots = root,
            listChildren = { _, id -> tree[id].orEmpty() },
            buildDocumentUri = { _, id -> "doc:$id" },
            maxDepth = 1,
        )
        assertEquals(listOf("a.txt", "b.txt"), depthLimited.map { it.name })

        val fileLimited = collectSearchFiles(
            roots = root,
            listChildren = { _, id -> tree[id].orEmpty() },
            buildDocumentUri = { _, id -> "doc:$id" },
            maxFiles = 2,
        )
        assertEquals(listOf("a.txt", "b.txt"), fileLimited.map { it.name })

        val dirLimited = collectSearchFiles(
            roots = root,
            listChildren = { _, id -> tree[id].orEmpty() },
            buildDocumentUri = { _, id -> "doc:$id" },
            maxDirs = 2,
        )
        assertEquals(listOf("a.txt", "b.txt"), dirLimited.map { it.name })
    }

    @Test
    fun `deduplicates identical document uris across overlapping roots`() = runTest {
        val tree = mapOf(
            "rootA" to listOf(file("shared", "notes.md", "text/markdown")),
            "rootB" to listOf(file("shared", "notes.md", "text/markdown")),
        )
        val result = collectSearchFiles(
            roots = listOf(
                SearchRootDescriptor("tree1", "rootA", "Docs"),
                SearchRootDescriptor("tree2", "rootB", "Work"),
            ),
            listChildren = { _, id -> tree[id].orEmpty() },
            buildDocumentUri = { _, docId -> "content://same/$docId" },
        )
        assertEquals(1, result.size)
        assertTrue(result.single().name == "notes.md")
    }
}
