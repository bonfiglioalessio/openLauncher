package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable

/** A file inside a user-picked SAF folder offered in Search results. Kept in memory only. */
@Immutable
data class SearchFile(
    val uri: String,
    val name: String,
    val mimeType: String? = null,
    val folderLabel: String,
    val normalizedName: String = normalizeAppLabel(name),
)

/** Summary of a user-picked SAF folder shown in Settings. */
@Immutable
data class SearchFolderInfo(
    val uri: String,
    val label: String,
    val pathHint: String?,
    val hasAccess: Boolean,
)

/** Most file rows shown under the app, contact, and shortcut results. */
const val MAX_SEARCH_FILES = 5

/** Maximum number of SAF folders a user can add for opt-in file search. */
const val MAX_SEARCH_FILE_FOLDERS = 10

/**
 * Files of [files] whose name matches [query], best first, at most [limit]. Uses the app scorer;
 * one- and two-letter queries only keep word-start and initials matches.
 */
fun matchSearchFiles(
    query: String,
    files: List<SearchFile>,
    limit: Int = MAX_SEARCH_FILES,
): List<SearchFile> {
    val trimmed = query.trim()
    if (trimmed.isEmpty() || files.isEmpty()) return emptyList()
    val normalized = normalizeAppLabel(trimmed)
    if (normalized.isEmpty()) return emptyList()
    val minScore = if (normalized.length < 3) 60 else 40
    return files
        .mapNotNull { file ->
            val score = scoreAppSearchMatch(file.name, file.normalizedName, trimmed, normalized)
            if (score >= minScore) score to file else null
        }
        .sortedWith(
            compareByDescending<Pair<Int, SearchFile>> { it.first }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.second.name }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.second.folderLabel }
        )
        .take(limit)
        .map { it.second }
}

/** Extracts a readable path hint from a SAF tree document ID (e.g. "primary:Documents/Work" -> "Documents/Work"). */
fun parseTreePathHint(treeDocumentId: String): String? {
    val pathPart = if (':' in treeDocumentId) treeDocumentId.substringAfter(':') else treeDocumentId
    val trimmed = pathPart.trim().trim('/')
    return trimmed.takeIf { it.isNotEmpty() }
}

/** Derives a fallback display label from a SAF tree document ID when the provider cannot be queried. */
fun fallbackFolderLabelFromDocId(treeDocumentId: String): String {
    val pathHint = parseTreePathHint(treeDocumentId)
    val lastSegment = pathHint?.substringAfterLast('/')?.trim().orEmpty()
    if (lastSegment.isNotEmpty()) return lastSegment
    return treeDocumentId.substringBefore(':').ifBlank { treeDocumentId }
}

/**
 * Picks the best MIME type to open [fileName]. Trusts a specific [reportedMimeType]; otherwise
 * falls back to [extensionLookup] by file extension, then to [reportedMimeType] or wildcard.
 */
fun resolveFileMimeType(
    reportedMimeType: String?,
    fileName: String,
    extensionLookup: (String) -> String?,
): String {
    val reported = reportedMimeType?.trim()?.takeIf { it.isNotEmpty() }
    if (reported != null && reported != "*/*" && reported != "application/octet-stream") {
        return reported
    }
    val lastDot = fileName.lastIndexOf('.')
    if (lastDot > 0 && lastDot < fileName.lastIndex) {
        val ext = fileName.substring(lastDot + 1).lowercase()
        val inferred = extensionLookup(ext)?.trim()?.takeIf { it.isNotEmpty() }
        if (inferred != null) return inferred
    }
    return reported ?: "*/*"
}
