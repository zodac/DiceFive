package net.zodac.dicefive.ui.common

import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider
import kotlinx.coroutines.launch
import net.zodac.dicefive.resources.Res
import net.zodac.dicefive.resources.common_show_details

/** What [AppTooltip] shows on request - see [rememberAppTooltipState]; wraps Material's experimental state. */
@OptIn(ExperimentalMaterial3Api::class)
class AppTooltipState internal constructor(internal val state: TooltipState) {
    /** Shows the tooltip, until it times out - or, for a persistent one, until it's dismissed. */
    suspend fun show() = state.show()

    /** Hides the tooltip. */
    fun dismiss() = state.dismiss()

    /** Whether the tooltip is up, or on its way up: false from the moment it starts to close. */
    val isShown: Boolean get() = state.transition.targetState

    /** Shows the tooltip if it's hidden, hides it if it's showing. */
    suspend fun toggle() = if (state.isVisible) state.dismiss() else state.show()
}

/** A state for [AppTooltip]; with [persistent] its tooltip stays until it's dismissed, rather than timing out. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberAppTooltipState(persistent: Boolean = false): AppTooltipState {
    val state = rememberTooltipState(isPersistent = persistent)
    return remember(state) { AppTooltipState(state) }
}

/**
 * The one tooltip every screen uses - a plain tooltip over [content] - so its look, placement and
 * behaviour are changed here and nowhere else. Don't reach for `TooltipBox` directly. [body] is what
 * it shows: usually a [message] of text (the overloads below), or a layout of its own (the board's
 * totals, a two-column table).
 *
 * By default a long press shows it ([enabled] false switches that off). Pass [state] to show it from
 * something else too, such as a tap: `state.show()` in a coroutine. Give the content a matching action
 * for a screen reader - a tooltip isn't announced, so it can't be the only way to reach what it says.
 * With [focusable] false, a tap outside it reaches what's under it (as well as closing it) instead of only closing it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTooltip(
    body: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    state: AppTooltipState = rememberAppTooltipState(),
    enabled: Boolean = true,
    focusable: Boolean = true,
    content: @Composable () -> Unit,
) {
    TooltipBox(
        positionProvider = rememberAppTooltipPositionProvider(),
        tooltip = {
            // Raised off the dark page by a lighter container, a gold outline and a shadow - branded
            // (gold is the app's one accent) yet plainly not part of the content it floats over. The
            // default inverse-surface tooltip is a stark light-grey slab on this dark theme.
            PlainTooltip(
                modifier = Modifier.border(TOOLTIP_OUTLINE, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small),
                shape = MaterialTheme.shapes.small,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shadowElevation = TOOLTIP_ELEVATION,
            ) {
                body()
            }
        },
        state = state.state,
        modifier = modifier,
        focusable = focusable,
        enableUserInput = enabled,
        content = content,
    )
}

/** [AppTooltip] for a [message] of text - what nearly every tooltip is. */
@Composable
fun AppTooltip(
    message: AnnotatedString,
    modifier: Modifier = Modifier,
    state: AppTooltipState = rememberAppTooltipState(),
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) = AppTooltip(
    body = { Text(text = message, style = MaterialTheme.typography.bodyMedium) },
    modifier = modifier,
    state = state,
    enabled = enabled,
    content = content,
)

/** [AppTooltip] for a plain-text [message]. */
@Composable
fun AppTooltip(
    message: String,
    modifier: Modifier = Modifier,
    state: AppTooltipState = rememberAppTooltipState(),
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) = AppTooltip(AnnotatedString(message), modifier, state, enabled, content)

/**
 * Above the anchor (below when there's no room above), centred on it - or, where centring would run past the window's
 * edge, lined up with the anchor's edge on that side. The popup doesn't clip to the screen itself (material3 1.5
 * turned that off), so this provider must keep it inside.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun rememberAppTooltipPositionProvider(): PopupPositionProvider {
    // Material's placement gives the side (above or below) and keeps that inside the window; the x is ours.
    val placement = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above)
    return remember(placement) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val placed = placement.calculatePosition(anchorBounds, windowSize, layoutDirection, popupContentSize)
                val x = tooltipX(anchorBounds.left, anchorBounds.right, popupContentSize.width, windowSize.width)
                return IntOffset(x, placed.y)
            }
        }
    }
}

/**
 * Where a tooltip [width] wide starts across a [window], over an anchor from [anchorLeft] to [anchorRight]: centred on
 * the anchor; started at its left edge if that would run past the window's left, ended at its right edge if past the
 * right; and, should that still not fit, kept inside the window.
 */
internal fun tooltipX(anchorLeft: Int, anchorRight: Int, width: Int, window: Int): Int {
    val centred = anchorLeft + (anchorRight - anchorLeft - width) / 2
    val aligned = when {
        centred < 0 -> anchorLeft
        centred + width > window -> anchorRight - width
        else -> centred
    }
    return aligned.coerceIn(0, maxOf(0, window - width))
}

private val TOOLTIP_OUTLINE = 1.dp
private val TOOLTIP_ELEVATION = 6.dp

/** A tooltip message in [parseInlineMarkup]'s markup, with `` `backticked` `` text in bold gold. */
@Composable
fun tooltipMarkup(text: String): AnnotatedString {
    val gold = MaterialTheme.colorScheme.primary
    return remember(text, gold) {
        parseInlineMarkup(text, codeStyle = SpanStyle(fontWeight = FontWeight.Bold, color = gold))
    }
}

/**
 * [AppTooltip] for content that's pressed rarely - a row among hundreds, shown by a tap or a long press - so the tooltip is built only
 * when it's asked for. Until then [content] is drawn bare, with the long press picked up by a plain gesture
 * (a `TooltipBox` per row was a real share of a list's first frame); the first tap or long press arms the real
 * tooltip around it and shows it, and from then on it behaves as [AppTooltip] does. [message] is read only
 * then, or when a screen reader asks - the `stateDescription` carries the same words, since a tooltip isn't
 * announced - so nothing is formatted for rows nobody touches.
 *
 * The tooltip is persistent: it stays up until the next tap, anywhere, closes it (that tap does nothing else). [content] is
 * told whether it is up (`shown`), to mark itself meanwhile.
 */
@Composable
fun OnDemandTooltip(message: () -> String, modifier: Modifier = Modifier, content: @Composable (shown: Boolean) -> Unit) {
    var armed by remember { mutableStateOf(false) }
    val showDetailsLabel = stringResource(Res.string.common_show_details)
    // Spoken whether or not it's armed. Read lazily: the block runs when semantics are collected.
    val spoken = Modifier.semantics(mergeDescendants = true) { stateDescription = message().replace("\n", ", ") }
    if (armed) {
        val state = rememberAppTooltipState(persistent = true)
        LaunchedEffect(Unit) { state.show() }
        val scope = rememberCoroutineScope()
        AppTooltip(
            message = message(),
            modifier = modifier.then(spoken).pointerInput(Unit) { detectTapGestures(onTap = { scope.launch { state.show() } }) },
            state = state,
        ) { content(state.isShown) }
    } else {
        Box(
            modifier = modifier
                .then(spoken)
                .semantics { onLongClick(label = showDetailsLabel) { armed = true; true } }
                .pointerInput(Unit) { detectTapGestures(onTap = { armed = true }, onLongPress = { armed = true }) },
        ) { content(false) }
    }
}
