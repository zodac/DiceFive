package net.zodac.dicefive

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.AnnotatedString
import kotlin.test.Test
import kotlin.test.assertEquals
import net.zodac.dicefive.model.PlayerType
import net.zodac.dicefive.platform.LocalPlatformServices
import net.zodac.dicefive.platform.SilentPlatformServices
import net.zodac.dicefive.ui.game.GameViewModel
import net.zodac.dicefive.ui.setup.GameSetupScreen
import net.zodac.dicefive.ui.theme.DiceFiveTheme

/** The screen this class's tests are drawn on. */
private val SCREEN = TestScreen(411, 891)

/** A seat's name field: what's typed goes to the form as the form keeps it, and a name changed by the form shows in it. */
class SetupNameFieldTest : UiTest() {

    private val showcase = Showcase { compose }

    private fun show(viewModel: GameViewModel) = showcase.show {
        CompositionLocalProvider(LocalPlatformServices provides SilentPlatformServices) {
            DiceFiveTheme { GameSetupScreen(viewModel = viewModel, onStartGame = {}, onTutorial = {}, onBack = {}) }
        }
    }

    private fun GameViewModel.name(slot: Int) = setupForm.setup.value.playerSlots.first { it.slot == slot }.name

    private fun shows(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(text))

    @Test
    fun `a typed name is cut to the seat's width - trimmed once the player moves on - and a name the form cuts shows cut`() = uiTest(SCREEN) {
        val viewModel = gameViewModel()
        viewModel.setupForm.setPlayerCount(2)
        viewModel.setupForm.setPlayerType(2, PlayerType.HUMAN)
        show(viewModel)
        val field = compose.onNodeWithContentDescription("Player 1 name")

        // Typed a word at a time, a space and all: it's only trimmed once the player moves on.
        field.performTextInput("Ada ")
        compose.waitForIdle()
        assertEquals("Ada ", viewModel.name(1))

        // Two players' names are 12 wide: the rest isn't taken, in the field or the form, and typing on changes nothing.
        field.performTextInput("Lovelace King")
        compose.waitForIdle()
        field.assert(shows("Ada Lovelace"))
        assertEquals("Ada Lovelace", viewModel.name(1))
        field.performTextInput("x")
        compose.waitForIdle()
        field.assert(shows("Ada Lovelace"))
        assertEquals("Ada Lovelace", viewModel.name(1))

        // Moving on to another field trims what was typed.
        field.performTextReplacement(" Jo  ")
        compose.onNodeWithContentDescription("Player 2 name").performClick()
        compose.waitForIdle()
        field.assert(shows("Jo"))
        assertEquals("Jo", viewModel.name(1))

        // Four players' names are 8 wide: the form cuts the name, and the field shows it cut.
        field.performTextReplacement("Samantha Jo")
        compose.waitForIdle()
        viewModel.setupForm.setPlayerCount(4)
        compose.waitForIdle()
        field.assert(shows("Samantha"))
        assertEquals("Samantha", viewModel.name(1))

        // A name the form is given from elsewhere replaces what the field holds.
        viewModel.setupForm.setPlayerName(1, "Ada")
        compose.waitForIdle()
        field.assert(shows("Ada"))
    }
}
