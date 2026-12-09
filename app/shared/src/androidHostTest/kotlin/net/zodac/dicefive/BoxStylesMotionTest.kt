package net.zodac.dicefive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import net.zodac.dicefive.data.settings.AnimationLevel
import net.zodac.dicefive.data.settings.MotionGroup
import net.zodac.dicefive.model.ScoreCategory
import net.zodac.dicefive.ui.common.LocalMotionSettings
import net.zodac.dicefive.ui.game.CategoryTile
import net.zodac.dicefive.ui.game.TotalsButton
import net.zodac.dicefive.ui.game.UndoButton
import net.zodac.dicefive.ui.style.GameVisualTheme
import net.zodac.dicefive.ui.style.LocalGameVisualTheme
import net.zodac.dicefive.ui.style.ScoreBoxStyle
import net.zodac.dicefive.ui.style.ScoreBoxes
import org.robolectric.annotation.Config

/**
 * Box styles move as the dice of the same name do: RGB's lights cycle and Neon's glow pulses at the High animation level,
 * and below it every box style holds still, as `RestingDiceStillTest` holds the dice. No other box style moves at all. The
 * board's buttons (Totals, Undo), drawn as open boxes, take RGB's lights but not Neon's tube or glow.
 */
@Config(qualifiers = "w1000dp-h400dp")
class BoxStylesMotionTest : UiTest() {

    private var style by mutableStateOf<ScoreBoxStyle>(ScoreBoxes.default)
    private var level by mutableStateOf(AnimationLevel.MEDIUM)

    private fun setUp(buttons: Boolean = false) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalMotionSettings provides level.motion, LocalGameVisualTheme provides GameVisualTheme(box = style)) {
                Row(Modifier.testTag("boxes"), horizontalArrangement = Arrangement.spacedBy(GAP_DP.dp)) {
                    if (buttons) {
                        TotalsButton(upperTotal = 63, upperBonus = 35, lowerTotal = 0)
                        UndoButton(enabled = true, onClick = {}, modifier = Modifier.testTag("undo"))
                    } else {
                        // Open boxes, D20's two halves included: the boxes that light up.
                        for (category in BOXES) CategoryTile(category = category, highlighted = false)
                    }
                }
            }
        }
    }

    private fun show(box: ScoreBoxStyle, at: AnimationLevel) {
        Snapshot.withMutableSnapshot {
            style = box
            level = at
        }
        compose.mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    private fun shotAfter(millis: Long): IntArray {
        compose.mainClock.advanceTimeBy(millis)
        val image = compose.onNodeWithTag("boxes").captureToImage().asAndroidBitmap()
        return IntArray(image.width * image.height).also { image.getPixels(it, 0, image.width, 0, 0, image.width, image.height) }
    }

    private fun holdsStill(): Boolean {
        val first = shotAfter(0)
        return OFFSETS_MILLIS.all { shotAfter(it).contentEquals(first) }
    }

    @Test
    fun `every box style holds still below the high animation level`() = uiTest {
        setUp()
        val moving = ScoreBoxes.all.filter { box ->
            AnimationLevel.entries.filter { !it.motion.moves(MotionGroup.SCORE_BOX) }.any { at ->
                show(box, at)
                !holdsStill()
            }
        }
        assertTrue(moving.isEmpty(), "These box styles move below High: ${moving.joinToString { it.id }}")
    }

    @Test
    fun `at high only RGB and Neon move - RGB's lights cycling and Neon's glow pulsing - as their dice do`() = uiTest {
        setUp()
        val moving = ScoreBoxes.all.filter { box ->
            show(box, AnimationLevel.HIGH)
            !holdsStill()
        }.map { it.id }
        assertEquals(ScoreBoxes.all.map { it.id }.filter { it.startsWith("rgb_") || it.startsWith("neon_") }, moving)
    }

    @Test
    fun `at high the board's buttons take RGB's lights but not Neon's glow`() = uiTest {
        setUp(buttons = true)
        val moving = ScoreBoxes.all.filter { box ->
            show(box, AnimationLevel.HIGH)
            !holdsStill()
        }.map { it.id }
        assertEquals(ScoreBoxes.all.map { it.id }.filter { it.startsWith("rgb_") }, moving)
    }

    @Test
    fun `under neon the board's buttons have no tube - their edge is the bare dark fill`() = uiTest {
        setUp(buttons = true)
        for (box in ScoreBoxes.all.filter { it.id.startsWith("neon_") }) {
            show(box, AnimationLevel.HIGH)
            assertTrue(buttonEdgeBrightness() < DARK_FILL_MAX, "${box.id}'s Undo button has a lit edge")
        }
    }

    @Test
    fun `under rgb the board's buttons are lit at their edge, as a box is, not inside it`() = uiTest {
        setUp(buttons = true)
        for (box in ScoreBoxes.all.filter { it.id.startsWith("rgb_") }) {
            show(box, AnimationLevel.HIGH)
            assertTrue(buttonEdgeBrightness() > LIT_MIN, "${box.id}'s Undo button isn't lit at its edge")
        }
    }

    /** The brightest channel of the Undo button where a box's strip or tube runs: 4dp in from its left edge, halfway down. */
    private fun buttonEdgeBrightness(): Int {
        val image = compose.onNodeWithTag("undo").captureToImage().asAndroidBitmap()
        val edge = image.getPixel(with(compose.density) { 4.dp.roundToPx() }, image.height / 2)
        return maxOf(android.graphics.Color.red(edge), android.graphics.Color.green(edge), android.graphics.Color.blue(edge))
    }

    private companion object {
        /** Brighter than any Neon fill, far dimmer than its tube. */
        const val DARK_FILL_MAX = 0x40

        /** Dimmer than any colour RGB's strip lights, far brighter than its fill. */
        const val LIT_MIN = 0xC0
        const val GAP_DP = 4
        const val SETTLE_MILLIS = 500L
        val OFFSETS_MILLIS = listOf(400L, 400L, 400L)
        val BOXES = listOf(ScoreCategory.THREES, ScoreCategory.THREE_OF_A_KIND, ScoreCategory.CHANCE, ScoreCategory.D20_7, ScoreCategory.D20_14)
    }
}
