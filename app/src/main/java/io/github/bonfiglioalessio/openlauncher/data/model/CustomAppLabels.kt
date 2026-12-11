package io.github.bonfiglioalessio.openlauncher.data.model

/** Longest name the user can give an app, so rows and folder previews stay readable. */
const val MAX_CUSTOM_APP_LABEL_LENGTH = 40

/** Separates the app key from the label in a stored entry; it never appears in a label. */
private const val ENTRY_SEPARATOR = '\u001F'

private val CONTROL_CHARS_REGEX = Regex("\\p{Cntrl}+")

/** Cleans a typed name: no control characters or line breaks, trimmed, capped in length. */
fun sanitizeCustomAppLabel(raw: String): String =
    CONTROL_CHARS_REGEX.replace(raw, " ").trim().take(MAX_CUSTOM_APP_LABEL_LENGTH).trim()

/** Stores `appKey -> label` as a string set, the format DataStore keeps natively. */
fun encodeCustomAppLabels(labels: Map<String, String>): Set<String> =
    labels.mapNotNullTo(HashSet(labels.size)) { (key, label) ->
        val clean = sanitizeCustomAppLabel(label)
        if (key.isBlank() || clean.isEmpty()) null else "$key$ENTRY_SEPARATOR$clean"
    }

fun decodeCustomAppLabels(entries: Set<String>): Map<String, String> {
    if (entries.isEmpty()) return emptyMap()
    val result = HashMap<String, String>(entries.size)
    for (entry in entries) {
        val split = entry.indexOf(ENTRY_SEPARATOR)
        if (split <= 0) continue
        val label = entry.substring(split + 1)
        if (label.isNotBlank()) result[entry.substring(0, split)] = label
    }
    return result
}

/** The same app shown under [label]: search, A–Z section and sorting all follow the new name. */
fun AppInfo.withCustomLabel(label: String): AppInfo = copy(
    appLabel = label,
    normalizedLabel = normalizeAppLabel(label),
    sectionChar = computeSectionChar(label),
    systemLabel = systemLabel,
)

/**
 * Applies the user's names to [apps] and re-sorts them by the visible label. Returns [apps]
 * itself when nothing changes. Private Space apps are never renamed: their names are not persisted.
 */
fun applyCustomAppLabels(apps: List<AppInfo>, labels: Map<String, String>): List<AppInfo> {
    if (labels.isEmpty() || apps.isEmpty()) return apps
    var changed = false
    val renamed = apps.map { app ->
        val label = labels[app.appKey]
        if (label == null || app.isPrivateSpace || label == app.appLabel) {
            app
        } else {
            changed = true
            app.withCustomLabel(label)
        }
    }
    return if (changed) renamed.sorted() else apps
}
