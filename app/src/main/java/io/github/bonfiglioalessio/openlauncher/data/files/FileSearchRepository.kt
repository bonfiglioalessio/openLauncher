package io.github.bonfiglioalessio.openlauncher.data.files

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.bonfiglioalessio.openlauncher.data.model.SearchFile
import io.github.bonfiglioalessio.openlauncher.data.model.SearchFolderInfo
import io.github.bonfiglioalessio.openlauncher.data.model.fallbackFolderLabelFromDocId
import io.github.bonfiglioalessio.openlauncher.data.model.parseTreePathHint
import io.github.bonfiglioalessio.openlauncher.data.model.resolveFileMimeType
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import javax.inject.Inject
import javax.inject.Singleton

internal const val MAX_FILE_SEARCH_DEPTH = 6
internal const val MAX_INDEXED_SEARCH_FILES = 2_000
internal const val MAX_VISITED_SEARCH_DIRS = 200

internal data class TreeDocumentNode(
    val docId: String,
    val displayName: String,
    val mimeType: String?,
)

internal data class SearchRootDescriptor(
    val rootKey: String,
    val rootDocId: String,
    val rootLabel: String,
)

private data class TraversalFrame(
    val rootKey: String,
    val docId: String,
    val folderLabel: String,
    val depth: Int,
)

/**
 * Breadth-first traversal over SAF document trees with cancellation, hidden-entry filtering,
 * deduplication, and depth/file/directory caps.
 */
internal suspend fun collectSearchFiles(
    roots: List<SearchRootDescriptor>,
    listChildren: (rootKey: String, parentDocId: String) -> List<TreeDocumentNode>,
    buildDocumentUri: (rootKey: String, docId: String) -> String,
    maxDepth: Int = MAX_FILE_SEARCH_DEPTH,
    maxFiles: Int = MAX_INDEXED_SEARCH_FILES,
    maxDirs: Int = MAX_VISITED_SEARCH_DIRS,
): List<SearchFile> {
    if (roots.isEmpty() || maxFiles <= 0 || maxDirs <= 0) return emptyList()
    val queue = ArrayDeque<TraversalFrame>(roots.size)
    roots.forEach { root ->
        queue.addLast(
            TraversalFrame(
                rootKey = root.rootKey,
                docId = root.rootDocId,
                folderLabel = root.rootLabel,
                depth = 0,
            )
        )
    }

    val results = ArrayList<SearchFile>()
    val seenDocUris = HashSet<String>()
    var dirsVisited = 0

    while (queue.isNotEmpty() && dirsVisited < maxDirs && results.size < maxFiles) {
        currentCoroutineContext().ensureActive()
        val frame = queue.removeFirst()
        dirsVisited++

        val children = listChildren(frame.rootKey, frame.docId)
        for (node in children) {
            if (node.docId.isBlank() || node.displayName.isBlank()) continue
            if (node.displayName.startsWith(".")) continue

            if (node.mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                if (frame.depth < maxDepth && dirsVisited + queue.size < maxDirs) {
                    queue.addLast(
                        TraversalFrame(
                            rootKey = frame.rootKey,
                            docId = node.docId,
                            folderLabel = "${frame.folderLabel} / ${node.displayName}",
                            depth = frame.depth + 1,
                        )
                    )
                }
            } else {
                val docUri = buildDocumentUri(frame.rootKey, node.docId)
                if (seenDocUris.add(docUri)) {
                    results.add(
                        SearchFile(
                            uri = docUri,
                            name = node.displayName,
                            mimeType = node.mimeType,
                            folderLabel = frame.folderLabel,
                        )
                    )
                    if (results.size >= maxFiles) return results
                }
            }
        }
    }
    return results
}

/**
 * Opt-in folder-based file search using Android's Storage Access Framework (DocumentsContract).
 * Zero storage permissions are declared; filenames are indexed in memory only while Search is
 * open and are never written to disk.
 */
@Singleton
class FileSearchRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** Takes a persistable read grant for [treeUri]. Returns true if access is granted. */
    fun persistFolderAccess(treeUri: Uri): Boolean {
        val took = runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
            true
        }.getOrDefault(false)
        return took || hasReadGrant(treeUri)
    }

    /** Releases a previously persisted read grant for [uriString], ignoring failures. */
    fun releaseFolderAccess(uriString: String) {
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                Uri.parse(uriString),
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    /** Returns display metadata for the given SAF tree URIs, sorted by label then URI. */
    fun describeFolders(folderUris: Set<String>): List<SearchFolderInfo> {
        if (folderUris.isEmpty()) return emptyList()
        val persistedUris = persistedReadUris()
        return folderUris.map { uriString ->
            val treeUri = Uri.parse(uriString)
            val hasAccess = treeUri in persistedUris
            val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            val queriedName = if (hasAccess && rootDocId != null) {
                queryDisplayName(treeUri, rootDocId)
            } else {
                null
            }
            val label = queriedName ?: rootDocId?.let(::fallbackFolderLabelFromDocId) ?: uriString
            SearchFolderInfo(
                uri = uriString,
                label = label,
                pathHint = rootDocId?.let(::parseTreePathHint),
                hasAccess = hasAccess,
            )
        }.sortedWith(
            compareBy<SearchFolderInfo, String>(String.CASE_INSENSITIVE_ORDER) { it.label }
                .thenBy { it.uri }
        )
    }

    /** Scans all accessible folders in [folderUris] and returns indexed files. Call off the main thread. */
    suspend fun searchableFiles(folderUris: Set<String>): List<SearchFile> {
        if (folderUris.isEmpty()) return emptyList()
        val persistedUris = persistedReadUris()
        if (persistedUris.isEmpty()) return emptyList()

        val treeUrisByKey = HashMap<String, Uri>()
        val roots = ArrayList<SearchRootDescriptor>(folderUris.size)

        for (uriString in folderUris) {
            val treeUri = runCatching { Uri.parse(uriString) }.getOrNull() ?: continue
            if (treeUri !in persistedUris) continue
            val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: continue
            val label = queryDisplayName(treeUri, rootDocId) ?: fallbackFolderLabelFromDocId(rootDocId)
            treeUrisByKey[uriString] = treeUri
            roots.add(SearchRootDescriptor(rootKey = uriString, rootDocId = rootDocId, rootLabel = label))
        }

        if (roots.isEmpty()) return emptyList()

        return collectSearchFiles(
            roots = roots,
            listChildren = { rootKey, parentDocId ->
                val treeUri = treeUrisByKey[rootKey] ?: return@collectSearchFiles emptyList()
                queryChildren(treeUri, parentDocId)
            },
            buildDocumentUri = { rootKey, docId ->
                val treeUri = treeUrisByKey.getValue(rootKey)
                DocumentsContract.buildDocumentUriUsingTree(treeUri, docId).toString()
            },
        )
    }

    /** Opens [file] with the default app, granting temporary read access. */
    fun open(file: SearchFile): Boolean {
        val uri = runCatching { Uri.parse(file.uri) }.getOrNull() ?: return false
        val mime = resolveFileMimeType(file.mimeType, file.name) { ext ->
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        }
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            if (mime == "*/*") return false
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW)
                        .setDataAndType(uri, "*/*")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                )
            }.isSuccess
        } catch (_: Exception) {
            false
        }
    }

    private fun hasReadGrant(treeUri: Uri): Boolean = treeUri in persistedReadUris()

    private fun persistedReadUris(): Set<Uri> = runCatching {
        context.contentResolver.persistedUriPermissions
            .filter { it.isReadPermission }
            .mapTo(HashSet()) { it.uri }
    }.getOrDefault(emptySet())

    private fun queryDisplayName(treeUri: Uri, docId: String): String? = runCatching {
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        context.contentResolver.query(
            docUri,
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0)?.trim()?.takeIf { it.isNotEmpty() } else null
        }
    }.getOrNull()

    private fun queryChildren(treeUri: Uri, parentDocId: String): List<TreeDocumentNode> = runCatching {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        context.contentResolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
            ),
            null,
            null,
            null,
        )?.use { cursor ->
            val nodes = ArrayList<TreeDocumentNode>(cursor.count.coerceAtLeast(0))
            while (cursor.moveToNext()) {
                val docId = cursor.getString(0)?.takeIf { it.isNotBlank() } ?: continue
                val displayName = cursor.getString(1)?.trim()?.takeIf { it.isNotEmpty() } ?: continue
                val mimeType = if (cursor.isNull(2)) null else cursor.getString(2)
                nodes.add(TreeDocumentNode(docId = docId, displayName = displayName, mimeType = mimeType))
            }
            nodes
        }.orEmpty()
    }.getOrDefault(emptyList())
}
