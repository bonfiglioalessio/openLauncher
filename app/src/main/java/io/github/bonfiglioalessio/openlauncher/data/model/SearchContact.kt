package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable

/** A contact offered in Search results. Read while Search is open and kept in memory only. */
@Immutable
data class SearchContact(
    val id: Long,
    val lookupKey: String,
    val name: String,
    val normalizedName: String = normalizeAppLabel(name),
)

/** Most contact rows shown under the app results. */
const val MAX_SEARCH_CONTACTS = 5

/**
 * Contacts of [contacts] whose name matches [query], best first, at most [limit]. Uses the app
 * scorer; one- and two-letter queries only keep word-start and initials matches.
 */
fun matchSearchContacts(
    query: String,
    contacts: List<SearchContact>,
    limit: Int = MAX_SEARCH_CONTACTS,
): List<SearchContact> {
    val trimmed = query.trim()
    if (trimmed.isEmpty() || contacts.isEmpty()) return emptyList()
    val normalized = normalizeAppLabel(trimmed)
    if (normalized.isEmpty()) return emptyList()
    val minScore = if (normalized.length < 3) 60 else 40
    return contacts
        .mapNotNull { contact ->
            val score = scoreAppSearchMatch(contact.name, contact.normalizedName, trimmed, normalized)
            if (score >= minScore) score to contact else null
        }
        .sortedWith(
            compareByDescending<Pair<Int, SearchContact>> { it.first }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.second.name }
        )
        .take(limit)
        .map { it.second }
}
