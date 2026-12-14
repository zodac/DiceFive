package net.zodac.dicefive.data.scores

/**
 * [ScoreDao.fingerprint]'s answer: counts and sums over the scores and the Statistics dismissals that move with every
 * row added or deleted. A row is never changed in place, so the same fingerprint twice means neither table has changed.
 */
data class ScoresFingerprint(
    val scores: Int,
    val scoreTimes: Double,
    val lastScoreRow: Long,
    val dismissals: Int,
    val dismissalTimes: Double,
)
