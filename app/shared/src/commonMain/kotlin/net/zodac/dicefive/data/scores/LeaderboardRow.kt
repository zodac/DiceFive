package net.zodac.dicefive.data.scores

import kotlin.uuid.Uuid
import net.zodac.dicefive.model.GameMode

/** One recorded row ([ScoreEntry.uuid]) on [gameMode]'s Leaderboard board: where the Leaderboard opens from Game Over. */
data class LeaderboardRow(val gameMode: GameMode, val uuid: Uuid)
