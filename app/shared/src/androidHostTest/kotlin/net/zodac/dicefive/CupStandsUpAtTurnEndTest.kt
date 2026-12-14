package net.zodac.dicefive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import net.zodac.dicefive.ui.common.LocalReduceMotion
import net.zodac.dicefive.ui.game.CupPanelState
import net.zodac.dicefive.ui.game.DiceCup
import net.zodac.dicefive.ui.style.DiceCupStyle
import net.zodac.dicefive.ui.style.FlowerpotGrowth
import net.zodac.dicefive.ui.style.GameVisualTheme
import net.zodac.dicefive.ui.style.LocalGameVisualTheme
import net.zodac.dicefive.ui.style.RESTING_TILT_DEGREES
import net.zodac.dicefive.ui.style.rememberCupRotation

/**
 * When a turn is scored, the cup - rebuilt for the next turn - starts where the last turn left it, tipped over, and
 * stands back up over a moment rather than appearing upright. Under reduced motion it's simply upright.
 */
class CupStandsUpAtTurnEndTest : UiTest() {

    private var angle = Float.NaN

    /** A cup that draws nothing and notes the angle it's turned to. */
    private val recordingCup = object : DiceCupStyle {
        override val id = "recording"

        @Composable
        override fun Cup(rolling: Boolean, tilted: Boolean, modifier: Modifier) {
            val rotation = rememberCupRotation(rolling, tilted, RESTING_TILT_DEGREES)
            angle = rotation.value
        }
    }

    private var tilted by mutableStateOf(true)
    private var turnKey by mutableIntStateOf(0)

    private fun setUp(reduceMotion: Boolean = false) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(
                LocalGameVisualTheme provides GameVisualTheme(diceCupStyle = recordingCup),
                LocalReduceMotion provides reduceMotion,
            ) {
                DiceCup(cup = cupState(), dice = emptyList())
            }
        }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    private fun cupState() = CupPanelState(
        rollsRemaining = 2,
        tilted = tilted,
        rolling = false,
        canUndo = false,
        showUndo = false,
        onCupTap = {},
        onUndo = {},
        flowerpotGrowth = FlowerpotGrowth(stage = 0, grower = null),
        turnKey = turnKey,
        diceToRoll = 5,
        dieValues = 1..6,
    )

    /** Scores the turn: the next one begins with the cup no longer poured out. */
    private fun scoreTurn() {
        Snapshot.withMutableSnapshot {
            tilted = false
            turnKey++
        }
        compose.mainClock.advanceTimeByFrame()
    }

    @Test
    fun `a scored turn's cup stands back up from tipped over`() = uiTest {
        setUp()
        assertEquals(RESTING_TILT_DEGREES, angle)
        scoreTurn()
        // The rebuilt cup is still near-tipped on its first frames, not upright at once.
        assertTrue(angle < RESTING_TILT_DEGREES / 2, "Upright at once: $angle")
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
        assertEquals(0f, angle)
    }

    @Test
    fun `under reduced motion a scored turn's cup is simply upright`() = uiTest {
        setUp(reduceMotion = true)
        assertEquals(RESTING_TILT_DEGREES, angle)
        scoreTurn()
        assertEquals(0f, angle)
    }

    private companion object {
        const val SETTLE_MILLIS = 1_000L
    }
}
