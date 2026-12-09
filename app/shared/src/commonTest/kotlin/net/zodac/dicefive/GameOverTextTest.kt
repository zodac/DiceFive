package net.zodac.dicefive

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlin.test.Test
import kotlin.test.assertEquals
import net.zodac.dicefive.game.GameEngine
import net.zodac.dicefive.model.GameMode
import net.zodac.dicefive.model.PlayerConfig
import net.zodac.dicefive.model.PlayerType
import net.zodac.dicefive.model.ScoreCategory
import net.zodac.dicefive.platform.LocalPlatformServices
import net.zodac.dicefive.platform.SilentPlatformServices
import net.zodac.dicefive.ui.game.GameOverScreen
import net.zodac.dicefive.ui.theme.DiceFiveTheme

/** The results page's words: its title and buttons, the winner's card, and why a tie went the way it did. */
class GameOverTextTest : UiTest() {

    private val showcase = Showcase { compose }

    private fun show(scores: List<Map<ScoreCategory, Int>>, showLeaderboard: Boolean = false, onLeaderboard: (() -> Unit)? = null) {
        val configs = scores.indices.map { PlayerConfig(slot = it + 1, type = PlayerType.HUMAN, name = "Player${it + 1}") }
        val started = GameEngine.newGame(configs, GameMode.STANDARD)
        val state = started.copy(
            players = started.players.mapIndexed { index, player ->
                player.copy(scorecard = player.scorecard + scores[index].mapValues { listOf(it.value) })
            },
        )
        showcase.show {
            CompositionLocalProvider(LocalPlatformServices provides SilentPlatformServices) {
                DiceFiveTheme {
                    GameOverScreen(
                        state = state,
                        onBackToMenu = {},
                        onPlayAgain = {},
                        onReviewScorecards = {},
                        showLeaderboard = showLeaderboard,
                        onLeaderboard = onLeaderboard,
                    )
                }
            }
        }
    }

    @Test
    fun `the page is titled Game Over with its three buttons - the winner's card says Winner - and a tie on score says what decided it`() = uiTest {
        show(listOf(mapOf(ScoreCategory.CHANCE to 25), mapOf(ScoreCategory.CHANCE to 10)))
        listOf("Game Over", "Review", "Main Menu", "Play Again").forEach { compose.onNodeWithText(it).assertExists() }
        // Review says what it reviews; with no Leaderboard asked for, there's none.
        compose.onNodeWithContentDescription("Review Scorecards").assertHasClickAction()
        compose.onAllNodesWithText("Leaderboard").assertCountEquals(0)
        // On the trophy as well.
        compose.onNodeWithText("Winner").assertExists()
        compose.onNodeWithContentDescription("Winner", useUnmergedTree = true).assertExists()

        // Same total, but the first player zeroed a box the second left empty: more zeroed categories wins the tie.
        show(listOf(mapOf(ScoreCategory.CHANCE to 20, ScoreCategory.ONES to 0), mapOf(ScoreCategory.CHANCE to 20)))
        compose.onNodeWithText("Won on more zeroed categories").assertExists()
    }

    @Test
    fun `Leaderboard sits beside Review - disabled until the game's row is known - then opens it`() = uiTest {
        var opened = 0
        show(listOf(mapOf(ScoreCategory.CHANCE to 25)), showLeaderboard = true)
        compose.onNode(hasText("Leaderboard") and hasClickAction()).assertIsNotEnabled()

        show(listOf(mapOf(ScoreCategory.CHANCE to 25)), showLeaderboard = true, onLeaderboard = { opened++ })
        compose.onNode(hasText("Leaderboard") and hasClickAction()).assertIsEnabled().performClick()
        assertEquals(1, opened)
    }
}
