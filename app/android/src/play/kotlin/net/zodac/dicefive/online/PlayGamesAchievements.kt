package net.zodac.dicefive.online

import net.zodac.dicefive.model.Achievement
import net.zodac.dicefive.model.AchievementVisibility
import net.zodac.dicefive.model.ProgressStyle

/** How an [Achievement] is set up on Play Games. */
internal sealed interface PlayAchievementType {

    /** Unlocked in one go. Includes [ProgressStyle.STREAK] ones, as Play's steps can't go back. */
    data object Standard : PlayAchievementType

    /**
     * [steps] to unlock. Each Play step is worth [perStep] of the achievement's own target, or each one of the target
     * is worth [stepsEach] Play steps.
     */
    data class Incremental(val steps: Int, val perStep: Int = 1, val stepsEach: Int = 1) : PlayAchievementType {

        /** Play's steps for [progress] of the achievement's own target, never more than [steps]. */
        fun stepsFor(progress: Int): Int = (progress * stepsEach / perStep).coerceAtMost(steps)
    }
}

/** The most steps Play allows an incremental achievement. */
internal const val PLAY_MAX_STEPS = 10_000

/**
 * Climbing totals published on Play as standard achievements, which Play never lets change type: they are only
 * unlocked there, with no progress (Full Houses).
 */
private val PUBLISHED_STANDARD: Set<Achievement> = setOf(Achievement.FULL_HOUSES)

/**
 * Climbing totals whose target changed after they were published as incremental, with the steps Play still has. One
 * that shrank makes each one of the target worth several steps (Historian's 25 scores are 2 steps each of Play's 50);
 * one that grew makes each step worth several of the target (Dice Whisperer's 100 5x are 10 each of Play's 10 steps).
 */
private val PUBLISHED_STEPS: Map<Achievement, Int> = mapOf(Achievement.HISTORIAN to 50, Achievement.DICE_WHISPERER to 10)

/**
 * A climbing total ([ProgressStyle.CUMULATIVE]) is incremental, at its own target; one over [PLAY_MAX_STEPS]
 * (Professional Roller's 100,000 points) is scaled down to fit, one in [PUBLISHED_STEPS] is scaled to its published
 * steps, and one in [PUBLISHED_STANDARD] is standard. Everything else is standard.
 */
internal val Achievement.playType: PlayAchievementType
    get() = when {
        progressStyle == ProgressStyle.CUMULATIVE && this in PUBLISHED_STEPS -> {
            val steps = PUBLISHED_STEPS.getValue(this)
            if (steps >= target) {
                PlayAchievementType.Incremental(steps = steps, stepsEach = steps / target)
            } else {
                PlayAchievementType.Incremental(steps = steps, perStep = target / steps)
            }
        }
        progressStyle == ProgressStyle.CUMULATIVE && this !in PUBLISHED_STANDARD -> {
            val perStep = (target + PLAY_MAX_STEPS - 1) / PLAY_MAX_STEPS
            PlayAchievementType.Incremental(steps = (target + perStep - 1) / perStep, perStep = perStep)
        }
        else -> PlayAchievementType.Standard
    }

/** Whether Play starts this achievement hidden: details unseen until earned, as [AchievementVisibility.HIDDEN] is here. */
internal val Achievement.playHidden: Boolean
    get() = visibility == AchievementVisibility.HIDDEN
