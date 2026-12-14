package net.zodac.dicefive.game

import kotlin.test.Test
import kotlin.test.assertEquals
import net.zodac.dicefive.model.GameState
import net.zodac.dicefive.model.PlayerState
import net.zodac.dicefive.model.PlayerType
import net.zodac.dicefive.model.ScoreCategory
import net.zodac.dicefive.model.TurnTimer
import net.zodac.dicefive.oneScoreEach

class NewTopScoreTest {

    private fun player(type: PlayerType, total: Int) =
        PlayerState(name = "P", type = type).let { it.copy(scorecard = it.scorecard + oneScoreEach(mapOf(ScoreCategory.CHANCE to total))) }

    private fun game(vararg players: PlayerState, over: Boolean = true) = GameState(players = players.toList(), isGameOver = over)

    @Test
    fun `a human winner above the board's best is marked - a runner-up, a CPU winner, or a level score is not`() {
        val state = game(player(PlayerType.HUMAN, 250), player(PlayerType.HUMAN, 300), player(PlayerType.AI, 200))
        assertEquals(setOf(1), newTopScoreSeats(state, setOf(120, 290)))
        assertEquals(emptySet(), newTopScoreSeats(state, setOf(300)), "level with the best doesn't top it")
        assertEquals(emptySet(), newTopScoreSeats(state, setOf(310)))
        // The runner-up's 250 tops a board of 240, but only a winner is marked.
        val cpuWon = game(player(PlayerType.HUMAN, 250), player(PlayerType.AI, 300))
        assertEquals(emptySet(), newTopScoreSeats(cpuWon, setOf(240)))
    }

    @Test
    fun `a solo game's player is marked - and every human of a true tie for the win`() {
        assertEquals(setOf(0), newTopScoreSeats(game(player(PlayerType.HUMAN, 200)), setOf(150)))
        assertEquals(setOf(0, 1), newTopScoreSeats(game(player(PlayerType.HUMAN, 200), player(PlayerType.HUMAN, 200)), setOf(150)))
    }

    @Test
    fun `nothing is marked on an empty or unread board - before the game is over - or with a modifier on`() {
        val state = game(player(PlayerType.HUMAN, 200))
        assertEquals(emptySet(), newTopScoreSeats(state, emptySet()))
        assertEquals(emptySet(), newTopScoreSeats(state, null))
        assertEquals(emptySet(), newTopScoreSeats(state.copy(isGameOver = false), setOf(150)))
        assertEquals(emptySet(), newTopScoreSeats(state.copy(turnTimer = TurnTimer.SECONDS_30), setOf(150)))
    }
}
