package dev.badalab.airside.ui

enum class ScrollBehavior {
    NONE,
    JUMP_TO_BOTTOM,
    ANIMATE_TO_BOTTOM,
}

data class ScrollUpdateResult(
    val behavior: ScrollBehavior,
    val nextUnreadCount: Int,
)

object ChatScrollPolicy {
    /**
     * Computes how many pixels forward the chat list should scroll when the viewport shrinks
     * (e.g. soft keyboard opening, mention popup opening, or multiline input growing) so the
     * message currently at the bottom of the viewport rides upward with the rising keyboard.
     */
    fun viewportShrinkScrollDelta(
        previousViewportHeightPx: Int,
        currentViewportHeightPx: Int,
    ): Int {
        if (previousViewportHeightPx <= 0 || currentViewportHeightPx <= 0) return 0
        val shrink = previousViewportHeightPx - currentViewportHeightPx
        return if (shrink > 0) shrink else 0
    }

    fun isAtBottom(lastVisibleIndex: Int?, totalCount: Int): Boolean {
        if (totalCount == 0) return true
        val last = lastVisibleIndex ?: return true
        return last >= totalCount - 2
    }

    fun onMessagesChanged(
        previousCount: Int,
        previousLastId: String?,
        currentCount: Int,
        currentLastId: String?,
        currentLastIsMine: Boolean,
        isAtBottom: Boolean,
        currentUnreadCount: Int,
    ): ScrollUpdateResult {
        if (currentCount == 0) {
            return ScrollUpdateResult(ScrollBehavior.NONE, 0)
        }
        // Initial load into an empty chat view: jump to latest message immediately
        if (previousCount == 0) {
            return ScrollUpdateResult(ScrollBehavior.JUMP_TO_BOTTOM, 0)
        }
        val appendedAtBottom = currentLastId != null && currentLastId != previousLastId
        if (!appendedAtBottom) {
            // History prepended at index 0: keep bottom if already at bottom, never increment unread
            val behavior = if (isAtBottom && currentCount > previousCount) {
                ScrollBehavior.JUMP_TO_BOTTOM
            } else {
                ScrollBehavior.NONE
            }
            return ScrollUpdateResult(behavior, currentUnreadCount)
        }
        val delta = (currentCount - previousCount).coerceAtLeast(1)
        return if (currentLastIsMine || isAtBottom) {
            ScrollUpdateResult(ScrollBehavior.ANIMATE_TO_BOTTOM, 0)
        } else {
            ScrollUpdateResult(ScrollBehavior.NONE, currentUnreadCount + delta)
        }
    }
}
