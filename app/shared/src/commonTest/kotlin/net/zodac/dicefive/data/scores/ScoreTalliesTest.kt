package net.zodac.dicefive.data.scores

import kotlin.test.Test
import kotlin.test.assertEquals
import net.zodac.dicefive.model.BoxTally
import net.zodac.dicefive.model.GameMode
import net.zodac.dicefive.model.PlayerState
import net.zodac.dicefive.model.PlayerType
import net.zodac.dicefive.model.ScoreCategory
import net.zodac.dicefive.model.addFaces
import net.zodac.dicefive.model.boxTallies
import net.zodac.dicefive.ui.statistics.CategoryName
import net.zodac.dicefive.ui.statistics.CategoryRow
import net.zodac.dicefive.ui.statistics.categoryRows
import net.zodac.dicefive.ui.statistics.leastRolledFaces
import net.zodac.dicefive.ui.statistics.mostRolledFaces

/** A game's dice faces and box results: how they're counted, stored, added up, and laid out for the Categories tab. */
class ScoreTalliesTest {

    @Test
    fun `faces are added by value - a face past the end lengthens the list - and nothing landing changes nothing`() {
        assertEquals(listOf(1, 0, 0, 0, 0, 2), addFaces(emptyList(), listOf(6, 1, 6)))
        assertEquals(listOf(2, 0, 1, 0, 0, 2), addFaces(listOf(1, 0, 0, 0, 0, 2), listOf(3, 1)))
        assertEquals(listOf(1, 0, 0), addFaces(listOf(1, 0, 0), emptyList()))
        assertEquals(listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1), addFaces(emptyList(), listOf(20)))
    }

    @Test
    fun `a card's boxes - each box in play with its slots scored for points - one switched off left out`() {
        val player = PlayerState(name = "Sam", type = PlayerType.HUMAN, gameMode = GameMode.THIRD_WIND).let { player ->
            player.copy(scorecard = player.scorecard + mapOf(ScoreCategory.CHANCE to listOf(20, 0, 17), ScoreCategory.ONES to listOf(0)))
        }
        val tallies = player.boxTallies()
        assertEquals(BoxTally(scored = 2, filled = 3), tallies[ScoreCategory.CHANCE])
        assertEquals(BoxTally(scored = 0, filled = 1), tallies[ScoreCategory.ONES])
        assertEquals(player.categories, tallies.keys.toList())

        val hitList = PlayerState(name = "Sam", type = PlayerType.HUMAN, gameMode = GameMode.HIT_LIST, disabledCategories = setOf(ScoreCategory.TARGET_12))
        assertEquals(hitList.categories - ScoreCategory.TARGET_12, hitList.boxTallies().keys.toList())
    }

    @Test
    fun `a box's share scored is a whole percentage rounded half up - and none filled is none`() {
        assertEquals(63, BoxTally(scored = 5, filled = 8).scoredPercent)
        assertEquals(50, BoxTally(scored = 1, filled = 2).scoredPercent)
        assertEquals(67, BoxTally(scored = 2, filled = 3).scoredPercent)
        assertEquals(0, BoxTally(scored = 0, filled = 0).scoredPercent)
    }

    @Test
    fun `faces and boxes are stored as text and read back - empty and malformed read as none counted`() {
        assertEquals("12 0 9", encodeFaces(listOf(12, 0, 9)))
        assertEquals(listOf(12, 0, 9), decodeFaces("12 0 9"))
        val boxes = mapOf("CHANCE" to BoxTally(2, 3), "RETIRED_BOX" to BoxTally(0, 1))
        assertEquals("CHANCE:2:3 RETIRED_BOX:0:1", encodeBoxes(boxes))
        // A box this build doesn't know is kept.
        assertEquals(boxes, decodeBoxes(encodeBoxes(boxes)))
        assertEquals(listOf("CHANCE", "RETIRED_BOX"), decodeBoxes(encodeBoxes(boxes)).keys.toList())

        for (stored in listOf("", "1 x 3")) assertEquals(emptyList(), decodeFaces(stored))
        for (stored in listOf("", "CHANCE:2", "CHANCE:a:3", "CHANCE:1:1:1")) assertEquals(emptyMap(), decodeBoxes(stored))
        // Neither ever holds the cloud save's separators.
        for (text in listOf(encodeFaces(listOf(1, 2, 3)), encodeBoxes(boxes))) assertEquals(false, ',' in text || ';' in text)
    }

    @Test
    fun `tallies add up face by face and box by box - a box in one only kept - and known boxes come in card order`() {
        val sum = Tallies(listOf(1, 2), mapOf("CHANCE" to BoxTally(1, 1))) + Tallies(listOf(1, 1, 1), mapOf("ONES" to BoxTally(0, 1), "CHANCE" to BoxTally(0, 1)))
        assertEquals(listOf(2, 3, 1), sum.faces)
        assertEquals(mapOf("CHANCE" to BoxTally(1, 2), "ONES" to BoxTally(0, 1)), sum.boxes)
        assertEquals(listOf(ScoreCategory.ONES, ScoreCategory.CHANCE), sum.knownBoxes.keys.toList())
        assertEquals(emptyMap(), Tallies(boxes = mapOf("RETIRED_BOX" to BoxTally(1, 1))).knownBoxes)
    }

    @Test
    fun `the Categories rows - Hit List's targets one row where the first sits - none filled left out - every best tied marked`() {
        val rows = categoryRows(
            mapOf(
                ScoreCategory.TARGET_1 to BoxTally(1, 2),
                ScoreCategory.TARGET_2 to BoxTally(2, 2),
                ScoreCategory.ALIBI to BoxTally(2, 4),
                ScoreCategory.CHANCE to BoxTally(0, 0),
            ),
        )
        assertEquals(listOf(CategoryRow(CategoryName.Targets, BoxTally(3, 4), best = true), CategoryRow(CategoryName.Box(ScoreCategory.ALIBI), BoxTally(2, 4))), rows)

        // The same share: the one scored more often is best. The same share and count: both are.
        val tied = categoryRows(mapOf(ScoreCategory.ONES to BoxTally(1, 2), ScoreCategory.TWOS to BoxTally(2, 4), ScoreCategory.THREES to BoxTally(2, 4)))
        assertEquals(listOf(false, true, true), tied.map { it.best })
        assertEquals(emptyList(), categoryRows(emptyMap()))
    }

    @Test
    fun `the most rolled faces are every one tied for the most - and none when nothing was rolled`() {
        assertEquals(listOf(6), mostRolledFaces(listOf(3, 1, 4, 1, 5, 9)))
        assertEquals(listOf(2, 5), mostRolledFaces(listOf(1, 7, 0, 2, 7, 3)))
        assertEquals(emptyList(), mostRolledFaces(listOf(0, 0, 0, 0, 0, 0)))
        assertEquals(emptyList(), mostRolledFaces(emptyList()))
    }

    @Test
    fun `the least rolled faces are every one tied for the fewest - and none when every face was rolled as often or nothing was`() {
        assertEquals(listOf(2, 4), leastRolledFaces(listOf(3, 1, 4, 1, 5, 9)))
        assertEquals(listOf(3), leastRolledFaces(listOf(1, 7, 0, 2, 7, 3)))
        assertEquals(emptyList(), leastRolledFaces(listOf(4, 4, 4, 4, 4, 4)))
        assertEquals(emptyList(), leastRolledFaces(emptyList()))
    }
}
