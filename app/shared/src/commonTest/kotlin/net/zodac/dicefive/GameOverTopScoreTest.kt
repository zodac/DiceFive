package net.zodac.dicefive

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import kotlin.test.Test
import net.zodac.dicefive.game.GameEngine
import net.zodac.dicefive.model.GameMode
import net.zodac.dicefive.model.GameState
import net.zodac.dicefive.model.PlayerConfig
import net.zodac.dicefive.model.PlayerType
import net.zodac.dicefive.model.ScoreCategory
import net.zodac.dicefive.platform.LocalPlatformServices
import net.zodac.dicefive.platform.SilentPlatformServices
import net.zodac.dicefive.ui.game.GameOverScreen
import net.zodac.dicefive.ui.theme.DiceFiveTheme

/** Game Over's gold band on a winner whose score tops the board: there, and read, for the seats it's given alone. */
class GameOverTopScoreTest : UiTest() {

    private val showcase = Showcase { compose }

    private val finished: GameState = GameEngine.newGame(
        listOf(PlayerConfig(slot = 1, type = PlayerType.HUMAN, name = "Sam"), PlayerConfig(slot = 2, type = PlayerType.HUMAN, name = "Ada")),
        GameMode.STANDARD,
    ).let { game ->
        val totals = listOf(312, 241)
        game.copy(isGameOver = true, players = game.players.mapIndexed { seat, player -> player.copy(scorecard = player.scorecard + oneScoreEach(mapOf(ScoreCategory.CHANCE to totals[seat]))) })
    }

    private fun show(topScoreSeats: Set<Int>) = showcase.show {
        CompositionLocalProvider(LocalPlatformServices provides SilentPlatformServices) {
            DiceFiveTheme {
                GameOverScreen(state = finished, onBackToMenu = {}, onPlayAgain = {}, onReviewScorecards = {}, celebrate = false, newTopScoreSeats = topScoreSeats)
            }
        }
    }

    @Test
    fun `the band is on a winner whose score tops the board, and nowhere else`() = uiTest {
        show(topScoreSeats = setOf(0))
        compose.onNodeWithText("New top score").assertExists()

        show(topScoreSeats = emptySet())
        compose.onAllNodesWithText("New top score").assertCountEquals(0)
    }
}
