package net.zodac.dicefive.game

import net.zodac.dicefive.model.GameState
import net.zodac.dicefive.model.PlayerType

/**
 * The winners of a finished game whose score tops its mode's board, for Game Over to mark: each human ranked 1st by
 * [TieBreak.rank] (every one of a true tie) whose [net.zodac.dicefive.model.PlayerState.totalScore] is above every score
 * in [onLeaderboard] - that board's scores as the game began. A solo game's lone player counts. A score level with the
 * board's best doesn't top it, and an empty board has nothing to top. Nothing is marked while [onLeaderboard] is unknown
 * (null), before the game is over, or for a game on no board ([GameState.hasModifiers]).
 */
fun newTopScoreSeats(state: GameState, onLeaderboard: Set<Int>?): Set<Int> {
    if (onLeaderboard.isNullOrEmpty() || !state.isGameOver || state.hasModifiers) return emptySet()
    val best = onLeaderboard.max()
    return TieBreak.rank(state.players)
        .filter { it.rank == 1 && it.player.type == PlayerType.HUMAN && it.player.totalScore > best }
        .mapTo(HashSet()) { it.originalIndex }
}
