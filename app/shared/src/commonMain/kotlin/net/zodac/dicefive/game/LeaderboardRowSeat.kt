package net.zodac.dicefive.game

import net.zodac.dicefive.model.GameState
import net.zodac.dicefive.model.PlayerType

/**
 * The seat whose row Game Over's Leaderboard button opens its mode's board at: the human ranked highest in [state] by
 * [TieBreak.rank] - the winner, unless a CPU won (a CPU's score is never recorded) - and of humans in a true tie, the
 * lowest seat. Null for a game on no board ([GameState.hasModifiers]) or with no human seat.
 */
fun leaderboardRowSeat(state: GameState): Int? {
    if (state.hasModifiers) return null
    return TieBreak.rank(state.players).firstOrNull { it.player.type == PlayerType.HUMAN }?.originalIndex
}
