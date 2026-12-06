package net.zodac.dicefive.model

/**
 * How a scorecard box went, over one game or many: [filled] slots of it scored in, [scored] of them for points (anything
 * over 0). Statistics' Categories page shows each box's.
 */
data class BoxTally(val scored: Int, val filled: Int) {

    operator fun plus(other: BoxTally) = BoxTally(scored + other.scored, filled + other.filled)

    /** [scored] over [filled], as a whole percentage rounded half up; 0 when nothing was filled. */
    val scoredPercent: Int
        get() = if (filled == 0) 0 else ((scored * 200L + filled) / (filled * 2L)).toInt()
}

/**
 * Each box on this player's card that was in play, and how it went: every box but those switched off for the game
 * ([PlayerState.disabledCategories]).
 */
fun PlayerState.boxTallies(): Map<ScoreCategory, BoxTally> = categories
    .filterNot { isDisabled(it) }
    .associateWith { category -> scoresIn(category).let { scores -> BoxTally(scored = scores.count { it > 0 }, filled = scores.size) } }

/** [counts] (each face's, from 1) with every die in [values] added: a value past the end makes the list longer. */
fun addFaces(counts: List<Int>, values: List<Int>): List<Int> {
    if (values.isEmpty()) return counts
    val added = MutableList(maxOf(counts.size, values.max())) { counts.getOrElse(it) { 0 } }
    for (value in values) added[value - 1]++
    return added
}
