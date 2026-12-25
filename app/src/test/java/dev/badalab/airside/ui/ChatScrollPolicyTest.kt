package dev.badalab.airside.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatScrollPolicyTest {

    @Test
    fun isAtBottomHandlesEmptyAndNearEnd() {
        assertTrue(ChatScrollPolicy.isAtBottom(null, 0))
        assertTrue(ChatScrollPolicy.isAtBottom(9, 10))
        assertTrue(ChatScrollPolicy.isAtBottom(8, 10))
        assertFalse(ChatScrollPolicy.isAtBottom(7, 10))
    }

    @Test
    fun initialLoadJumpsToBottomWithoutUnread() {
        val result = ChatScrollPolicy.onMessagesChanged(
            previousCount = 0,
            previousLastId = null,
            currentCount = 5,
            currentLastId = "m5",
            currentLastIsMine = false,
            isAtBottom = true,
            currentUnreadCount = 0,
        )
        assertEquals(ScrollBehavior.JUMP_TO_BOTTOM, result.behavior)
        assertEquals(0, result.nextUnreadCount)
    }

    @Test
    fun incomingMessageWhileAtBottomAnimatesAndKeepsUnreadZero() {
        val result = ChatScrollPolicy.onMessagesChanged(
            previousCount = 10,
            previousLastId = "m10",
            currentCount = 11,
            currentLastId = "m11",
            currentLastIsMine = false,
            isAtBottom = true,
            currentUnreadCount = 0,
        )
        assertEquals(ScrollBehavior.ANIMATE_TO_BOTTOM, result.behavior)
        assertEquals(0, result.nextUnreadCount)
    }

    @Test
    fun incomingMessageWhileScrolledUpDoesNotScrollAndIncrementsUnread() {
        val first = ChatScrollPolicy.onMessagesChanged(
            previousCount = 10,
            previousLastId = "m10",
            currentCount = 11,
            currentLastId = "m11",
            currentLastIsMine = false,
            isAtBottom = false,
            currentUnreadCount = 0,
        )
        assertEquals(ScrollBehavior.NONE, first.behavior)
        assertEquals(1, first.nextUnreadCount)

        val second = ChatScrollPolicy.onMessagesChanged(
            previousCount = 11,
            previousLastId = "m11",
            currentCount = 13,
            currentLastId = "m13",
            currentLastIsMine = false,
            isAtBottom = false,
            currentUnreadCount = first.nextUnreadCount,
        )
        assertEquals(ScrollBehavior.NONE, second.behavior)
        assertEquals(3, second.nextUnreadCount)
    }

    @Test
    fun ownMessageWhileScrolledUpAnimatesToBottomAndClearsUnread() {
        val result = ChatScrollPolicy.onMessagesChanged(
            previousCount = 12,
            previousLastId = "m12",
            currentCount = 13,
            currentLastId = "m13",
            currentLastIsMine = true,
            isAtBottom = false,
            currentUnreadCount = 4,
        )
        assertEquals(ScrollBehavior.ANIMATE_TO_BOTTOM, result.behavior)
        assertEquals(0, result.nextUnreadCount)
    }

    @Test
    fun historyPrependedAtTopDoesNotIncrementUnread() {
        val result = ChatScrollPolicy.onMessagesChanged(
            previousCount = 1,
            previousLastId = "m10",
            currentCount = 20,
            currentLastId = "m10",
            currentLastIsMine = false,
            isAtBottom = false,
            currentUnreadCount = 2,
        )
        assertEquals(ScrollBehavior.NONE, result.behavior)
        assertEquals(2, result.nextUnreadCount)
    }

    @Test
    fun viewportShrinkScrollDeltaFollowsKeyboardHeightExactly() {
        // Initial layout measurement (0 -> 1900) should not scroll
        assertEquals(0, ChatScrollPolicy.viewportShrinkScrollDelta(0, 1900))
        // Keyboard opens (1900 -> 1150): scroll forward by exact 750px
        assertEquals(750, ChatScrollPolicy.viewportShrinkScrollDelta(1900, 1150))
        // Incremental IME animation frame (1840 -> 1750): scroll forward by 90px
        assertEquals(90, ChatScrollPolicy.viewportShrinkScrollDelta(1840, 1750))
        // Keyboard closes (1150 -> 1900): do not force scroll jump
        assertEquals(0, ChatScrollPolicy.viewportShrinkScrollDelta(1150, 1900))
    }
}
