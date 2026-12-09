package net.zodac.dicefive.game

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import net.zodac.dicefive.model.GameState
import net.zodac.dicefive.model.PlayerState
import net.zodac.dicefive.model.PlayerType
import net.zodac.dicefive.model.ScoreCategory
import net.zodac.dicefive.model.TurnTimer
import net.zodac.dicefive.oneScoreEach

class LeaderboardRowSeatTest {

    private fun player(type: PlayerType, total: Int) =
        PlayerState(name = "P", type = type).let { it.copy(scorecard = it.scorecard + oneScoreEach(mapOf(ScoreCategory.CHANCE to total))) }

    private fun game(vararg players: PlayerState) = GameState(players = players.toList(), isGameOver = true)

    @Test
    fun `the winner's seat - or, when a CPU won, the best-placed human's`() {
        assertEquals(1, leaderboardRowSeat(game(player(PlayerType.HUMAN, 20), player(PlayerType.HUMAN, 30))))
        assertEquals(2, leaderboardRowSeat(game(player(PlayerType.HUMAN, 10), player(PlayerType.AI, 30), player(PlayerType.HUMAN, 20))))
        // A solo game's one player.
        assertEquals(0, leaderboardRowSeat(game(player(PlayerType.HUMAN, 5))))
    }

    @Test
    fun `of humans in a true tie, the lowest seat`() {
        assertEquals(0, leaderboardRowSeat(game(player(PlayerType.HUMAN, 30), player(PlayerType.HUMAN, 30))))
    }

    @Test
    fun `none for a game with a modifier on - it's on no board`() {
        assertNull(leaderboardRowSeat(game(player(PlayerType.HUMAN, 30)).copy(turnTimer = TurnTimer.SECONDS_30)))
    }
}
