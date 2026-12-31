package com.ludoshareef.app.ui

/** A fold that divides the screen, in dp from the top left of the usable area. */
data class Fold(val isHorizontal: Boolean, val start: Float, val end: Float)

/**
 * Where the board and controls go. When [isBeside], controls are to the right of the board, else below it.
 * [splitStart] and [splitEnd] are set when a fold decides the split: the board stays before the first and the
 * controls after the second.
 */
data class GameLayout(
    val isBeside: Boolean,
    val board: Float,
    val panel: Float,
    val splitStart: Float? = null,
    val splitEnd: Float? = null,
)

private const val GAP = 12f
private const val BELOW_CONTROLS = 262f
private const val TABLETOP_CONTROLS = 210f

/** Pure, so every posture can be tested without a device. See docs/architecture.md. */
fun chooseLayout(width: Float, height: Float, fold: Fold? = null): GameLayout {
    if (fold != null) {
        if (fold.isHorizontal && fold.start >= 200f && height - fold.end >= TABLETOP_CONTROLS) {
            val board = minOf(width, fold.start) - 2 * GAP
            return GameLayout(false, board, width - 2 * GAP, fold.start, fold.end)
        }
        if (!fold.isHorizontal && fold.start >= 240f && width - fold.end >= 240f) {
            val board = minOf(fold.start, height) - 2 * GAP
            return GameLayout(true, board, minOf(width - fold.end - 2 * GAP, 420f), fold.start, fold.end)
        }
    }
    val panel = (width * 0.28f).coerceIn(300f, 340f)
    val below = minOf(width - 2 * GAP, height - BELOW_CONTROLS)
    val beside = minOf(width - panel - 3 * GAP, height - 2 * GAP)
    return if (beside > below) GameLayout(true, maxOf(beside, 200f), panel)
    else GameLayout(false, maxOf(below, 200f), maxOf(below, 200f))
}
