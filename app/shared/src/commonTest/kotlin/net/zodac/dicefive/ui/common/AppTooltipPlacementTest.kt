package net.zodac.dicefive.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import net.zodac.dicefive.Showcase
import net.zodac.dicefive.TestScreen
import net.zodac.dicefive.UiTest
import net.zodac.dicefive.ui.theme.DiceFiveTheme

/**
 * An [AppTooltip] is centred on its anchor, unless that would run past the window's edge: then it lines up with the
 * anchor's edge on that side. It never leaves the window.
 */
class AppTooltipPlacementTest : UiTest() {

    @Test
    fun `a tooltip by the window's edge lines up with its anchor's edge, and one away from it is centred on its anchor`() =
        uiTest(TestScreen(SCREEN_WIDTH, SCREEN_HEIGHT)) {
            val window = Rect(0f, 0f, SCREEN_WIDTH.toFloat(), SCREEN_HEIGHT.toFloat())
            val showcase = Showcase { compose }
            ANCHORS.forEach { (name, alignment) ->
                showcase.show {
                    DiceFiveTheme {
                        Box(Modifier.fillMaxSize().padding(INSET.dp), contentAlignment = alignment) {
                            val state = rememberAppTooltipState(persistent = true)
                            LaunchedEffect(Unit) { state.show() }
                            AppTooltip(message = MESSAGE, state = state) { Box(Modifier.size(ANCHOR_SIZE.dp).testTag(ANCHOR)) }
                        }
                    }
                }
                val anchor = compose.onNodeWithTag(ANCHOR, useUnmergedTree = true).fetchSemanticsNode().screenBounds()
                // The popup's pane: the whole tooltip, outline and all.
                val tooltip = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle)).fetchSemanticsNode().screenBounds()

                assertTrue(window.contains(tooltip.topLeft) && window.contains(tooltip.bottomRight - EPSILON), "anchored $name, $tooltip leaves $window")
                when (alignment.horizontal()) {
                    START -> assertEquals(anchor.left, tooltip.left, "anchored $name, the tooltip starts at the anchor's left edge")
                    END -> assertEquals(anchor.right, tooltip.right, "anchored $name, the tooltip ends at the anchor's right edge")
                    else -> assertTrue(abs(anchor.center.x - tooltip.center.x) <= 1f, "anchored $name, the tooltip is centred on the anchor")
                }
            }
        }

    @Test
    fun `the tooltip's start is centred, aligned to the anchor's edge, or kept in the window, in that order`() {
        assertEquals(40, tooltipX(anchorLeft = 50, anchorRight = 70, width = 40, window = 200), "room either side: centred")
        assertEquals(4, tooltipX(anchorLeft = 4, anchorRight = 24, width = 60, window = 200), "past the left: from the anchor's left")
        assertEquals(136, tooltipX(anchorLeft = 176, anchorRight = 196, width = 60, window = 200), "past the right: to the anchor's right")
        assertEquals(0, tooltipX(anchorLeft = 4, anchorRight = 24, width = 200, window = 200), "too wide even then: in the window")
    }

    private fun SemanticsNode.screenBounds() = Rect(positionOnScreen, Size(size.width.toFloat(), size.height.toFloat()))

    private fun Alignment.horizontal(): Int = when (this) {
        Alignment.TopStart, Alignment.CenterStart, Alignment.BottomStart -> START
        Alignment.TopEnd, Alignment.CenterEnd, Alignment.BottomEnd -> END
        else -> CENTRE
    }

    private companion object {
        const val SCREEN_WIDTH = 360
        const val SCREEN_HEIGHT = 800
        const val ANCHOR_SIZE = 40

        /** The anchors' gap from the window's edges, so lined up with an anchor isn't also flush with the window. */
        const val INSET = 4
        const val ANCHOR = "anchor"
        const val START = 0
        const val CENTRE = 1
        const val END = 2
        val EPSILON = Offset(0.5f, 0.5f)

        /** Wider than the anchor, so a tooltip centred on an anchor at an edge would hang past it. */
        const val MESSAGE = "Upper 63 of 63, and the bonus earned"

        val ANCHORS = listOf(
            "top start" to Alignment.TopStart,
            "top centre" to Alignment.TopCenter,
            "top end" to Alignment.TopEnd,
            "centre start" to Alignment.CenterStart,
            "centre" to Alignment.Center,
            "centre end" to Alignment.CenterEnd,
            "bottom start" to Alignment.BottomStart,
            "bottom end" to Alignment.BottomEnd,
        )
    }
}
