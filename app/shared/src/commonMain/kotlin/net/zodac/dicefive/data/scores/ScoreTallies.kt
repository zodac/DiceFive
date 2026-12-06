package net.zodac.dicefive.data.scores

import net.zodac.dicefive.model.BoxTally

// How a game's dice faces and box results are stored in its row (ScoreEntry.facesRolled, ScoreEntry.boxResults) and
// carried in the cloud save: plain text, with no comma or semicolon, the cloud save's separators. Empty for a game
// recorded before they were counted. A malformed value reads as empty, never failing the read.

private const val ITEM_SEPARATOR = ' '
private const val PART_SEPARATOR = ':'

/** Each face's count, face 1's first, space-separated: "12 9 10 8 11 10". */
internal fun encodeFaces(counts: List<Int>): String = counts.joinToString(ITEM_SEPARATOR.toString())

/** [encodeFaces] read back. */
internal fun decodeFaces(stored: String): List<Int> =
    if (stored.isEmpty()) emptyList() else stored.split(ITEM_SEPARATOR).map { it.toIntOrNull() ?: return emptyList() }

/** Each box by its stored id, with how many slots scored points and how many were filled: "ONES:1:1 CHANCE:1:1". */
internal fun encodeBoxes(boxes: Map<String, BoxTally>): String =
    boxes.entries.joinToString(ITEM_SEPARATOR.toString()) { (id, tally) -> "$id$PART_SEPARATOR${tally.scored}$PART_SEPARATOR${tally.filled}" }

/** [encodeBoxes] read back, by stored id, in the order they were written; an id this build doesn't know is kept. */
internal fun decodeBoxes(stored: String): Map<String, BoxTally> {
    if (stored.isEmpty()) return emptyMap()
    return stored.split(ITEM_SEPARATOR).associate { item ->
        val parts = item.split(PART_SEPARATOR)
        val scored = parts.getOrNull(1)?.toIntOrNull()
        val filled = parts.getOrNull(2)?.toIntOrNull()
        if (parts.size != 3 || scored == null || filled == null) return emptyMap()
        parts[0] to BoxTally(scored, filled)
    }
}
