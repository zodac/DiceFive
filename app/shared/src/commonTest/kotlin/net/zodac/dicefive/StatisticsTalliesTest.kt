package net.zodac.dicefive

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlin.test.Test
import kotlin.test.assertEquals
import net.zodac.dicefive.data.InMemoryPreferences
import net.zodac.dicefive.data.scores.InMemoryScoreDao
import net.zodac.dicefive.data.scores.ScoreEntry
import net.zodac.dicefive.data.scores.ScoreRepository
import net.zodac.dicefive.data.settings.SettingsRepository
import net.zodac.dicefive.model.GameMode
import net.zodac.dicefive.model.ModePage
import net.zodac.dicefive.ui.statistics.StatisticsScreen
import net.zodac.dicefive.ui.statistics.StatisticsTab
import net.zodac.dicefive.ui.statistics.StatisticsViewModel
import net.zodac.dicefive.ui.theme.DiceFiveTheme

/** Statistics' dice faces and its Categories tab: what they show and what TalkBack says, word for word. */
class StatisticsTalliesTest : UiTest() {

    private val showcase = Showcase { compose }

    private fun game(at: Long, mode: GameMode, faces: String, boxes: String, name: String = "Sam") = ScoreEntry(
        playerName = name, score = 200, timestampEpochMillis = at, won = null, isPrimaryPlayer = true, fiveOfAKindCount = 0, zeroedCategoryCount = 0,
        upperSectionTotal = 0, chanceScore = 0, threeOfAKindScore = 0, fourOfAKindScore = 0, gameModeId = mode.id, facesRolled = faces, boxResults = boxes,
    )

    private fun screen(vararg games: ScoreEntry): StatisticsViewModel {
        val viewModel = StatisticsViewModel(ScoreRepository(InMemoryScoreDao(games.toList())), SettingsRepository(InMemoryPreferences()))
        showcase.show { DiceFiveTheme { StatisticsScreen(viewModel = viewModel, onBack = {}) } }
        return viewModel
    }

    private fun tab(name: String) = compose.onNode(hasText(name) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))

    @Test
    fun `the three tabs say their place - Games selected first - and Categories swaps the cards for each player's boxes`() = uiTest(TestScreen(400, 3000)) {
        screen(game(1_000L, GameMode.STANDARD, "1 0 2 0 0 3", "ONES:1:2 CHANCE:2:2"))
        val tabs = listOf("Games", "Categories", "Dice").map { tab(it).fetchSemanticsNode().config }
        assertEquals(listOf(true, false, false), tabs.map { it[SemanticsProperties.Selected] })
        assertEquals(listOf(0, 1, 2), tabs.map { it[SemanticsProperties.CollectionItemInfo].columnIndex })
        // A Games card has no dice faces: they have a tab of their own.
        compose.onAllNodes(hasContentDescription("Dice faces", substring = true)).assertCountEquals(0)
        val row = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.CollectionInfo) and
            SemanticsMatcher("three columns") { it.config[SemanticsProperties.CollectionInfo].columnCount == 3 })
        assertEquals(1, row.fetchSemanticsNode().config[SemanticsProperties.CollectionInfo].rowCount)

        tab("Categories").performClick()
        compose.waitForIdle()
        assertEquals(true, tab("Categories").fetchSemanticsNode().config[SemanticsProperties.Selected])
        compose.onNodeWithContentDescription("Sam. Best category Chance.").assertExists()
        compose.onNodeWithText("Best: Chance", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("Ones: 1 of 2 scored, 50%.").assertExists()
        compose.onNodeWithContentDescription("Chance: 2 of 2 scored, 100%. Best category.").assertExists()
        // The headings are silent.
        compose.onAllNodesWithText("Category").assertCountEquals(0)
    }

    @Test
    fun `a Dice card says the most rolled - its faces one stop - every face's count then the most rolled - D20's twenty on its page - Combined's six-sided only`() =
        uiTest(TestScreen(400, 3000)) {
            val viewModel = screen(
                game(1_000L, GameMode.STANDARD, "1 0 2 0 0 3", ""),
                game(2_000L, GameMode.D20, (1..20).joinToString(" ") { if (it == 7 || it == 13) "4" else "1" }, ""),
            )
            tab("Dice").performClick()
            compose.waitForIdle()
            compose.onNodeWithContentDescription("Sam. Most rolled 6.").assertExists()
            compose.onNodeWithText("Most rolled: 6", useUnmergedTree = true).assertExists()
            compose.onNodeWithContentDescription(
                "Dice faces: 1 rolled 1 time, 2 rolled 0 times, 3 rolled 2 times, 4 rolled 0 times, 5 rolled 0 times, and 6 rolled 3 times. " +
                    "Most rolled: 6. Least rolled: 2, 4, and 5.",
            ).assertExists()
            compose.onNodeWithText("Dice faces", useUnmergedTree = true).assertExists()

            viewModel.selectPage(ModePage.Mode(GameMode.D20))
            compose.waitForIdle()
            val d20 = (1..19).joinToString(", ") { face -> "$face rolled ${if (face == 7 || face == 13) "4 times" else "1 time"}" } + ", and 20 rolled 1 time"
            compose.onNodeWithContentDescription("Dice faces: $d20. Most rolled: 7 and 13. Least rolled: ${(1..20).filter { it != 7 && it != 13 }.joinToString(", ").replace(", 20", ", and 20")}.").assertExists()
            compose.onNodeWithContentDescription("Sam. Most rolled 7 and 13.").assertExists()

            viewModel.selectPage(ModePage.Combined)
            compose.waitForIdle()
            compose.onNodeWithContentDescription("Faces of six-sided dice:", substring = true).assertExists()
            compose.onNodeWithText("Dice faces (six-sided dice)", useUnmergedTree = true).assertExists()
        }

    @Test
    fun `a game recorded before faces and boxes were counted has a Games card - and a Categories or Dice page with none says so`() = uiTest(TestScreen(400, 3000)) {
        val viewModel = screen(game(1_000L, GameMode.STANDARD, "", ""))
        compose.onNodeWithContentDescription("Sam. Best score 200.").assertExists()
        viewModel.selectTab(StatisticsTab.CATEGORIES)
        compose.waitForIdle()
        compose.onNodeWithText("No category results in Standard yet. They are counted for games finished from this update on.").assertExists()
        viewModel.selectTab(StatisticsTab.DICE)
        compose.waitForIdle()
        compose.onNodeWithText("No dice faces in Standard yet. They are counted for games finished from this update on.").assertExists()
    }

    @Test
    fun `Hit List's targets are one row - and Combined puts a box's games in every mode together`() = uiTest(TestScreen(400, 3000)) {
        val viewModel = screen(
            game(1_000L, GameMode.HIT_LIST, "", "TARGET_1:1:1 TARGET_2:0:1 ALIBI:1:1"),
            game(2_000L, GameMode.STANDARD, "", "CHANCE:1:1"),
            game(3_000L, GameMode.QUICKFIRE, "", "CHANCE:0:1"),
        )
        viewModel.selectTab(StatisticsTab.CATEGORIES)
        viewModel.selectPage(ModePage.Mode(GameMode.HIT_LIST))
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Targets: 1 of 2 scored, 50%.").assertExists()
        compose.onNodeWithContentDescription("Alibi: 1 of 1 scored, 100%. Best category.").assertExists()

        viewModel.selectPage(ModePage.Combined)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Chance: 1 of 2 scored, 50%.").assertExists()
    }
}
