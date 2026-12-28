package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable

/**
 * Snapshot of the Android 15+ Private Space profile as seen by the default launcher.
 *
 * @property isPresent a Private Space profile exists and is visible to this launcher
 *   (requires `ACCESS_HIDDEN_PROFILES` and the HOME role).
 * @property isLocked the profile is in quiet mode; its apps are not loaded at all.
 * @property isEntryHiddenWhenLocked the user enabled "Hide private space when it's locked"
 *   (API 36+), so no entry point may be shown while locked.
 * @property requiresDefaultHome true on Android 15+ when OpenLauncher is not the default Home app,
 *   so the drawer and Search can show a placeholder linking to Default Launcher settings.
 */
@Immutable
data class PrivateSpaceState(
    val isPresent: Boolean = false,
    val isLocked: Boolean = false,
    val isEntryHiddenWhenLocked: Boolean = false,
    val requiresDefaultHome: Boolean = false,
) {
    /** Whether the drawer may show the Private section (header and, when unlocked, its apps). */
    val showsSection: Boolean
        get() = (isPresent && !(isLocked && isEntryHiddenWhenLocked)) || requiresDefaultHome

    companion object {
        val Absent = PrivateSpaceState()
    }
}

/**
 * Whether [query] should show the Private Space action in Search.
 *
 * While Private Space is hidden and locked, only an exact normalized match against [label]
 * matches (same rule as hidden apps, so partial typing never reveals a hidden Private Space).
 * Otherwise, prefix or word-start matches of 4+ normalized characters also match.
 */
fun matchesPrivateSpaceSearch(
    query: String,
    state: PrivateSpaceState,
    label: String,
): Boolean {
    if (!state.isPresent && !state.requiresDefaultHome) return false
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return false
    val normalizedQuery = normalizeAppLabel(trimmed)
    val normalizedLabel = normalizeAppLabel(label)
    if (normalizedQuery.isEmpty() || normalizedLabel.isEmpty()) return false
    if (normalizedQuery == normalizedLabel) return true
    if (state.isLocked && state.isEntryHiddenWhenLocked) return false
    if (normalizedQuery.length < 4) return false
    return scoreAppSearchMatch(
        appLabel = label,
        normalizedLabel = normalizedLabel,
        rawQuery = trimmed,
        normalizedQuery = normalizedQuery,
    ) >= 80
}
