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
 */
@Immutable
data class PrivateSpaceState(
    val isPresent: Boolean = false,
    val isLocked: Boolean = false,
    val isEntryHiddenWhenLocked: Boolean = false,
) {
    /** Whether the drawer may show the Private section (header and, when unlocked, its apps). */
    val showsSection: Boolean
        get() = isPresent && !(isLocked && isEntryHiddenWhenLocked)

    companion object {
        val Absent = PrivateSpaceState()
    }
}
