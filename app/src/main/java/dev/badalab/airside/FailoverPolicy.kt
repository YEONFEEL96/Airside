package dev.badalab.airside

object FailoverPolicy {
    const val BASE_RECONNECT_GRACE_MS = 10_000L
    const val RANK_STEP_MS = 10_000L
    const val FOREGROUND_RESUME_BASE_MS = 6_000L
    const val FOREGROUND_RESUME_STEP_MS = 6_000L
    const val SPLIT_BRAIN_WATCH_MS = 20_000L
    const val KEEP_ALIVE_INTERVAL_MS = 15_000L

    fun failoverDelayMs(rosterIndex: Int, resumedFromBackground: Boolean = false): Long? {
        if (rosterIndex < 0) return null
        return if (resumedFromBackground) {
            FOREGROUND_RESUME_BASE_MS + rosterIndex.toLong() * FOREGROUND_RESUME_STEP_MS
        } else {
            BASE_RECONNECT_GRACE_MS + rosterIndex.toLong() * RANK_STEP_MS
        }
    }

    fun shouldPromoteNow(
        role: Role,
        stage: Stage,
        roomClosed: Boolean,
        peersEmpty: Boolean,
        uiVisible: Boolean,
        connecting: Boolean,
    ): Boolean =
        role == Role.GUEST &&
            stage == Stage.CHAT &&
            !roomClosed &&
            peersEmpty &&
            uiVisible &&
            !connecting

    /**
     * Strict total order on active hosts for the same roomId:
     * lower (hostEpoch, nickname) wins, so an original host (lower epoch)
     * always beats a spuriously promoted host, and two hosts promoted at the
     * same epoch break ties deterministically by nickname without both stepping down.
     */
    fun shouldStepDownTo(
        myEpoch: Int,
        myNick: String,
        otherEpoch: Int,
        otherNick: String,
    ): Boolean {
        if (otherEpoch != myEpoch) return otherEpoch < myEpoch
        return otherNick < myNick
    }

    fun reconnectRetryDelayMs(attempt: Int): Long =
        (2_000L * attempt.coerceIn(1, 3))
}
