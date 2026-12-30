package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable

enum class QuickChipAction(val id: String) {
    ALL_APPS("all_apps"),
    TIMELINE("timeline"),
    HUB("hub"),
    WIDGETS("widgets"),
    ADD_TODO("add_todo"),
    TORCH("torch"),
    SEARCH("search"),
    SETTINGS("settings");

    companion object {
        fun fromId(id: String): QuickChipAction? = entries.firstOrNull { it.id == id }
    }
}

@Immutable
sealed interface QuickChip {
    val storageKey: String

    @Immutable
    data class Action(val action: QuickChipAction) : QuickChip {
        override val storageKey: String get() = "action:${action.id}"
    }

    @Immutable
    data class App(val appKey: String) : QuickChip {
        override val storageKey: String get() = "app:$appKey"
    }
}

val DEFAULT_QUICK_CHIPS: List<QuickChip> = listOf(
    QuickChip.Action(QuickChipAction.ALL_APPS),
    QuickChip.Action(QuickChipAction.TIMELINE),
    QuickChip.Action(QuickChipAction.HUB),
    QuickChip.Action(QuickChipAction.ADD_TODO),
)

fun serializeQuickChips(chips: List<QuickChip>): String =
    chips.distinctBy { it.storageKey }.joinToString(separator = "\n") { it.storageKey }

fun parseQuickChips(raw: String?): List<QuickChip> {
    if (raw == null) return DEFAULT_QUICK_CHIPS
    if (raw.isEmpty()) return emptyList()

    val seen = HashSet<String>()
    val result = ArrayList<QuickChip>()
    for (token in raw.split('\n')) {
        val trimmed = token.trim()
        if (trimmed.isEmpty()) continue
        val chip = when {
            trimmed.startsWith("action:") -> {
                val id = trimmed.removePrefix("action:")
                QuickChipAction.fromId(id)?.let { QuickChip.Action(it) }
            }
            trimmed.startsWith("app:") -> {
                val appKey = trimmed.removePrefix("app:").trim()
                if (appKey.isNotEmpty() && appKey.contains('|')) {
                    QuickChip.App(appKey)
                } else {
                    null
                }
            }
            else -> null
        } ?: continue
        if (seen.add(chip.storageKey)) {
            result.add(chip)
        }
    }
    return result
}

/** Where the quick chips bar sits on Home. */
enum class QuickChipsPlacement(val id: String) {
    TOP("top"),
    BELOW_CLOCK("below_clock"),
    ABOVE_FAVORITES("above_favorites"),
    BOTTOM("bottom");

    companion object {
        fun fromId(id: String?): QuickChipsPlacement =
            entries.firstOrNull { it.id == id } ?: BOTTOM
    }
}

/** Corner shape of quick chip items. */
enum class QuickChipsShape(val id: String) {
    SQUARE("square"),
    ROUNDED("rounded"),
    PILL("pill");

    companion object {
        fun fromId(id: String?): QuickChipsShape =
            entries.firstOrNull { it.id == id } ?: ROUNDED
    }
}

/** Horizontal alignment of quick chips when they fit on one line. */
enum class QuickChipsAlignment(val id: String) {
    START("start"),
    CENTER("center");

    companion object {
        fun fromId(id: String?): QuickChipsAlignment =
            entries.firstOrNull { it.id == id } ?: START
    }
}

/** What each quick chip displays: icon and text, icon only, or text only. */
enum class QuickChipsDisplayMode(val id: String) {
    DEFAULT("default"),
    ICONS_ONLY("icons_only"),
    TEXT_ONLY("text_only");

    val showIcon: Boolean get() = this != TEXT_ONLY
    val showText: Boolean get() = this != ICONS_ONLY

    companion object {
        fun fromId(id: String?): QuickChipsDisplayMode =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
