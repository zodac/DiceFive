package net.zodac.dicefive.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid
import net.zodac.dicefive.data.scores.LeaderboardRow
import net.zodac.dicefive.model.GameMode

class ScoresAtRowRouteTest {

    @Test
    fun `a row's route names its mode and row, and reads back as the same row`() {
        val row = LeaderboardRow(GameMode.TRICOLOUR, Uuid.random())
        val route = Screen.scoresAtRow(row)
        assertEquals("scores/${GameMode.TRICOLOUR.id}/${row.uuid.toHexString()}", route)
        val (mode, id) = route.removePrefix("scores/").split('/')
        assertEquals(row, Screen.leaderboardRow(mode, id))
    }

    @Test
    fun `a game's other rows follow its row in the route, and read back with it`() {
        val first = Uuid.random()
        val others = listOf(Uuid.random(), Uuid.random())
        val row = LeaderboardRow(GameMode.STANDARD, first, setOf(others[0], first, others[1]))
        val route = Screen.scoresAtRow(row)
        assertEquals("scores/${GameMode.STANDARD.id}/${first.toHexString()},${others[0].toHexString()},${others[1].toHexString()}", route)
        val (mode, ids) = route.removePrefix("scores/").split('/')
        assertEquals(row, Screen.leaderboardRow(mode, ids))
        assertNull(Screen.leaderboardRow(mode, "$ids,not-a-uuid"))
    }

    @Test
    fun `a mode no longer known, a row that isn't one, or either missing names no row`() {
        val id = Uuid.random().toHexString()
        assertNull(Screen.leaderboardRow("retired_mode", id))
        assertNull(Screen.leaderboardRow(GameMode.STANDARD.id, "not-a-uuid"))
        assertNull(Screen.leaderboardRow(null, id))
        assertNull(Screen.leaderboardRow(GameMode.STANDARD.id, null))
    }
}
