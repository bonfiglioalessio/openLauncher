package io.github.bonfiglioalessio.openlauncher.data.model

const val MIN_MINDFUL_DELAY_SECONDS = 2
const val MAX_MINDFUL_DELAY_SECONDS = 15
const val DEFAULT_MINDFUL_DELAY_SECONDS = 3

fun clampMindfulDelaySeconds(seconds: Int): Int =
    seconds.coerceIn(MIN_MINDFUL_DELAY_SECONDS, MAX_MINDFUL_DELAY_SECONDS)

/** Returns true when launching [app] should pause behind the mindful delay countdown. */
fun shouldTriggerMindfulDelay(
    enabled: Boolean,
    selectedAppKeys: Set<String>,
    app: AppInfo,
): Boolean = enabled && !app.isPrivateSpace && app.appKey in selectedAppKeys

/**
 * Keeps only valid profile-scoped `package|userSerial` keys and drops any Private Space keys.
 */
fun sanitizeMindfulDelayAppKeys(
    keys: Set<String>,
    privateAppKeys: Set<String>,
): Set<String> {
    if (keys.isEmpty()) return emptySet()
    val result = LinkedHashSet<String>()
    for (raw in keys) {
        val clean = raw.trim()
        val split = clean.lastIndexOf('|')
        if (split <= 0 || split >= clean.lastIndex) continue
        val pkg = clean.substring(0, split).trim()
        val serial = clean.substring(split + 1).trim()
        if (pkg.isEmpty() || serial.isEmpty()) continue
        val normalized = "$pkg|$serial"
        if (normalized !in privateAppKeys) {
            result.add(normalized)
        }
    }
    return result
}

/** Ceilings remaining milliseconds into whole seconds for display (`2001ms -> 3s`, `0ms -> 0s`). */
fun mindfulDelayRemainingSeconds(remainingMs: Long): Int =
    if (remainingMs <= 0L) 0 else ((remainingMs + 999L) / 1_000L).toInt()

/** Normalized countdown progress from `0f` (just started) to `1f` (finished). */
fun mindfulDelayProgress(remainingMs: Long, totalMs: Long): Float =
    if (totalMs <= 0L) 1f else (1f - remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
