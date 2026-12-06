package net.zodac.dicefive.ui.statistics

import net.zodac.dicefive.data.scores.PlayerStatistics
import net.zodac.dicefive.model.BoxTally
import net.zodac.dicefive.model.ModePage
import net.zodac.dicefive.model.ScoreCategory
import net.zodac.dicefive.model.ScoreRule

/** The cards on this page, of every player's [players]: their numbers on this page, those with no game there left out. */
fun ModePage.cards(players: List<PlayerStatistics>): List<PlayerStatistics> = when (this) {
    is ModePage.Mode -> players.mapNotNull { it.forMode(mode) }
    ModePage.Combined -> players
}

/** Every page's sort, from the sorts [stored] by page id; a page with none stored has the default. */
internal fun parseStatisticsSorts(stored: Map<String, String>): Map<ModePage, StatisticsSortOrder> =
    ModePage.all.associateWith { StatisticsSortOrder.parse(stored[it.stored]) }

/** The Statistics screen's tabs: each player's games, how each player's boxes have gone, and the faces their dice showed. */
enum class StatisticsTab { GAMES, CATEGORIES, DICE }

/** The cards on [tab] of this page: on [StatisticsTab.CATEGORIES] and [StatisticsTab.DICE], only the players with any counted on it. */
fun ModePage.cards(players: List<PlayerStatistics>, tab: StatisticsTab): List<PlayerStatistics> = cards(players).let { cards ->
    when (tab) {
        StatisticsTab.GAMES -> cards
        StatisticsTab.CATEGORIES -> cards.filter { it.boxes.isNotEmpty() }
        StatisticsTab.DICE -> cards.filter { player -> player.facesRolled.any { it > 0 } }
    }
}

/** What a row of the Categories tab's table is: a box, or every Hit List target together. */
sealed interface CategoryName {
    data class Box(val category: ScoreCategory) : CategoryName

    /** Hit List's targets, which call different hands each game, so are only told apart by where they sit. */
    data object Targets : CategoryName
}

/** One row of a Categories card: a box's results, and whether it's among the player's best. */
data class CategoryRow(val name: CategoryName, val tally: BoxTally, val best: Boolean = false)

/**
 * [boxes] as the Categories tab's rows, in card order: every Hit List target is one row, where the first one sits, and a
 * box never filled has none. The best are those scored in the largest share of their slots, and of those the most often;
 * every row equal on both is best.
 */
fun categoryRows(boxes: Map<ScoreCategory, BoxTally>): List<CategoryRow> {
    val rows = LinkedHashMap<CategoryName, BoxTally>()
    for ((category, tally) in boxes) {
        val name = if (category.rule is ScoreRule.Target) CategoryName.Targets else CategoryName.Box(category)
        rows[name] = rows[name]?.plus(tally) ?: tally
    }
    val filled = rows.filterValues { it.filled > 0 }
    val best = filled.values.maxWithOrNull(compareBy<BoxTally>({ it.scoredPercent }, { it.scored }))
    return filled.map { (name, tally) -> CategoryRow(name, tally, best = tally.scoredPercent == best?.scoredPercent && tally.scored == best.scored) }
}

/**
 * The faces (from 1) rolled least often in [counts], every one tied for it; none when nothing was rolled, or when every
 * face was rolled as often (they're all [mostRolledFaces]).
 */
fun leastRolledFaces(counts: List<Int>): List<Int> {
    val least = counts.minOrNull() ?: return emptyList()
    if (least == counts.max()) return emptyList()
    return counts.indices.filter { counts[it] == least }.map { it + 1 }
}

/** The faces (from 1) rolled most often in [counts], every one tied for it; none when nothing was rolled. */
fun mostRolledFaces(counts: List<Int>): List<Int> {
    val most = counts.maxOrNull()?.takeIf { it > 0 } ?: return emptyList()
    return counts.indices.filter { counts[it] == most }.map { it + 1 }
}
