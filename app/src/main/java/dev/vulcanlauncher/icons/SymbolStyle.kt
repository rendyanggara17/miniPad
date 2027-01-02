package dev.vulcanlauncher.icons

/**
 * Original drawing styles for the launcher's own [Symbol] set. Both are drawn from the same 24-unit paths in code; no
 * third-party icon font or asset is bundled.
 */
enum class SymbolStyle(val key: String, val strokeWidth: Float, val dotScale: Float) {
    /** Fine rounded lines, the original MiniPad/Vulcan look. */
    OUTLINE("outline", 2f, 1f),
    /** Heavier rounded lines and dots for a bolder, friendlier icon set. */
    BOLD("bold", 2.8f, 1.2f),
}

/** Parses a stored `iconStyle` value; unknown or missing values fall back to [SymbolStyle.OUTLINE]. */
fun symbolStyleOf(value: String?): SymbolStyle =
    SymbolStyle.values().firstOrNull { it.key == value } ?: SymbolStyle.OUTLINE
