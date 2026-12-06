package net.zodac.dicefive.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import net.zodac.dicefive.UiTest
import net.zodac.dicefive.platform.LocalPlatformServices
import net.zodac.dicefive.platform.SilentPlatformServices
import net.zodac.dicefive.ui.theme.DiceFiveTheme

/** A debug build's menu logo carries a "(d)" past the wordmark's end, without moving the wordmark or saying it to TalkBack. */
class AppLogoDebugMarkTest : UiTest() {

    private var debugMark by mutableStateOf(false)

    private fun showLogo() = compose.setContent {
        CompositionLocalProvider(LocalPlatformServices provides SilentPlatformServices) {
            DiceFiveTheme {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    AppLogo(debugMark = debugMark)
                }
            }
        }
    }

    private fun wordmarkBounds(): Rect = compose.onNodeWithText("DiceFive").fetchSemanticsNode().boundsInRoot

    @Test
    fun `a release build's logo has no mark`() = uiTest {
        showLogo()
        compose.onAllNodesWithTag(DEBUG_MARK_TAG).assertCountEquals(0)
    }

    @Test
    fun `the mark hangs past the wordmark's end - the wordmark staying where it is - and TalkBack hears only DiceFive`() = uiTest {
        showLogo()
        val alone = wordmarkBounds()
        debugMark = true
        compose.waitForIdle()

        assertEquals(alone, wordmarkBounds())
        val mark = compose.onNodeWithTag(DEBUG_MARK_TAG).fetchSemanticsNode()
        assertTrue(mark.boundsInRoot.left > alone.right, "the mark starts past the wordmark's end")
        assertTrue(mark.boundsInRoot.bottom <= alone.bottom, "the mark doesn't hang below the wordmark")
        assertTrue(SemanticsProperties.Text !in mark.config, "TalkBack is given no text for the mark")
        compose.onAllNodesWithText("(d)", substring = true).assertCountEquals(0)
    }
}
