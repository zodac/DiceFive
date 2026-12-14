package net.zodac.dicefive.data.scores

import kotlin.uuid.Uuid
import net.zodac.dicefive.model.GameMode

/**
 * One recorded row ([ScoreEntry.uuid]) on [gameMode]'s Leaderboard board: where the Leaderboard opens from Game Over.
 * [gameRows] are every row that game wrote (one per human), [uuid] among them: each is marked.
 */
data class LeaderboardRow(val gameMode: GameMode, val uuid: Uuid, val gameRows: Set<Uuid> = setOf(uuid))
