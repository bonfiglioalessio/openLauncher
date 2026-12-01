package com.ykatchou.ylauncher.data.model

import android.os.UserHandle
import androidx.compose.runtime.Immutable
import java.text.Normalizer

private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
private val NON_ALNUM_REGEX = Regex("[^\\p{Alnum}]")

/**
 * Normalizes an app label for diacritic-insensitive search: decomposes Unicode accents,
 * removes punctuation/whitespace, and lowercases.
 */
fun normalizeAppLabel(text: String): String {
    if (text.isBlank()) return ""
    val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
    return DIACRITICS_REGEX.replace(decomposed, "")
        .let { NON_ALNUM_REGEX.replace(it, "") }
        .lowercase()
}

/**
 * Computes the A-Z or '#' section header character for an app label after stripping accents.
 */
fun computeSectionChar(label: String): Char {
    val trimmed = label.trimStart()
    if (trimmed.isEmpty()) return '#'
    val decomposed = Normalizer.normalize(trimmed.substring(0, 1), Normalizer.Form.NFD)
    val stripped = DIACRITICS_REGEX.replace(decomposed, "")
    val ch = stripped.firstOrNull()?.uppercaseChar() ?: return '#'
    return if (ch in 'A'..'Z') ch else '#'
}

@Immutable
data class AppInfo(
    val appLabel: String,
    val packageName: String,
    val activityClassName: String?,
    val userHandle: UserHandle,
    val userSerialNumber: Long = 0L,
    /** Pre-computed NFD-normalized, punctuation-stripped lowercase label for fast search. */
    val normalizedLabel: String = normalizeAppLabel(appLabel),
    /** Pre-computed section bucket ('A'..'Z' or '#'). */
    val sectionChar: Char = computeSectionChar(appLabel),
    val firstInstallTime: Long = 0L,
    val isSystemApp: Boolean = false,
) : Comparable<AppInfo> {
    val appKey: String get() = "$packageName|$userSerialNumber"

    override fun compareTo(other: AppInfo): Int =
        appLabel.compareTo(other.appLabel, ignoreCase = true)
}
