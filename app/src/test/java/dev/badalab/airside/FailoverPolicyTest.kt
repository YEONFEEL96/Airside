package dev.badalab.airside

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FailoverPolicyTest {

    @Test
    fun firstInRosterWaitsForReconnectGraceInsteadOfPromotingImmediately() {
        val delay = FailoverPolicy.failoverDelayMs(rosterIndex = 0, resumedFromBackground = false)
        assertEquals(FailoverPolicy.BASE_RECONNECT_GRACE_MS, delay)
        assertTrue((delay ?: 0L) > 0L)
    }

    @Test
    fun higherRosterIndicesWaitProgressivelyLonger() {
        val d0 = FailoverPolicy.failoverDelayMs(0)!!
        val d1 = FailoverPolicy.failoverDelayMs(1)!!
        val d2 = FailoverPolicy.failoverDelayMs(2)!!
        assertTrue(d0 < d1)
        assertTrue(d1 < d2)
    }

    @Test
    fun unknownRosterMemberNeverPromotes() {
        assertNull(FailoverPolicy.failoverDelayMs(-1, resumedFromBackground = false))
        assertNull(FailoverPolicy.failoverDelayMs(-1, resumedFromBackground = true))
    }

    @Test
    fun backgroundGuestDoesNotPromoteWhileScreenOffOrBackgrounded() {
        assertFalse(
            FailoverPolicy.shouldPromoteNow(
                role = Role.GUEST,
                stage = Stage.CHAT,
                roomClosed = false,
                peersEmpty = true,
                uiVisible = false,
                connecting = false,
            ),
        )
    }

    @Test
    fun foregroundGuestDoesNotPromoteWhileReconnectIsInFlight() {
        assertFalse(
            FailoverPolicy.shouldPromoteNow(
                role = Role.GUEST,
                stage = Stage.CHAT,
                roomClosed = false,
                peersEmpty = true,
                uiVisible = true,
                connecting = true,
            ),
        )
    }

    @Test
    fun foregroundOrphanGuestCanPromoteWhenNotClosedAndNotConnecting() {
        assertTrue(
            FailoverPolicy.shouldPromoteNow(
                role = Role.GUEST,
                stage = Stage.CHAT,
                roomClosed = false,
                peersEmpty = true,
                uiVisible = true,
                connecting = false,
            ),
        )
    }

    @Test
    fun splitBrainOriginalLowerEpochHostAlwaysWins() {
        // Original host has epoch=1, spuriously promoted host has epoch=2
        assertTrue(FailoverPolicy.shouldStepDownTo(myEpoch = 2, myNick = "Alice", otherEpoch = 1, otherNick = "Zoe"))
        assertFalse(FailoverPolicy.shouldStepDownTo(myEpoch = 1, myNick = "Zoe", otherEpoch = 2, otherNick = "Alice"))
    }

    @Test
    fun splitBrainSameEpochBreaksTieDeterministicallyWithoutBothSteppingDown() {
        val aliceStepsDown = FailoverPolicy.shouldStepDownTo(myEpoch = 2, myNick = "Alice", otherEpoch = 2, otherNick = "Bob")
        val bobStepsDown = FailoverPolicy.shouldStepDownTo(myEpoch = 2, myNick = "Bob", otherEpoch = 2, otherNick = "Alice")
        assertFalse(aliceStepsDown)
        assertTrue(bobStepsDown)
    }

    @Test
    fun reconnectBackoffCapsAtSixSeconds() {
        assertEquals(2_000L, FailoverPolicy.reconnectRetryDelayMs(1))
        assertEquals(4_000L, FailoverPolicy.reconnectRetryDelayMs(2))
        assertEquals(6_000L, FailoverPolicy.reconnectRetryDelayMs(3))
        assertEquals(6_000L, FailoverPolicy.reconnectRetryDelayMs(10))
    }
}
